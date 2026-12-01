package com.liuyin.kb.service.embedding;

import com.liuyin.kb.config.EmbeddingProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class EmbeddingIndexEvents {

    private final EmbeddingProperties properties;
    private final EmbeddingIndexService indexService;

    public EmbeddingIndexEvents(EmbeddingProperties properties, EmbeddingIndexService indexService) {
        this.properties = properties;
        this.indexService = indexService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEntryChanged(EntryContentChangedEvent event) {
        if (!properties.isEnabled()) {
            return;
        }
        indexService.reindexEntry(event.entryId(), false);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPurposeRenamed(PurposeRenamedEvent event) {
        if (!properties.isEnabled()) {
            return;
        }
        indexService.reindexPurpose(event.purposeId());
    }
}
