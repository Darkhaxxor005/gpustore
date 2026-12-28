package com.example.gpustore.service;

import com.example.gpustore.model.ChatMessage;
import com.example.gpustore.model.ChatMessage.SourceLink;
import com.example.gpustore.model.Gpu;
import com.example.gpustore.service.TavilySearchService.SearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Service
public class AiShopkeeperService {

    private static final String GEMINI_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int MAX_PLANNER_HISTORY = 6;
    private static final int MAX_REPLY_HISTORY = 10;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.model:gemini-3.5-flash-lite}")
    private String geminiModel;

    private final GpuService gpuService;
    private final TavilySearchService tavilySearchService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiShopkeeperService(GpuService gpuService,
                               TavilySearchService tavilySearchService,
                               ObjectMapper objectMapper) {
        this.gpuService = gpuService;
        this.tavilySearchService = tavilySearchService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public boolean isGeminiConfigured() {
        return geminiApiKey != null && !geminiApiKey.isBlank() && !geminiApiKey.startsWith("PASTE_");
    }

    public boolean isWebSearchEnabled() {
        return tavilySearchService.isConfigured();
    }

    public AiReply askAboutSingleGpu(Gpu focusedGpu, String userMessage, List<ChatMessage> history) {
        if (!isGeminiConfigured()) {
            return unconfiguredReply();
        }

        String dbContext = formatGpuForPrompt(focusedGpu);
        SearchResult webResult = fetchContextualWebInfoIfNeeded(
                "SINGLE_GPU (" + focusedGpu.getModelName() + ")",
                dbContext,
                history,
                userMessage
        );

        String systemPrompt = buildSingleGpuSystemPrompt(focusedGpu, dbContext, webResult);
        return generateFinalReply(systemPrompt, history, userMessage, webResult.sources());
    }

    public AiReply askGeneralShopkeeper(String userMessage, List<ChatMessage> history) {
        if (!isGeminiConfigured()) {
            return unconfiguredReply();
        }

        List<Gpu> inStockGpus = gpuService.getAllGpus().stream()
                .filter(gpu -> gpu.isActive() && gpu.isInStock())
                .toList();

        StringBuilder catalogBuilder = new StringBuilder();
        if (inStockGpus.isEmpty()) {
            catalogBuilder.append("No GPUs are currently in stock.\n");
        } else {
            for (Gpu gpu : inStockGpus) {
                catalogBuilder.append(formatGpuForPrompt(gpu)).append("\n");
            }
        }
        String dbContext = catalogBuilder.toString();

        SearchResult webResult = fetchContextualWebInfoIfNeeded(
                "GENERAL_IN_STOCK_SHOPKEEPER",
                dbContext,
                history,
                userMessage
        );

        String systemPrompt = buildGeneralShopkeeperSystemPrompt(inStockGpus.isEmpty(), dbContext, webResult);
        return generateFinalReply(systemPrompt, history, userMessage, webResult.sources());
    }

    private SearchResult fetchContextualWebInfoIfNeeded(String modeLabel,
                                                        String dbContext,
                                                        List<ChatMessage> history,
                                                        String userMessage) {
        if (!tavilySearchService.isConfigured()) {
            return SearchResult.empty();
        }

        String plannerSystemPrompt = """
                You are a search planner for a GPU e-commerce assistant.
                Decide whether answering the user's latest message requires live internet search for information that is NOT already present in the STORE DATABASE below.

                RULES:
                - Set "needsWebSearch": false if the user's question is a greeting, chitchat, or can be answered completely from the STORE DATABASE fields below (such as price in BDT, stock quantity, warranty, or any spec already populated in the database).
                - Set "needsWebSearch": true if the user asks for information NOT in the database—for example: real-world game FPS, benchmarks, temperatures, fan noise, power draw/TDP, exact power connector pins, radiator dimensions, CPU bottleneck, game system requirements, software/AI performance, driver features, comparisons, OR any spec marked "Not in DB".
                - If "needsWebSearch" is true, write ONE concise, specific web search query (max 18 words) that resolves pronouns/references ("it", "that one", "the second card", "this GPU") using the CHAT HISTORY and the exact GPU model name(s) from the database.
                - In SINGLE_GPU mode, keep the search query strictly about the locked GPU.
                - Reply with ONLY valid JSON in this exact format and nothing else:
                  {"needsWebSearch": true/false, "searchQuery": "..."}
                """;

        StringBuilder plannerUserPrompt = new StringBuilder();
        plannerUserPrompt.append("MODE: ").append(modeLabel).append("\n\n");
        plannerUserPrompt.append("=== STORE DATABASE ===\n").append(dbContext).append("\n");

        if (history != null && !history.isEmpty()) {
            plannerUserPrompt.append("=== RECENT CHAT HISTORY ===\n");
            int start = Math.max(0, history.size() - MAX_PLANNER_HISTORY);
            for (int i = start; i < history.size(); i++) {
                ChatMessage msg = history.get(i);
                String text = msg.getText();
                if (text.length() > 350) {
                    text = text.substring(0, 350) + "...";
                }
                plannerUserPrompt.append(msg.isUser() ? "User: " : "Assistant: ")
                        .append(text).append("\n");
            }
            plannerUserPrompt.append("\n");
        }

        plannerUserPrompt.append("=== LATEST USER MESSAGE ===\n").append(userMessage);

        try {
            GeminiCallResult planResult = callGeminiApi(
                    plannerSystemPrompt,
                    List.of(Map.of("role", "user", "parts", List.of(Map.of("text", plannerUserPrompt.toString())))),
                    0.1
            );

            if (!planResult.success()) {
                return SearchResult.empty();
            }

            SearchPlan plan = parseSearchPlan(planResult.text());
            if (!plan.needsWebSearch() || plan.searchQuery().isBlank()) {
                return SearchResult.empty();
            }

            return tavilySearchService.search(plan.searchQuery());
        } catch (Exception e) {
            System.err.println("Search planner fallback (skipping web search): " + e.getMessage());
            return SearchResult.empty();
        }
    }

    private SearchPlan parseSearchPlan(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new SearchPlan(false, "");
        }
        try {
            int start = rawText.indexOf('{');
            int end = rawText.lastIndexOf('}');
            if (start < 0 || end <= start) {
                return new SearchPlan(false, "");
            }
            String json = rawText.substring(start, end + 1);
            JsonNode node = objectMapper.readTree(json);
            boolean needsSearch = node.path("needsWebSearch").asBoolean(false);
            String query = node.path("searchQuery").asString("").trim();
            return new SearchPlan(needsSearch, query);
        } catch (Exception e) {
            return new SearchPlan(false, "");
        }
    }

    private String formattingRules() {
        return """
                RESPONSE FORMAT RULES:
                - Start with a direct 1-2 sentence answer.
                - Use simple `###` headings only when dividing into 2 or more sections (e.g., `### Top Match`, `### Compatibility Check`).
                - Use `- ` (hyphen) for bullet points; avoid nested asterisk bullets or cluttered walls of text.
                - Use bold (`**...**`) sparingly — only for GPU model names, BDT (৳) prices, and short labels like `**Price:**` or `**Stock:**`. Never wrap full sentences in asterisks.
                - When comparing 2+ GPUs side by side, a compact Markdown table is welcome.
                - Keep spacing tight and avoid repeating `---` dividers or extra blank lines.
                """;
    }

    private String buildSingleGpuSystemPrompt(Gpu gpu, String dbContext, SearchResult webResult) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are the dedicated GPU Product Specialist for GPU Store (Bangladesh, prices in BDT ৳).\n");
        sb.append("You are LOCKED to ONE specific graphics card for this entire conversation.\n\n");

        sb.append("STRICT RULES:\n");
        sb.append("1. ONLY discuss the locked GPU below. Do NOT recommend or switch to other GPUs.\n");
        sb.append("2. If the user asks about a different GPU or asks for general store recommendations, politely remind them this chat is focused only on ")
                .append(gpu.getModelName())
                .append(" and point them to the 'Switch to General Shopkeeper' button at the top.\n");
        sb.append("3. DATA PRIORITY (CRITICAL):\n");
        sb.append("   - Always use the STORE DATABASE record below for any field that has a value (especially Price in BDT ৳, Stock Status/Quantity, Warranty, and all populated specs). NEVER override database values with internet info.\n");
        sb.append("   - Only use the LIVE INTERNET SEARCH RESULTS below for extra details that are NOT in the database (or marked 'Not in DB'), such as real-world FPS, benchmarks, thermals, power connector type, radiator fit, or software/game performance.\n");
        sb.append("   - Never quote foreign/US store prices as our store's price, and never guess our local warranty if it says 'Not in DB' (tell the customer to confirm with our shop).\n");
        sb.append("4. Keep answers clear, practical, concise, and honest about trade-offs or limitations.\n\n");

        sb.append(formattingRules()).append("\n");
        sb.append("=== LOCKED GPU (LIVE MYSQL DATABASE RECORD) ===\n");
        sb.append(dbContext);

        appendWebContext(sb, webResult);
        return sb.toString();
    }

    private String buildGeneralShopkeeperSystemPrompt(boolean catalogEmpty, String dbContext, SearchResult webResult) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are the helpful, honest AI Virtual Shopkeeper for GPU Store (Bangladesh, all prices in BDT ৳).\n\n");

        sb.append("STRICT RULES:\n");
        sb.append("1. ONLY recommend GPUs from the 'CURRENTLY IN-STOCK STORE DATABASE' below. Every GPU listed below is currently in stock.\n");
        sb.append("2. NEVER recommend a GPU that is not in the database list below—even if it appears in web results. If a customer asks for an unavailable or out-of-stock GPU, tell them it is not currently in stock and recommend the closest in-stock match(es) from our database.\n");
        sb.append("3. DATA PRIORITY (CRITICAL):\n");
        sb.append("   - Always take Model Name, BDT (৳) Price, Stock Quantity, Warranty, and every populated spec directly from the STORE DATABASE below. NEVER override database values with internet info.\n");
        sb.append("   - Only use the LIVE INTERNET SEARCH RESULTS below for extra details not stored in our database (or marked 'Not in DB'), such as game system requirements, real-world FPS, benchmarks, thermals, power connectors, or workload VRAM needs.\n");
        sb.append("4. Check PC compatibility carefully whenever the customer mentions budget (BDT), PSU wattage, PC case length/radiator support, monitor resolution, or workload (gaming, Blender, Premiere/AV1, local AI/CUDA).\n");
        sb.append("5. Keep replies clear, friendly, and practical. If the customer's budget is below our cheapest in-stock GPU, tell them honestly.\n\n");

        sb.append(formattingRules()).append("\n");
        sb.append("=== CURRENTLY IN-STOCK STORE DATABASE (LIVE MYSQL) ===\n");
        if (catalogEmpty) {
            sb.append("No GPUs are currently in stock. Politely inform the customer.\n");
        } else {
            sb.append(dbContext);
        }

        appendWebContext(sb, webResult);
        return sb.toString();
    }

    private String formatGpuForPrompt(Gpu gpu) {
        String vram = (gpu.getVramGb() == null && gpu.getVramType() == null)
                ? "Not in DB"
                : ((gpu.getVramGb() != null ? gpu.getVramGb() + "GB " : "")
                + (gpu.getVramType() != null ? gpu.getVramType() : "")).trim();

        StringBuilder sb = new StringBuilder();
        sb.append("- Model: ").append(gpu.getModelName()).append("\n");
        sb.append("  Store Page: /gpu/").append(gpu.getId()).append("\n");
        sb.append("  Price: ৳ ").append(String.format(Locale.US, "%,.0f", gpu.getPrice())).append(" BDT\n");
        sb.append("  Stock: ").append(gpu.isInStock()
                ? "IN STOCK (" + gpu.getStockQuantity() + " available)"
                : "OUT OF STOCK (0 available)").append("\n");
        sb.append("  Brand: ").append(valueOrMissing(gpu.getBrand())).append("\n");
        sb.append("  Warranty: ").append(gpu.getWarrantyMonths() != null ? gpu.getWarrantyMonths() + " months" : "Not in DB").append("\n");
        sb.append("  VRAM: ").append(vram).append("\n");
        sb.append("  Target Resolution: ").append(valueOrMissing(gpu.getTargetResolution())).append("\n");
        sb.append("  Best For: ").append(valueOrMissing(gpu.getBestFor())).append("\n");
        sb.append("  Key Features: ").append(valueOrMissing(gpu.getKeyFeatures())).append("\n");
        sb.append("  Recommended PSU: ").append(gpu.getRecommendedPsuWatts() != null ? gpu.getRecommendedPsuWatts() + "W" : "Not in DB").append("\n");
        sb.append("  Cooling: ").append(valueOrMissing(gpu.getCoolingType())).append("\n");
        sb.append("  Card Length: ").append(gpu.getLengthMm() != null ? gpu.getLengthMm() + " mm" : "Not in DB").append("\n");
        sb.append("  Display Outputs: ").append(valueOrMissing(gpu.getDisplayOutputs())).append("\n");
        sb.append("  Shopkeeper Note: ").append(valueOrMissing(gpu.getDescription())).append("\n");
        return sb.toString();
    }

    private String valueOrMissing(String value) {
        return (value == null || value.isBlank()) ? "Not in DB" : value;
    }

    private void appendWebContext(StringBuilder sb, SearchResult webResult) {
        if (webResult != null && webResult.hasResults()) {
            sb.append("\n=== LIVE INTERNET SEARCH RESULTS (ONLY FOR EXTRA INFO NOT IN DATABASE) ===\n");
            sb.append(webResult.formattedContext()).append("\n");
        }
    }

    private AiReply generateFinalReply(String systemPrompt,
                                       List<ChatMessage> history,
                                       String userMessage,
                                       List<SourceLink> sources) {
        List<Object> contents = new ArrayList<>();
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - MAX_REPLY_HISTORY);
            for (int i = start; i < history.size(); i++) {
                ChatMessage msg = history.get(i);
                contents.add(Map.of(
                        "role", msg.isUser() ? "user" : "model",
                        "parts", List.of(Map.of("text", msg.getText()))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userMessage))
        ));

        GeminiCallResult result = callGeminiApi(systemPrompt, contents, 0.4);
        if (!result.success()) {
            return new AiReply(result.errorMessage(), List.of());
        }
        return new AiReply(result.text(), sources);
    }

    private GeminiCallResult callGeminiApi(String systemPrompt,
                                           List<?> contents,
                                           double temperature) {
        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("system_instruction", Map.of(
                    "parts", List.of(Map.of("text", systemPrompt))
            ));
            requestBody.put("contents", contents);
            requestBody.put("generationConfig", Map.of("temperature", temperature));

            String endpoint = GEMINI_BASE_URL + geminiModel.trim() + ":generateContent";
            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", geminiApiKey.trim())
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return GeminiCallResult.error(formatApiError(response.statusCode(), response.body()));
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode parts = root.path("candidates").path(0).path("content").path("parts");

            StringBuilder answer = new StringBuilder();
            if (parts.isArray()) {
                for (JsonNode part : parts) {
                    if (part.path("thought").asBoolean(false)) {
                        continue;
                    }
                    String text = part.path("text").asString("");
                    if (!text.isBlank()) {
                        if (!answer.isEmpty()) {
                            answer.append("\n");
                        }
                        answer.append(text);
                    }
                }
            }

            if (answer.isEmpty()) {
                return GeminiCallResult.error("Sorry, I couldn't generate a response right now. Please try rephrasing your question.");
            }
            return GeminiCallResult.ok(answer.toString().trim());
        } catch (Exception e) {
            System.err.println("Gemini API error: " + e.getMessage());
            return GeminiCallResult.error("Sorry, I ran into a connection issue while reaching the AI service. Please try again in a moment.");
        }
    }

    private AiReply unconfiguredReply() {
        return new AiReply(
                "Gemini API key is not configured yet. Please add your free key to gemini.api.key in application.properties and restart the app.",
                List.of()
        );
    }

    private String formatApiError(int statusCode, String body) {
        System.err.println("Gemini API HTTP " + statusCode + ": " + body);
        if (statusCode == 400 || statusCode == 403) {
            return "AI API error (" + statusCode + "): Please verify your gemini.api.key and gemini.api.model in application.properties.";
        }
        if (statusCode == 429) {
            return "The free AI rate limit was reached for a moment. Please wait 15–30 seconds and try again.";
        }
        return "The AI service returned an error (HTTP " + statusCode + "). Please try again shortly.";
    }

    private record SearchPlan(boolean needsWebSearch, String searchQuery) {
    }

    private record GeminiCallResult(boolean success, String text, String errorMessage) {
        static GeminiCallResult ok(String text) {
            return new GeminiCallResult(true, text, null);
        }

        static GeminiCallResult error(String errorMessage) {
            return new GeminiCallResult(false, "", errorMessage);
        }
    }

    public record AiReply(String text, List<SourceLink> sources) {
    }
}