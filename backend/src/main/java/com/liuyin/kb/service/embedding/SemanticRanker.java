package com.liuyin.kb.service.embedding;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class SemanticRanker {

    public List<SemanticMatch> rank(float[] queryVector,
                                    Map<Long, float[]> embeddings,
                                    int limit) {
        if (queryVector == null || embeddings == null || embeddings.isEmpty()) {
            return List.of();
        }
        return embeddings.entrySet().stream()
                .map(entry -> new SemanticMatch(
                        entry.getKey(),
                        EmbeddingVectors.cosine(queryVector, entry.getValue())))
                .sorted(Comparator.comparingDouble(SemanticMatch::score).reversed())
                .limit(Math.max(1, limit))
                .toList();
    }

    public record SemanticMatch(Long entryId, double score) {
    }
}
