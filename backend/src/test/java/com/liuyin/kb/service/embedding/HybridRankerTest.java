package com.liuyin.kb.service.embedding;

import java.util.List;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.service.SearchCandidate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HybridRankerTest {

    private final EmbeddingProperties properties = properties();
    private final HybridRanker ranker = new HybridRanker(properties);

    @Test
    void combinesSemanticAndLexicalRanksWithWeights() {
        SearchCandidate a = candidate(1, "A");
        SearchCandidate b = candidate(2, "B");
        SearchCandidate c = candidate(3, "C");

        List<SearchCandidate> result = ranker.fuse(
                List.of(a, b, c),
                List.of(b, a, c),
                List.of(match(a, 0.9), match(c, 0.8), match(b, 0.7)),
                3);

        assertThat(result).extracting(SearchCandidate::entryId)
                .containsExactly(1L, 3L, 2L);
    }

    @Test
    void preservesLexicalOrderWhenSemanticIsUnavailable() {
        SearchCandidate a = candidate(1, "A");
        SearchCandidate b = candidate(2, "B");

        List<SearchCandidate> result = ranker.fuse(
                List.of(a, b),
                List.of(b, a),
                List.of(),
                2);

        assertThat(result).extracting(SearchCandidate::entryId).containsExactly(2L, 1L);
    }

    private SearchCandidate candidate(long entryId, String title) {
        return new SearchCandidate(
                entryId + 100,
                entryId,
                title,
                "",
                "B站",
                "动机",
                1L,
                "父目的");
    }

    private SemanticRanker.SemanticMatch match(SearchCandidate candidate, double score) {
        return new SemanticRanker.SemanticMatch(candidate.entryId(), score);
    }

    private EmbeddingProperties properties() {
        EmbeddingProperties value = new EmbeddingProperties();
        value.setSemanticWeight(0.7);
        value.setLexicalWeight(0.3);
        value.setRrfK(60);
        return value;
    }
}
