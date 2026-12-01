package com.liuyin.kb.service;

public record SearchCandidate(
        Long nodeId,
        Long entryId,
        String title,
        String description,
        String platform,
        String whySaved,
        Long purposeId,
        String purposeName) {
}
