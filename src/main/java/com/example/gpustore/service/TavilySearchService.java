package com.example.gpustore.service;

import com.example.gpustore.model.ChatMessage.SourceLink;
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
public class TavilySearchService {

    private static final String TAVILY_URL = "https://api.tavily.com/search";
    private static final Set<String> SKIP_GREETINGS = Set.of(
            "hi", "hello", "hey", "salam", "assalamualaikum", "thanks", "thank you", "ok", "okay", "bye"
    );

    @Value("${tavily.api.key:}")
    private String apiKey;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public TavilySearchService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank() && !apiKey.startsWith("PASTE_");
    }

    public SearchResult search(String query) {
        if (!isConfigured() || query == null || query.isBlank()) {
            return SearchResult.empty();
        }

        String normalized = query.trim().toLowerCase(Locale.ROOT).replaceAll("[!?.]", "");
        if (normalized.length() < 4 || SKIP_GREETINGS.contains(normalized)) {
            return SearchResult.empty();
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("query", query.length() > 350 ? query.substring(0, 350) : query);
            payload.put("search_depth", "basic");
            payload.put("max_results", 4);
            payload.put("topic", "general");
            payload.put("include_answer", false);

            String jsonBody = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(TAVILY_URL))
                    .header("Authorization", "Bearer " + apiKey.trim())
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                System.err.println("Tavily search returned HTTP " + response.statusCode() + ": " + response.body());
                return SearchResult.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode resultsNode = root.path("results");
            if (!resultsNode.isArray() || resultsNode.isEmpty()) {
                return SearchResult.empty();
            }

            StringBuilder contextBuilder = new StringBuilder();
            List<SourceLink> sources = new ArrayList<>();

            int index = 1;
            for (JsonNode item : resultsNode) {
                String title = item.path("title").asString("").trim();
                String url = item.path("url").asString("").trim();
                String content = item.path("content").asString("").trim();

                if (content.isEmpty()) {
                    continue;
                }
                if (content.length() > 500) {
                    content = content.substring(0, 500) + "...";
                }

                contextBuilder.append("[").append(index).append("] ")
                        .append(title.isEmpty() ? "Web Result" : title)
                        .append("\nURL: ").append(url)
                        .append("\nSnippet: ").append(content)
                        .append("\n\n");

                if (!url.isEmpty()) {
                    sources.add(new SourceLink(title.isEmpty() ? url : title, url));
                }
                index++;
            }

            return new SearchResult(contextBuilder.toString().trim(), sources);
        } catch (Exception e) {
            System.err.println("Tavily search failed: " + e.getMessage());
            return SearchResult.empty();
        }
    }

    public record SearchResult(String formattedContext, List<SourceLink> sources) {
        public static SearchResult empty() {
            return new SearchResult("", List.of());
        }

        public boolean hasResults() {
            return formattedContext != null && !formattedContext.isBlank();
        }
    }
}