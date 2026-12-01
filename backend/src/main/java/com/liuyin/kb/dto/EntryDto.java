package com.liuyin.kb.dto;

import java.time.Instant;

public record EntryDto(
        Long id,
        String url,
        String title,
        String description,
        String platform,
        String whySaved,
        String status,
        Instant createdAt,
        Instant updatedAt) {
}
