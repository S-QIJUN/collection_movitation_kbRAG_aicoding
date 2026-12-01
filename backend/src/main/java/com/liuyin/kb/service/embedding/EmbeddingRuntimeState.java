package com.liuyin.kb.service.embedding;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

@Component
public class EmbeddingRuntimeState {

    private final AtomicBoolean indexing = new AtomicBoolean(false);
    private final AtomicInteger total = new AtomicInteger(0);
    private final AtomicInteger processed = new AtomicInteger(0);
    private final AtomicInteger failed = new AtomicInteger(0);
    private volatile Instant lastIndexedAt;
    private volatile String lastError;

    public void start(int nextTotal) {
        total.set(nextTotal);
        processed.set(0);
        failed.set(0);
        lastError = null;
        indexing.set(true);
    }

    public void recordSuccess() {
        processed.incrementAndGet();
        lastIndexedAt = Instant.now();
    }

    public void recordFailure(String message) {
        processed.incrementAndGet();
        failed.incrementAndGet();
        lastError = message == null ? "未知错误" : message.substring(0, Math.min(message.length(), 300));
    }

    public void finish() {
        indexing.set(false);
    }

    public boolean isIndexing() {
        return indexing.get();
    }

    public int getTotal() {
        return total.get();
    }

    public int getProcessed() {
        return processed.get();
    }

    public int getFailed() {
        return failed.get();
    }

    public Instant getLastIndexedAt() {
        return lastIndexedAt;
    }

    public String getLastError() {
        return lastError;
    }

    public void clearError() {
        lastError = null;
    }
}
