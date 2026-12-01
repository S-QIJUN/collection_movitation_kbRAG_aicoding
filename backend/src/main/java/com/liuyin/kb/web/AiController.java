package com.liuyin.kb.web;

import com.liuyin.kb.dto.WhySavedRequest;
import com.liuyin.kb.dto.WhySavedResponse;
import com.liuyin.kb.service.AiGateway;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiGateway aiGateway;

    public AiController(AiGateway aiGateway) {
        this.aiGateway = aiGateway;
    }

    @PostMapping("/why-saved")
    public WhySavedResponse generateWhySaved(@Valid @RequestBody WhySavedRequest request) {
        return new WhySavedResponse(aiGateway.generateWhySaved(request));
    }
}
