package com.liuyin.kb.dto;

public record HealthResponse(
        String status,
        boolean aiConfigured,
        String model,
        TreeStats stats,
        EmbeddingStatusDto embedding) {
}
