package com.liuyin.kb.web;

import java.util.Map;

import com.liuyin.kb.dto.EmbeddingStatusDto;
import com.liuyin.kb.service.embedding.EmbeddingIndexService;
import com.liuyin.kb.service.embedding.EmbeddingStatusService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/embeddings")
public class EmbeddingController {

    private final EmbeddingStatusService statusService;
    private final EmbeddingIndexService indexService;

    public EmbeddingController(EmbeddingStatusService statusService,
                               EmbeddingIndexService indexService) {
        this.statusService = statusService;
        this.indexService = indexService;
    }

    @GetMapping("/status")
    public EmbeddingStatusDto status() {
        return statusService.snapshot();
    }

    @PostMapping("/reindex")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> reindex(@RequestBody(required = false) ReindexRequest request) {
        boolean force = request != null && Boolean.TRUE.equals(request.force());
        indexService.reindexAll(force);
        return Map.of("accepted", true, "force", force);
    }

    public record ReindexRequest(Boolean force) {
    }
}
