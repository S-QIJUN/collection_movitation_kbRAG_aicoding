package com.liuyin.kb.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum EntryStatus {
    ACTIVE,
    INVALID;

    @JsonValue
    public String value() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static EntryStatus fromValue(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.trim().toLowerCase()) {
            case "active" -> ACTIVE;
            case "invalid" -> INVALID;
            default -> throw new IllegalArgumentException("未知的收藏状态: " + value);
        };
    }
}
