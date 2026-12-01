package com.liuyin.kb.service.embedding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.domain.EntryEmbedding;
import com.liuyin.kb.domain.NodeType;
import com.liuyin.kb.domain.TreeNode;
import com.liuyin.kb.repository.EntryEmbeddingRepository;
import com.liuyin.kb.repository.TreeNodeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingIndexService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingIndexService.class);

    private final EmbeddingProperties properties;
    private final EmbeddingProvider provider;
    private final EntryEmbeddingRepository embeddingRepository;
    private final TreeNodeRepository treeNodeRepository;
    private final EmbeddingTextBuilder textBuilder;
    private final EmbeddingRuntimeState runtimeState;

    public EmbeddingIndexService(EmbeddingProperties properties,
                                 EmbeddingProvider provider,
                                 EntryEmbeddingRepository embeddingRepository,
                                 TreeNodeRepository treeNodeRepository,
                                 EmbeddingTextBuilder textBuilder,
                                 EmbeddingRuntimeState runtimeState) {
        this.properties = properties;
        this.provider = provider;
        this.embeddingRepository = embeddingRepository;
        this.treeNodeRepository = treeNodeRepository;
        this.textBuilder = textBuilder;
        this.runtimeState = runtimeState;
    }

    @Async("embeddingExecutor")
    public void warmUp() {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            provider.embed("收藏动机知识库语义检索预热");
            log.info("Ollama embedding model is warm: {}", properties.getModel());
        } catch (Exception exception) {
            log.warn("Embedding warm-up failed: {}", exception.getMessage());
            runtimeState.recordFailure(exception.getMessage());
        }
    }

    @Async("embeddingExecutor")
    public void reindexEntry(Long entryId, boolean force) {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            boolean indexed = reindexOne(entryId, force);
            if (indexed) {
                runtimeState.recordSuccess();
            }
        } catch (Exception exception) {
            log.warn("Failed to index entry {}: {}", entryId, exception.getMessage());
            runtimeState.recordFailure(exception.getMessage());
        }
    }

    @Async("embeddingExecutor")
    public void reindexPurpose(Long purposeId) {
        if (!properties.isEnabled()) {
            return;
        }
        List<TreeNode> leaves = treeNodeRepository.findByParentIdOrderByCreatedAtAscIdAsc(purposeId);
        for (TreeNode leaf : leaves) {
            if (leaf.getEntry() == null) {
                continue;
            }
            try {
                boolean indexed = reindexOne(leaf.getEntry().getId(), true);
                if (indexed) {
                    runtimeState.recordSuccess();
                }
            } catch (Exception exception) {
                log.warn("Failed to index entry {} after purpose rename: {}",
                        leaf.getEntry().getId(), exception.getMessage());
                runtimeState.recordFailure(exception.getMessage());
            }
        }
    }

    @Async("embeddingExecutor")
    public void reindexAll(boolean force) {
        if (!properties.isEnabled()) {
            return;
        }

        List<TreeNode> leaves = treeNodeRepository.findByNodeTypeOrderByCreatedAtAscIdAsc(NodeType.LEAF);
        List<Document> documents = new ArrayList<>();
        List<Long> entryIds = new ArrayList<>();
        for (TreeNode leaf : leaves) {
            if (leaf.getEntry() == null || leaf.getParent() == null) {
                continue;
            }
            String text = textBuilder.document(
                    leaf.getEntry().getTitle(),
                    leaf.getEntry().getDescription(),
                    leaf.getEntry().getPlatform(),
                    leaf.getEntry().getWhySaved(),
                    leaf.getParent().getName());
            documents.add(new Document(leaf.getEntry().getId(), text, textBuilder.contentHash(text)));
            entryIds.add(leaf.getEntry().getId());
        }

        Map<Long, EntryEmbedding> existing = new HashMap<>();
        if (!entryIds.isEmpty()) {
            for (EntryEmbedding embedding : embeddingRepository.findAllByEntryIdIn(entryIds)) {
                existing.put(embedding.getEntryId(), embedding);
            }
        }
        List<Document> dirty = documents.stream()
                .filter(document -> force || !isFresh(existing.get(document.entryId()), document))
                .toList();

        runtimeState.start(dirty.size());
        try {
            int batchSize = Math.max(1, Math.min(32, properties.getBatchSize()));
            for (int start = 0; start < dirty.size(); start += batchSize) {
                List<Document> batch = dirty.subList(start, Math.min(start + batchSize, dirty.size()));
                indexBatch(batch);
            }
            log.info("Embedding reindex finished: {} checked, {} reindexed",
                    documents.size(), dirty.size());
        } finally {
            runtimeState.finish();
        }
    }

    private void indexBatch(List<Document> batch) {
        try {
            List<String> texts = batch.stream().map(Document::text).toList();
            List<float[]> vectors = provider.embedBatch(texts);
            for (int i = 0; i < batch.size(); i++) {
                Document document = batch.get(i);
                try {
                    Document latest = loadDocument(document.entryId());
                    if (latest == null || !latest.hash().equals(document.hash())) {
                        runtimeState.recordFailure("收藏内容在索引期间发生变化，等待下一次重建");
                        continue;
                    }
                    save(latest, vectors.get(i));
                    runtimeState.recordSuccess();
                } catch (Exception exception) {
                    log.warn("Failed to save embedding for entry {}: {}",
                            document.entryId(), exception.getMessage());
                    runtimeState.recordFailure(exception.getMessage());
                }
            }
        } catch (Exception batchException) {
            log.warn("Batch embedding failed, retrying entries one by one: {}",
                    batchException.getMessage());
            for (Document document : batch) {
                try {
                    boolean indexed = reindexOne(document.entryId(), true);
                    if (indexed) {
                        runtimeState.recordSuccess();
                    }
                } catch (Exception exception) {
                    log.warn("Failed to index entry {}: {}", document.entryId(), exception.getMessage());
                    runtimeState.recordFailure(exception.getMessage());
                }
            }
        }
    }

    private boolean reindexOne(Long entryId, boolean force) {
        for (int attempt = 0; attempt < 2; attempt++) {
            Document document = loadDocument(entryId);
            if (document == null) {
                return false;
            }
            EntryEmbedding existing = embeddingRepository.findByEntryId(entryId).orElse(null);
            if (!force && isFresh(existing, document)) {
                return false;
            }

            float[] vector = provider.embed(document.text());
            Document latest = loadDocument(entryId);
            if (latest == null) {
                return false;
            }
            if (!latest.hash().equals(document.hash())) {
                continue;
            }
            save(latest, vector);
            return true;
        }
        throw new EmbeddingException("收藏内容在索引期间多次变化，已延后重建");
    }

    private Document loadDocument(Long entryId) {
        TreeNode leaf = treeNodeRepository.findByEntryIdAndNodeType(entryId, NodeType.LEAF)
                .orElse(null);
        if (leaf == null || leaf.getEntry() == null || leaf.getParent() == null) {
            return null;
        }
        String text = textBuilder.document(
                leaf.getEntry().getTitle(),
                leaf.getEntry().getDescription(),
                leaf.getEntry().getPlatform(),
                leaf.getEntry().getWhySaved(),
                leaf.getParent().getName());
        return new Document(entryId, text, textBuilder.contentHash(text));
    }

    private boolean isFresh(EntryEmbedding existing, Document document) {
        return existing != null
                && properties.getModel().equals(existing.getModel())
                && existing.getDimensions() == properties.getDimensions()
                && existing.getVector() != null
                && existing.getVector().length == properties.getDimensions() * Float.BYTES
                && document.hash().equals(existing.getContentHash());
    }

    private void save(Document document, float[] vector) {
        EntryEmbedding embedding = embeddingRepository.findByEntryId(document.entryId())
                .orElseGet(EntryEmbedding::new);
        embedding.setEntryId(document.entryId());
        embedding.setModel(properties.getModel());
        embedding.setDimensions(properties.getDimensions());
        embedding.setContentHash(document.hash());
        embedding.setVector(EmbeddingVectors.encode(vector));
        embeddingRepository.save(embedding);
    }

    private record Document(Long entryId, String text, String hash) {
    }
}
