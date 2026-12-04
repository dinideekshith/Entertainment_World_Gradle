package com.example.demo.dto;

public class AIChatResponse {

    private String reply;
    private String model;
    private String timestamp;
    private boolean configured;

    public AIChatResponse() {
    }

    public AIChatResponse(String reply, String model, String timestamp, boolean configured) {
        this.reply = reply;
        this.model = model;
        this.timestamp = timestamp;
        this.configured = configured;
    }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public boolean isConfigured() { return configured; }
    public void setConfigured(boolean configured) { this.configured = configured; }
}
