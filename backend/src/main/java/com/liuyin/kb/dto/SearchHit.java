package com.liuyin.kb.dto;

import java.util.List;

public record SearchHit(
        Long nodeId,
        Long entryId,
        String title,
        String platform,
        String whySaved,
        Long purposeId,
        String purposeName,
        List<String> path,
        String reason,
        String answer) {
}
