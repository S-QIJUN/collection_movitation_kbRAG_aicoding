package com.liuyin.kb.dto;

import java.time.Instant;

public record EmbeddingStatusDto(
        boolean enabled,
        boolean ready,
        boolean indexing,
        String model,
        int dimensions,
        int activeEntries,
        int indexedEntries,
        int staleEntries,
        int totalEmbeddings,
        int processedInRun,
        int totalInRun,
        int failedInRun,
        Instant lastIndexedAt,
        String lastError) {
}
