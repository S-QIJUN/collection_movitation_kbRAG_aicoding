package com.liuyin.kb.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.embedding")
public class EmbeddingProperties {

    private boolean enabled = true;
    private boolean startupBackfill = true;
    private String baseUrl = "http://127.0.0.1:11434";
    private String model = "qwen3-embedding:4b";
    private int dimensions = 2560;
    private Duration connectTimeout = Duration.ofSeconds(5);
    private Duration readTimeout = Duration.ofSeconds(120);
    private String keepAlive = "30m";
    private int batchSize = 16;
    private int lexicalCandidates = 20;
    private int semanticCandidates = 20;
    private double semanticWeight = 0.7;
    private double lexicalWeight = 0.3;
    private int rrfK = 60;
    private String queryInstruction = "为下面的问题寻找最相关的个人收藏，重点关注收藏动机和使用场景：";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isStartupBackfill() {
        return startupBackfill;
    }

    public void setStartupBackfill(boolean startupBackfill) {
        this.startupBackfill = startupBackfill;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getDimensions() {
        return dimensions;
    }

    public void setDimensions(int dimensions) {
        this.dimensions = dimensions;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }

    public String getKeepAlive() {
        return keepAlive;
    }

    public void setKeepAlive(String keepAlive) {
        this.keepAlive = keepAlive;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public int getLexicalCandidates() {
        return lexicalCandidates;
    }

    public void setLexicalCandidates(int lexicalCandidates) {
        this.lexicalCandidates = lexicalCandidates;
    }

    public int getSemanticCandidates() {
        return semanticCandidates;
    }

    public void setSemanticCandidates(int semanticCandidates) {
        this.semanticCandidates = semanticCandidates;
    }

    public double getSemanticWeight() {
        return semanticWeight;
    }

    public void setSemanticWeight(double semanticWeight) {
        this.semanticWeight = semanticWeight;
    }

    public double getLexicalWeight() {
        return lexicalWeight;
    }

    public void setLexicalWeight(double lexicalWeight) {
        this.lexicalWeight = lexicalWeight;
    }

    public int getRrfK() {
        return rrfK;
    }

    public void setRrfK(int rrfK) {
        this.rrfK = rrfK;
    }

    public String getQueryInstruction() {
        return queryInstruction;
    }

    public void setQueryInstruction(String queryInstruction) {
        this.queryInstruction = queryInstruction;
    }
}
