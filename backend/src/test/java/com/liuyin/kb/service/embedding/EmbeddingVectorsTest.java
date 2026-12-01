package com.liuyin.kb.service.embedding;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmbeddingVectorsTest {

    @Test
    void normalizesAndComputesCosine() {
        float[] normalized = EmbeddingVectors.normalize(new float[]{3, 4});
        assertThat(normalized[0]).isEqualTo(0.6f);
        assertThat(normalized[1]).isEqualTo(0.8f);
        assertThat(EmbeddingVectors.cosine(new float[]{1, 0}, new float[]{1, 0})).isEqualTo(1.0);
        assertThat(EmbeddingVectors.cosine(new float[]{1, 0}, new float[]{0, 1})).isEqualTo(0.0);
    }

    @Test
    void encodesAndDecodesFloatVector() {
        float[] original = {0.1f, -0.25f, 3.5f};
        float[] decoded = EmbeddingVectors.decode(EmbeddingVectors.encode(original), original.length);
        assertThat(decoded).containsExactly(original);
    }

    @Test
    void rejectsMismatchedDimensions() {
        assertThatThrownBy(() -> EmbeddingVectors.decode(new byte[4], 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("维度");
        assertThatThrownBy(() -> EmbeddingVectors.cosine(new float[]{1}, new float[]{1, 2}))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
