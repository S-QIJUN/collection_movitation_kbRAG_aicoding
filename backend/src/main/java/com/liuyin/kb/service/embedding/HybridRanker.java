package com.liuyin.kb.service.embedding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.service.SearchCandidate;
import org.springframework.stereotype.Component;

@Component
public class HybridRanker {

    private final EmbeddingProperties properties;

    public HybridRanker(EmbeddingProperties properties) {
        this.properties = properties;
    }

    public List<SearchCandidate> fuse(List<SearchCandidate> allCandidates,
                                      List<SearchCandidate> lexicalRanked,
                                      List<SemanticRanker.SemanticMatch> semanticRanked,
                                      int limit) {
        Map<Long, SearchCandidate> byId = new HashMap<>();
        Map<Long, Integer> originalOrder = new HashMap<>();
        for (int i = 0; i < allCandidates.size(); i++) {
            SearchCandidate candidate = allCandidates.get(i);
            byId.put(candidate.entryId(), candidate);
            originalOrder.put(candidate.entryId(), i);
        }

        Map<Long, Integer> lexicalRanks = new HashMap<>();
        for (int i = 0; i < lexicalRanked.size(); i++) {
            lexicalRanks.put(lexicalRanked.get(i).entryId(), i + 1);
        }
        Map<Long, Integer> semanticRanks = new HashMap<>();
        for (int i = 0; i < semanticRanked.size(); i++) {
            semanticRanks.put(semanticRanked.get(i).entryId(), i + 1);
        }

        Set<Long> union = new HashSet<>(lexicalRanks.keySet());
        union.addAll(semanticRanks.keySet());

        List<Long> ids = new ArrayList<>(union);
        ids.sort(Comparator
                .comparingDouble((Long id) -> hybridScore(id, lexicalRanks, semanticRanks))
                .reversed()
                .thenComparingInt(id -> originalOrder.getOrDefault(id, Integer.MAX_VALUE)));

        return ids.stream()
                .limit(Math.max(1, limit))
                .map(byId::get)
                .filter(candidate -> candidate != null)
                .toList();
    }

    private double hybridScore(Long entryId,
                               Map<Long, Integer> lexicalRanks,
                               Map<Long, Integer> semanticRanks) {
        double score = 0;
        Integer semanticRank = semanticRanks.get(entryId);
        Integer lexicalRank = lexicalRanks.get(entryId);
        int k = Math.max(1, properties.getRrfK());
        if (semanticRank != null) {
            score += properties.getSemanticWeight() / (k + semanticRank);
        }
        if (lexicalRank != null) {
            score += properties.getLexicalWeight() / (k + lexicalRank);
        }
        return score;
    }
}
