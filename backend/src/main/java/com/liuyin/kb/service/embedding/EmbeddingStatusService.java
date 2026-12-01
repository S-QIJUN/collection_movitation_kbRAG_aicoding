package com.liuyin.kb.service.embedding;

import java.util.List;
import java.util.Map;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.dto.EmbeddingStatusDto;
import com.liuyin.kb.service.SearchCandidate;
import com.liuyin.kb.service.SearchCandidateLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingStatusService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingStatusService.class);

    private final EmbeddingProperties properties;
    private final EmbeddingRuntimeState runtimeState;
    private final SearchCandidateLoader candidateLoader;
    private final EmbeddingStore embeddingStore;

    public EmbeddingStatusService(EmbeddingProperties properties,
                                  EmbeddingRuntimeState runtimeState,
                                  SearchCandidateLoader candidateLoader,
                                  EmbeddingStore embeddingStore) {
        this.properties = properties;
        this.runtimeState = runtimeState;
        this.candidateLoader = candidateLoader;
        this.embeddingStore = embeddingStore;
    }

    public EmbeddingStatusDto snapshot() {
        List<SearchCandidate> candidates = candidateLoader.loadActive().candidates();
        int activeEntries = candidates.size();
        int indexedEntries = 0;
        int totalEmbeddings = 0;
        String statusError = runtimeState.getLastError();
        try {
            totalEmbeddings = (int) embeddingStore.countAll();
            if (properties.isEnabled()) {
                Map<Long, float[]> fresh = embeddingStore.loadFresh(candidates);
                indexedEntries = fresh.size();
            }
        } catch (Exception exception) {
            log.warn("Could not compute embedding status: {}", exception.getMessage());
            statusError = exception.getMessage();
        }

        int staleEntries = Math.max(0, activeEntries - indexedEntries);
        boolean ready = properties.isEnabled()
                && !runtimeState.isIndexing()
                && staleEntries == 0;

        return new EmbeddingStatusDto(
                properties.isEnabled(),
                ready,
                runtimeState.isIndexing(),
                properties.getModel(),
                properties.getDimensions(),
                activeEntries,
                indexedEntries,
                staleEntries,
                totalEmbeddings,
                runtimeState.getProcessed(),
                runtimeState.getTotal(),
                runtimeState.getFailed(),
                runtimeState.getLastIndexedAt(),
                statusError);
    }
}
