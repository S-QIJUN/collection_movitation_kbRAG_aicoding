package com.liuyin.kb.web;

import com.liuyin.kb.config.AiProperties;
import com.liuyin.kb.dto.HealthResponse;
import com.liuyin.kb.service.AiGateway;
import com.liuyin.kb.service.TreeService;
import com.liuyin.kb.service.embedding.EmbeddingStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final AiGateway aiGateway;
    private final AiProperties aiProperties;
    private final TreeService treeService;
    private final EmbeddingStatusService embeddingStatusService;

    public HealthController(AiGateway aiGateway,
                            AiProperties aiProperties,
                            TreeService treeService,
                            EmbeddingStatusService embeddingStatusService) {
        this.aiGateway = aiGateway;
        this.aiProperties = aiProperties;
        this.treeService = treeService;
        this.embeddingStatusService = embeddingStatusService;
    }

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse(
                "ok",
                aiGateway.isConfigured(),
                aiProperties.getModel(),
                treeService.getStats(),
                embeddingStatusService.snapshot());
    }
}
