package com.liuyin.kb.service.embedding;

import com.liuyin.kb.config.EmbeddingProperties;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class EmbeddingStartupRunner {

    private final EmbeddingProperties properties;
    private final EmbeddingIndexService indexService;

    public EmbeddingStartupRunner(EmbeddingProperties properties, EmbeddingIndexService indexService) {
        this.properties = properties;
        this.indexService = indexService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmUpAndBackfill() {
        if (!properties.isEnabled()) {
            return;
        }
        indexService.warmUp();
        if (properties.isStartupBackfill()) {
            indexService.reindexAll(false);
        }
    }
}
