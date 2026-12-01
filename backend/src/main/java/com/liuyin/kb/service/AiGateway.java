package com.liuyin.kb.service;

import java.util.List;

import com.liuyin.kb.dto.WhySavedRequest;

public interface AiGateway {

    boolean isConfigured();

    String generateWhySaved(WhySavedRequest request);

    SearchDecision rerank(String query, List<SearchCandidate> candidates);

    record SearchDecision(boolean matched, Long entryId, String reason, String answer) {

        public static SearchDecision none() {
            return new SearchDecision(false, null, "", "");
        }
    }
}
