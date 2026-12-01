package com.liuyin.kb.service.embedding;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.liuyin.kb.config.EmbeddingProperties;
import com.liuyin.kb.service.SearchCandidate;
import org.springframework.stereotype.Component;

@Component
public class EmbeddingTextBuilder {

    private static final String PROMPT_VERSION = "v1";

    private final EmbeddingProperties properties;

    public EmbeddingTextBuilder(EmbeddingProperties properties) {
        this.properties = properties;
    }

    public String document(SearchCandidate candidate) {
        return document(
                candidate.title(),
                candidate.description(),
                candidate.platform(),
                candidate.whySaved(),
                candidate.purposeName());
    }

    public String document(String title,
                           String description,
                           String platform,
                           String whySaved,
                           String purposeName) {
        StringBuilder text = new StringBuilder();
        append(text, "父目的", purposeName);
        append(text, "收藏动机", whySaved);
        append(text, "标题", title);
        append(text, "简介", description);
        append(text, "平台", platform);
        return text.toString().strip();
    }

    public String query(String query) {
        String instruction = properties.getQueryInstruction() == null
                ? ""
                : properties.getQueryInstruction().strip();
        return (instruction + "\n" + (query == null ? "" : query.strip())).strip();
    }

    public String contentHash(String text) {
        String material = properties.getModel() + "|" + properties.getDimensions()
                + "|" + PROMPT_VERSION + "|" + (text == null ? "" : text);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(material.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private void append(StringBuilder text, String label, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        text.append(label).append('：').append(value.strip()).append('\n');
    }
}
