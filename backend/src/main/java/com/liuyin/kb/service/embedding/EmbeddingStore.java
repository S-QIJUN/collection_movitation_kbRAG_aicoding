package com.liuyin.kb.service.embedding;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.domain.EntryEmbedding;
import com.liuyin.kb.repository.EntryEmbeddingRepository;
import com.liuyin.kb.service.SearchCandidate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmbeddingStore {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingStore.class);

    private final EntryEmbeddingRepository repository;
    private final EmbeddingTextBuilder textBuilder;
    private final EmbeddingProperties properties;

    public EmbeddingStore(EntryEmbeddingRepository repository,
                          EmbeddingTextBuilder textBuilder,
                          EmbeddingProperties properties) {
        this.repository = repository;
        this.textBuilder = textBuilder;
        this.properties = properties;
    }

    public Map<Long, float[]> loadFresh(List<SearchCandidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return Map.of();
        }
        List<Long> entryIds = candidates.stream().map(SearchCandidate::entryId).toList();
        Map<Long, EntryEmbedding> stored = new HashMap<>();
        for (EntryEmbedding embedding : repository.findAllByEntryIdIn(entryIds)) {
            stored.put(embedding.getEntryId(), embedding);
        }

        Map<Long, float[]> fresh = new LinkedHashMap<>();
        for (SearchCandidate candidate : candidates) {
            EntryEmbedding embedding = stored.get(candidate.entryId());
            if (embedding == null || !isFresh(embedding, candidate)) {
                continue;
            }
            try {
                fresh.put(candidate.entryId(),
                        EmbeddingVectors.decode(embedding.getVector(), properties.getDimensions()));
            } catch (IllegalArgumentException exception) {
                log.warn("Ignoring corrupt embedding for entry {}: {}",
                        candidate.entryId(), exception.getMessage());
            }
        }
        return fresh;
    }

    public boolean isFresh(EntryEmbedding embedding, SearchCandidate candidate) {
        if (!properties.getModel().equals(embedding.getModel())
                || embedding.getDimensions() != properties.getDimensions()) {
            return false;
        }
        String expectedHash = textBuilder.contentHash(textBuilder.document(candidate));
        return expectedHash.equals(embedding.getContentHash());
    }

    public long countAll() {
        return repository.count();
    }
}
