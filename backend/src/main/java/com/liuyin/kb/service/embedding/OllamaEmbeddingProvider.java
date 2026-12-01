package com.liuyin.kb.service.embedding;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.liuyin.kb.config.EmbeddingProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class OllamaEmbeddingProvider implements EmbeddingProvider {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmbeddingProvider.class);

    private final RestClient restClient;
    private final EmbeddingProperties properties;

    public OllamaEmbeddingProvider(
            @Qualifier("ollamaEmbeddingRestClient") RestClient restClient,
            EmbeddingProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public String model() {
        return properties.getModel();
    }

    @Override
    public int dimensions() {
        return properties.getDimensions();
    }

    @Override
    public float[] embed(String text) {
        if (text == null || text.isBlank()) {
            throw new EmbeddingException("Embedding 输入不能为空");
        }
        List<float[]> result = embedBatch(List.of(text));
        return result.get(0);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        if (!properties.isEnabled()) {
            throw new EmbeddingException("Embedding 已禁用");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("input", texts);
        body.put("truncate", true);
        body.put("keep_alive", properties.getKeepAlive());

        try {
            JsonNode response = restClient.post()
                    .uri("/api/embed")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                throw new EmbeddingException("Ollama 返回了空响应");
            }
            JsonNode embeddings = response.path("embeddings");
            if (!embeddings.isArray() || embeddings.size() != texts.size()) {
                throw new EmbeddingException("Ollama 返回的 embedding 数量不匹配");
            }

            List<float[]> vectors = new ArrayList<>(texts.size());
            for (JsonNode embedding : embeddings) {
                if (!embedding.isArray() || embedding.size() != properties.getDimensions()) {
                    throw new EmbeddingException("Ollama 返回的向量维度不匹配，期望 "
                            + properties.getDimensions() + " 维");
                }
                float[] vector = new float[embedding.size()];
                for (int i = 0; i < embedding.size(); i++) {
                    vector[i] = (float) embedding.get(i).asDouble();
                }
                vectors.add(EmbeddingVectors.normalize(vector));
            }
            return vectors;
        } catch (RestClientResponseException exception) {
            log.warn("Ollama embedding API returned HTTP {}: {}",
                    exception.getStatusCode().value(),
                    exception.getResponseBodyAsString());
            throw new EmbeddingException("Ollama embedding 请求失败（HTTP "
                    + exception.getStatusCode().value() + "）", exception);
        } catch (ResourceAccessException exception) {
            log.warn("Ollama embedding network error: {}", exception.getMessage());
            throw new EmbeddingException("连接本地 Ollama 失败，请确认 Ollama 正在运行", exception);
        } catch (EmbeddingException exception) {
            throw exception;
        } catch (Exception exception) {
            log.error("Unexpected Ollama embedding error", exception);
            throw new EmbeddingException("Ollama embedding 调用失败", exception);
        }
    }
}
