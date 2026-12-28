package com.example.gpustore.model;

import java.io.Serializable;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChatMessage implements Serializable {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private final String role; // "user" or "model"
    private final String text;
    private final String time;
    private final List<SourceLink> sources;

    public ChatMessage(String role, String text, List<SourceLink> sources) {
        this.role = role;
        this.text = text;
        this.time = LocalTime.now().format(TIME_FMT);
        this.sources = sources != null ? new ArrayList<>(sources) : new ArrayList<>();
    }

    public String getRole() {
        return role;
    }

    public String getText() {
        return text;
    }

    public String getTime() {
        return time;
    }

    public List<SourceLink> getSources() {
        return sources;
    }

    public boolean isUser() {
        return "user".equals(role);
    }

    public static class SourceLink implements Serializable {
        private final String title;
        private final String url;

        public SourceLink(String title, String url) {
            this.title = title;
            this.url = url;
        }

        public String getTitle() {
            return title;
        }

        public String getUrl() {
            return url;
        }
    }
}