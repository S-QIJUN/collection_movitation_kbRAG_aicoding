package com.liuyin.kb.service;

import java.util.List;
import java.util.Map;

import com.liuyin.kb.config.AiProperties;
import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.dto.RetrievalInfo;
import com.liuyin.kb.dto.SearchHit;
import com.liuyin.kb.dto.SearchResponse;
import com.liuyin.kb.service.embedding.EmbeddingProvider;
import com.liuyin.kb.service.embedding.EmbeddingStore;
import com.liuyin.kb.service.embedding.EmbeddingTextBuilder;
import com.liuyin.kb.service.embedding.HybridRanker;
import com.liuyin.kb.service.embedding.SemanticRanker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final SearchCandidateLoader candidateLoader;
    private final AiGateway aiGateway;
    private final AiProperties aiProperties;
    private final EmbeddingProperties embeddingProperties;
    private final EmbeddingProvider embeddingProvider;
    private final EmbeddingStore embeddingStore;
    private final EmbeddingTextBuilder embeddingTextBuilder;
    private final SemanticRanker semanticRanker;
    private final HybridRanker hybridRanker;
    private final LexicalScorer lexicalScorer;

    public SearchService(SearchCandidateLoader candidateLoader,
                         AiGateway aiGateway,
                         AiProperties aiProperties,
                         EmbeddingProperties embeddingProperties,
                         EmbeddingProvider embeddingProvider,
                         EmbeddingStore embeddingStore,
                         EmbeddingTextBuilder embeddingTextBuilder,
                         SemanticRanker semanticRanker,
                         HybridRanker hybridRanker,
                         LexicalScorer lexicalScorer) {
        this.candidateLoader = candidateLoader;
        this.aiGateway = aiGateway;
        this.aiProperties = aiProperties;
        this.embeddingProperties = embeddingProperties;
        this.embeddingProvider = embeddingProvider;
        this.embeddingStore = embeddingStore;
        this.embeddingTextBuilder = embeddingTextBuilder;
        this.semanticRanker = semanticRanker;
        this.hybridRanker = hybridRanker;
        this.lexicalScorer = lexicalScorer;
    }

    public SearchResponse search(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.strip();
        if (query.isBlank()) {
            return SearchResponse.notFound("问题不能为空，可以换个具体说法再试。");
        }

        SearchCandidateLoader.Snapshot snapshot = candidateLoader.loadActive();
        if (snapshot.candidates().isEmpty()) {
            return SearchResponse.notFound("收藏库还是空的。先在导图里添加一条收藏，让 AI 有东西可找。");
        }

        int finalLimit = Math.max(5, Math.min(20, aiProperties.getMaxSearchCandidates()));
        int lexicalLimit = Math.max(5, embeddingProperties.getLexicalCandidates());
        int semanticLimit = Math.max(5, embeddingProperties.getSemanticCandidates());

        long started = System.nanoTime();
        List<SearchCandidate> lexicalRanked = lexicalScorer.rank(
                query, snapshot.candidates(), lexicalLimit);

        List<SemanticRanker.SemanticMatch> semanticRanked = List.of();
        Map<Long, float[]> embeddings = Map.of();
        boolean semanticUsed = false;

        if (embeddingProperties.isEnabled()) {
            embeddings = embeddingStore.loadFresh(snapshot.candidates());
            if (!embeddings.isEmpty()) {
                try {
                    float[] queryVector = embeddingProvider.embed(embeddingTextBuilder.query(query));
                    semanticRanked = semanticRanker.rank(queryVector, embeddings, semanticLimit);
                    semanticUsed = !semanticRanked.isEmpty();
                } catch (Exception exception) {
                    log.warn("Semantic query embedding failed; falling back to lexical retrieval: {}",
                            exception.getMessage());
                }
            }
        }

        List<SearchCandidate> candidates;
        if (semanticUsed) {
            candidates = hybridRanker.fuse(
                    snapshot.candidates(), lexicalRanked, semanticRanked, finalLimit);
        } else {
            candidates = lexicalRanked.stream().limit(finalLimit).toList();
        }

        RetrievalInfo retrieval = new RetrievalInfo(
                semanticUsed ? "hybrid" : "lexical",
                semanticUsed,
                embeddingProperties.getModel(),
                semanticRanked.size(),
                lexicalRanked.size(),
                candidates.size());

        if (candidates.isEmpty()) {
            return SearchResponse.notFound(
                    "这次没找到真正贴合的收藏。可以换个更具体的说法，或先添加一条。", retrieval);
        }

        AiGateway.SearchDecision decision = aiGateway.rerank(query, candidates);
        if (!decision.matched() || decision.entryId() == null) {
            return SearchResponse.notFound(
                    "这次没找到真正贴合的收藏。可以换个更具体的说法，或先添加一条。", retrieval);
        }

        SearchCandidate chosen = candidates.stream()
                .filter(candidate -> candidate.entryId().equals(decision.entryId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("AI 选择了候选之外的条目"));

        String reason = decision.reason() == null || decision.reason().isBlank()
                ? "它的收藏动机与你当前的问题最接近，而且仍处于有效状态。"
                : decision.reason();
        String answer = decision.answer() == null || decision.answer().isBlank()
                ? "先看这条：「" + chosen.title() + "」。它是你为「" + chosen.purposeName() + "」留下的，或许能直接用上。"
                : decision.answer();

        log.debug("Search finished: mode={}, semantic={}, lexical={}, final={}, durationMs={}",
                retrieval.mode(),
                semanticRanked.size(),
                lexicalRanked.size(),
                candidates.size(),
                (System.nanoTime() - started) / 1_000_000);

        return SearchResponse.found(new SearchHit(
                chosen.nodeId(),
                chosen.entryId(),
                chosen.title(),
                chosen.platform(),
                chosen.whySaved(),
                chosen.purposeId(),
                chosen.purposeName(),
                List.of(snapshot.rootName(), chosen.purposeName()),
                reason,
                answer), retrieval);
    }
}
