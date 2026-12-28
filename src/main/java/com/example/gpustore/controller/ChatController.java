package com.example.gpustore.controller;

import com.example.gpustore.model.ChatMessage;
import com.example.gpustore.model.ChatMessage.SourceLink;
import com.example.gpustore.model.Gpu;
import com.example.gpustore.service.AiShopkeeperService;
import com.example.gpustore.service.AiShopkeeperService.AiReply;
import com.example.gpustore.service.ChatMarkdownFormatter;
import com.example.gpustore.service.ChatSessionStore;
import com.example.gpustore.service.ChatSessionStore.ChatSession;
import com.example.gpustore.service.GpuService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/chat")
public class ChatController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private final GpuService gpuService;
    private final AiShopkeeperService aiShopkeeperService;
    private final ChatSessionStore chatSessionStore;
    private final ChatMarkdownFormatter markdownFormatter;

    public ChatController(GpuService gpuService,
                          AiShopkeeperService aiShopkeeperService,
                          ChatSessionStore chatSessionStore,
                          ChatMarkdownFormatter markdownFormatter) {
        this.gpuService = gpuService;
        this.aiShopkeeperService = aiShopkeeperService;
        this.chatSessionStore = chatSessionStore;
        this.markdownFormatter = markdownFormatter;
    }

    @GetMapping
    public String showChat(@RequestParam(required = false) Long gpuId,
                           @RequestParam(required = false) String chatId,
                           HttpSession httpSession,
                           Model model) {

        Gpu focusedGpu = null;
        if (gpuId != null) {
            focusedGpu = gpuService.getGpuById(gpuId)
                    .filter(Gpu::isActive)
                    .orElse(null);
            if (focusedGpu == null) {
                return "redirect:/chat";
            }
        }

        Long targetGpuId = focusedGpu != null ? focusedGpu.getId() : null;
        String ownerSessionId = httpSession.getId();

        Optional<ChatSession> existing = chatSessionStore.getMatchingSession(chatId, ownerSessionId, targetGpuId);
        if (existing.isEmpty()) {
            ChatSession created = chatSessionStore.createSession(ownerSessionId, targetGpuId);
            return redirectUrl(targetGpuId, created.getChatId());
        }

        ChatSession chatSession = existing.get();
        List<ChatMessageView> messageViews = chatSession.getMessagesSnapshot().stream()
                .map(this::toView)
                .toList();

        long inStockCount = gpuService.getAllGpus().stream()
                .filter(g -> g.isActive() && g.isInStock())
                .count();

        model.addAttribute("chatId", chatSession.getChatId());
        model.addAttribute("focusedGpu", focusedGpu);
        model.addAttribute("messages", messageViews);
        model.addAttribute("inStockCount", inStockCount);
        model.addAttribute("webSearchEnabled", aiShopkeeperService.isWebSearchEnabled());
        model.addAttribute("geminiConfigured", aiShopkeeperService.isGeminiConfigured());

        return "chat";
    }

    @PostMapping("/send-ajax")
    @ResponseBody
    public ResponseEntity<ChatAjaxResponse> sendMessageAjax(@RequestParam String message,
                                                            @RequestParam(required = false) String chatId,
                                                            @RequestParam(required = false) Long gpuId,
                                                            HttpSession httpSession) {
        if (message == null || message.isBlank()) {
            return ResponseEntity.badRequest().body(
                    new ChatAjaxResponse(false, "Please type a message first.", chatId, "", currentTime(), false, List.of())
            );
        }

        String trimmedMessage = message.trim();
        Gpu focusedGpu = null;
        if (gpuId != null) {
            focusedGpu = gpuService.getGpuById(gpuId)
                    .filter(Gpu::isActive)
                    .orElse(null);
            if (focusedGpu == null) {
                return ResponseEntity.badRequest().body(
                        new ChatAjaxResponse(false, "This GPU is no longer available. Please open General AI Shopkeeper.", chatId, "", currentTime(), false, List.of())
                );
            }
        }

        Long targetGpuId = focusedGpu != null ? focusedGpu.getId() : null;
        ChatSession chatSession = chatSessionStore.getOrCreateForSend(chatId, httpSession.getId(), targetGpuId);

        AiReply reply;
        if (focusedGpu != null) {
            reply = aiShopkeeperService.askAboutSingleGpu(focusedGpu, trimmedMessage, chatSession.getMessagesSnapshot());
        } else {
            reply = aiShopkeeperService.askGeneralShopkeeper(trimmedMessage, chatSession.getMessagesSnapshot());
        }

        chatSession.addTurn(trimmedMessage, reply.text(), reply.sources());
        boolean usedWeb = reply.sources() != null && !reply.sources().isEmpty();
        String aiHtml = markdownFormatter.toHtml(reply.text());

        return ResponseEntity.ok(new ChatAjaxResponse(
                true,
                "",
                chatSession.getChatId(),
                aiHtml,
                currentTime(),
                usedWeb,
                reply.sources() != null ? reply.sources() : List.of()
        ));
    }

    @PostMapping("/send")
    public String sendMessage(@RequestParam String message,
                              @RequestParam(required = false) String chatId,
                              @RequestParam(required = false) Long gpuId,
                              HttpSession httpSession) {

        if (message == null || message.isBlank()) {
            return redirectUrl(gpuId, chatId);
        }

        String trimmedMessage = message.trim();
        Gpu focusedGpu = null;
        if (gpuId != null) {
            focusedGpu = gpuService.getGpuById(gpuId)
                    .filter(Gpu::isActive)
                    .orElse(null);
            if (focusedGpu == null) {
                return "redirect:/chat";
            }
        }

        Long targetGpuId = focusedGpu != null ? focusedGpu.getId() : null;
        ChatSession chatSession = chatSessionStore.getOrCreateForSend(chatId, httpSession.getId(), targetGpuId);

        AiReply reply;
        if (focusedGpu != null) {
            reply = aiShopkeeperService.askAboutSingleGpu(focusedGpu, trimmedMessage, chatSession.getMessagesSnapshot());
        } else {
            reply = aiShopkeeperService.askGeneralShopkeeper(trimmedMessage, chatSession.getMessagesSnapshot());
        }

        chatSession.addTurn(trimmedMessage, reply.text(), reply.sources());
        return redirectUrl(targetGpuId, chatSession.getChatId());
    }

    @PostMapping("/clear")
    public String clearChat(@RequestParam(required = false) String chatId,
                            @RequestParam(required = false) Long gpuId,
                            HttpSession httpSession) {
        chatSessionStore.removeSession(chatId, httpSession.getId());
        return gpuId != null ? "redirect:/chat?gpuId=" + gpuId : "redirect:/chat";
    }

    @PostMapping("/destroy")
    @ResponseBody
    public ResponseEntity<Void> destroyOnTabClose(@RequestParam String chatId,
                                                  HttpSession httpSession) {
        chatSessionStore.removeSession(chatId, httpSession.getId());
        return ResponseEntity.noContent().build();
    }

    private ChatMessageView toView(ChatMessage msg) {
        String html = msg.isUser() ? "" : markdownFormatter.toHtml(msg.getText());
        return new ChatMessageView(msg.isUser(), msg.getText(), html, msg.getTime(), msg.getSources());
    }

    private String currentTime() {
        return LocalTime.now().format(TIME_FMT);
    }

    private String redirectUrl(Long gpuId, String chatId) {
        if (chatId == null || chatId.isBlank()) {
            return gpuId != null ? "redirect:/chat?gpuId=" + gpuId : "redirect:/chat";
        }
        return gpuId != null
                ? "redirect:/chat?gpuId=" + gpuId + "&chatId=" + chatId
                : "redirect:/chat?chatId=" + chatId;
    }

    public record ChatMessageView(
            boolean user,
            String text,
            String html,
            String time,
            List<SourceLink> sources
    ) {
    }

    public record ChatAjaxResponse(
            boolean success,
            String error,
            String chatId,
            String aiHtml,
            String time,
            boolean usedWeb,
            List<SourceLink> sources
    ) {
    }
}