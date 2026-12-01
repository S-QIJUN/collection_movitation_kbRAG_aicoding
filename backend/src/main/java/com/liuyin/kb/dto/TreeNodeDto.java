package com.liuyin.kb.dto;

import java.time.Instant;
import java.util.List;

public record TreeNodeDto(
        Long id,
        String name,
        String nodeType,
        Long parentId,
        EntryDto entry,
        List<TreeNodeDto> children,
        int leafCount,
        int invalidLeafCount,
        Instant createdAt,
        Instant updatedAt) {
}
