package com.liuyin.kb;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.domain.CollectionEntry;
import com.liuyin.kb.domain.EntryEmbedding;
import com.liuyin.kb.domain.EntryStatus;
import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import com.liuyin.kb.repository.CollectionEntryRepository;
import com.liuyin.kb.repository.EntryEmbeddingRepository;
import com.liuyin.kb.repository.TreeNodeRepository;
import com.liuyin.kb.service.AiGateway;
import com.liuyin.kb.service.SearchCandidate;
import com.liuyin.kb.service.TreeService;
import com.liuyin.kb.service.embedding.EmbeddingProvider;
import com.liuyin.kb.service.embedding.EmbeddingTextBuilder;
import com.liuyin.kb.service.embedding.EmbeddingVectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.embedding.enabled=true",
        "app.embedding.startup-backfill=false"
})
class RagSearchIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TreeService treeService;

    @Autowired
    private TreeNodeRepository treeNodeRepository;

    @Autowired
    private CollectionEntryRepository entryRepository;

    @Autowired
    private EntryEmbeddingRepository embeddingRepository;

    @Autowired
    private EmbeddingTextBuilder textBuilder;

    @Autowired
    private EmbeddingProperties embeddingProperties;

    @MockBean
    private AiGateway aiGateway;

    @MockBean
    private EmbeddingProvider embeddingProvider;

    @Test
    void hybridRetrievalUsesFreshEmbeddingsAndExcludesInvalidEntries() throws Exception {
        when(aiGateway.isConfigured()).thenReturn(true);
        when(embeddingProvider.embed(anyString())).thenReturn(unitVector(0, embeddingProperties.getDimensions()));

        TreeNode root = treeService.requireRoot();
        TreeNode purpose = treeNodeRepository.save(new TreeNode("面试准备", root, NodeType.PURPOSE));

        CollectionEntry relevantEntry = entryRepository.save(new CollectionEntry(
                "https://example.com/jvm",
                "JVM 内存模型速记",
                "面试前快速复习",
                "B站",
                "面试被问内存分区时快速回忆"));
        TreeNode relevantLeaf = new TreeNode("JVM 内存模型速记", purpose, NodeType.LEAF);
        relevantLeaf.setEntry(relevantEntry);
        treeNodeRepository.save(relevantLeaf);
        saveEmbedding(relevantEntry, purpose, unitVector(0, embeddingProperties.getDimensions()));

        CollectionEntry unrelatedEntry = entryRepository.save(new CollectionEntry(
                "https://example.com/photo",
                "旅行夜景人像参数",
                "旅行拍照",
                "小红书",
                "旅行夜拍人像时按此调参数"));
        TreeNode unrelatedLeaf = new TreeNode("旅行夜景人像参数", purpose, NodeType.LEAF);
        unrelatedLeaf.setEntry(unrelatedEntry);
        treeNodeRepository.save(unrelatedLeaf);
        saveEmbedding(unrelatedEntry, purpose, unitVector(1, embeddingProperties.getDimensions()));

        CollectionEntry invalidEntry = entryRepository.save(new CollectionEntry(
                "https://example.com/old",
                "过期的 JVM 题库",
                "旧内容",
                "知乎",
                "曾经想看的旧题库"));
        invalidEntry.setStatus(EntryStatus.INVALID);
        entryRepository.save(invalidEntry);
        TreeNode invalidLeaf = new TreeNode("过期的 JVM 题库", purpose, NodeType.LEAF);
        invalidLeaf.setEntry(invalidEntry);
        treeNodeRepository.save(invalidLeaf);
        saveEmbedding(invalidEntry, purpose, unitVector(0, embeddingProperties.getDimensions()));

        AtomicReference<List<SearchCandidate>> captured = new AtomicReference<>();
        when(aiGateway.rerank(anyString(), anyList())).thenAnswer(invocation -> {
            List<SearchCandidate> candidates = invocation.getArgument(1);
            captured.set(candidates);
            return new AiGateway.SearchDecision(
                    true,
                    candidates.get(0).entryId(),
                    "语义与收藏动机最接近",
                    "先看 JVM 速记。");
        });

        mockMvc.perform(get("/api/embeddings/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.activeEntries").value(2))
                .andExpect(jsonPath("$.indexedEntries").value(2))
                .andExpect(jsonPath("$.staleEntries").value(0));

        mockMvc.perform(post("/api/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"面试前想复习内存分区\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched").value(true))
                .andExpect(jsonPath("$.hit.entryId").value(relevantEntry.getId()))
                .andExpect(jsonPath("$.retrieval.mode").value("hybrid"))
                .andExpect(jsonPath("$.retrieval.semanticUsed").value(true))
                .andExpect(jsonPath("$.retrieval.semanticCandidates").value(2));

        assertThat(captured.get()).isNotEmpty();
        assertThat(captured.get().get(0).entryId()).isEqualTo(relevantEntry.getId());
        assertThat(captured.get())
                .extracting(SearchCandidate::entryId)
                .doesNotContain(invalidEntry.getId());

        when(embeddingProvider.embed(anyString()))
                .thenThrow(new com.liuyin.kb.service.embedding.EmbeddingException("Ollama offline"));

        mockMvc.perform(post("/api/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"再找一次 JVM 收藏\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retrieval.mode").value("lexical"))
                .andExpect(jsonPath("$.retrieval.semanticUsed").value(false));
    }

    private void saveEmbedding(CollectionEntry entry, TreeNode purpose, float[] vector) {
        SearchCandidate candidate = new SearchCandidate(
                entry.getId() + 1000,
                entry.getId(),
                entry.getTitle(),
                entry.getDescription(),
                entry.getPlatform(),
                entry.getWhySaved(),
                purpose.getId(),
                purpose.getName());
        String hash = textBuilder.contentHash(textBuilder.document(candidate));
        embeddingRepository.save(new EntryEmbedding(
                entry.getId(),
                embeddingProperties.getModel(),
                embeddingProperties.getDimensions(),
                EmbeddingVectors.encode(vector),
                hash));
    }

    private float[] unitVector(int index, int dimensions) {
        float[] vector = new float[dimensions];
        vector[index % dimensions] = 1;
        return vector;
    }
}
