package com.example.gpustore.service;

import com.example.gpustore.model.ChatMessage;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatSessionStore {

    private static final Duration IDLE_TTL = Duration.ofMinutes(30);
    private static final int MAX_SESSIONS = 500;

    private final Map<String, ChatSession> sessions = new ConcurrentHashMap<>();

    public ChatSession createSession(String ownerSessionId, Long gpuId) {
        evictExpired();
        String chatId = UUID.randomUUID().toString();
        ChatSession chatSession = new ChatSession(chatId, ownerSessionId, gpuId);
        sessions.put(chatId, chatSession);
        return chatSession;
    }

    public Optional<ChatSession> getMatchingSession(String chatId, String ownerSessionId, Long expectedGpuId) {
        evictExpired();
        if (chatId == null || chatId.isBlank()) {
            return Optional.empty();
        }
        ChatSession chatSession = sessions.get(chatId);
        if (chatSession == null) {
            return Optional.empty();
        }
        if (!Objects.equals(chatSession.getOwnerSessionId(), ownerSessionId)
                || !Objects.equals(chatSession.getGpuId(), expectedGpuId)) {
            return Optional.empty();
        }
        chatSession.touch();
        return Optional.of(chatSession);
    }

    public ChatSession getOrCreateForSend(String chatId, String ownerSessionId, Long gpuId) {
        return getMatchingSession(chatId, ownerSessionId, gpuId)
                .orElseGet(() -> createSession(ownerSessionId, gpuId));
    }

    public void removeSession(String chatId, String ownerSessionId) {
        if (chatId == null || chatId.isBlank()) {
            return;
        }
        sessions.computeIfPresent(chatId, (id, existing) ->
                Objects.equals(existing.getOwnerSessionId(), ownerSessionId) ? null : existing
        );
    }

    private void evictExpired() {
        Instant cutoff = Instant.now().minus(IDLE_TTL);
        sessions.entrySet().removeIf(entry -> entry.getValue().getLastAccessed().isBefore(cutoff));

        if (sessions.size() > MAX_SESSIONS) {
            sessions.entrySet().stream()
                    .sorted(Comparator.comparing(e -> e.getValue().getLastAccessed()))
                    .limit(sessions.size() - MAX_SESSIONS)
                    .map(Map.Entry::getKey)
                    .toList()
                    .forEach(sessions::remove);
        }
    }

    public static class ChatSession {
        private final String chatId;
        private final String ownerSessionId;
        private final Long gpuId; // null = General Shopkeeper mode
        private final List<ChatMessage> messages = new ArrayList<>();
        private volatile Instant lastAccessed = Instant.now();

        public ChatSession(String chatId, String ownerSessionId, Long gpuId) {
            this.chatId = chatId;
            this.ownerSessionId = ownerSessionId;
            this.gpuId = gpuId;
        }

        public String getChatId() {
            return chatId;
        }

        public String getOwnerSessionId() {
            return ownerSessionId;
        }

        public Long getGpuId() {
            return gpuId;
        }

        public Instant getLastAccessed() {
            return lastAccessed;
        }

        public void touch() {
            this.lastAccessed = Instant.now();
        }

        public synchronized List<ChatMessage> getMessagesSnapshot() {
            return new ArrayList<>(messages);
        }

        public synchronized void addTurn(String userText, String aiText, List<ChatMessage.SourceLink> sources) {
            messages.add(new ChatMessage("user", userText, List.of()));
            messages.add(new ChatMessage("model", aiText, sources));
            touch();
        }
    }
}