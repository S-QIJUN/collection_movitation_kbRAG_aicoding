package com.liuyin.kb.service.embedding;

import java.util.List;

/**
 * Dense embedding provider used by semantic recall.
 *
 * <p>The version 1 implementation talks to a local Ollama runtime. Keeping this interface
 * provider-neutral means the retrieval layer can later switch to a cloud embedding API or an
 * in-process model without touching indexing or search code.</p>
 */
public interface EmbeddingProvider {

    String model();

    int dimensions();

    float[] embed(String text);

    default List<float[]> embedBatch(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }
}
