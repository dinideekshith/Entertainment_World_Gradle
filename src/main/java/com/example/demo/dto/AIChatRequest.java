package com.example.demo.dto;

import java.util.List;

public class AIChatRequest {

    private String message;
    private List<AIChatTurn> history;
    private String pageContext;

    public AIChatRequest() {
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<AIChatTurn> getHistory() { return history; }
    public void setHistory(List<AIChatTurn> history) { this.history = history; }
    public String getPageContext() { return pageContext; }
    public void setPageContext(String pageContext) { this.pageContext = pageContext; }

    public static class AIChatTurn {
        private String role;
        private String text;

        public AIChatTurn() {
        }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
    }
}
