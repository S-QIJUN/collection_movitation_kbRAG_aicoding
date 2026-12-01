package com.liuyin.kb.service.embedding;

import com.liuyin.kb.config.EmbeddingProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmbeddingTextBuilderTest {

    private final EmbeddingProperties properties = properties();
    private final EmbeddingTextBuilder builder = new EmbeddingTextBuilder(properties);

    @Test
    void buildsDocumentFromMotivationAndContext() {
        String text = builder.document(
                "JVM 内存模型速记", "讲堆栈和方法区", "B站",
                "面试被问内存分区时快速回忆", "面试准备");

        assertThat(text)
                .contains("父目的：面试准备")
                .contains("收藏动机：面试被问内存分区时快速回忆")
                .contains("标题：JVM 内存模型速记")
                .contains("简介：讲堆栈和方法区")
                .contains("平台：B站")
                .doesNotContain("https://");
    }

    @Test
    void queryIncludesInstruction() {
        assertThat(builder.query("明天旅行拍夜景")).contains("重点关注收藏动机").contains("明天旅行拍夜景");
    }

    @Test
    void hashChangesWhenSemanticFieldsChange() {
        String first = builder.contentHash(builder.document("标题", "简介", "B站", "动机一", "父目的"));
        String second = builder.contentHash(builder.document("标题", "简介", "B站", "动机二", "父目的"));
        String third = builder.contentHash(builder.document("标题", "简介", "B站", "动机一", "新父目的"));

        assertThat(first).hasSize(64).isNotEqualTo(second).isNotEqualTo(third);
    }

    private EmbeddingProperties properties() {
        EmbeddingProperties value = new EmbeddingProperties();
        value.setModel("qwen3-embedding:4b");
        value.setDimensions(2560);
        value.setQueryInstruction("为下面的问题寻找最相关的个人收藏，重点关注收藏动机和使用场景：");
        return value;
    }
}
