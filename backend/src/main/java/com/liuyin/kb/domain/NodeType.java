package com.liuyin.kb.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum NodeType {
    ROOT,
    PURPOSE,
    LEAF;

    @JsonValue
    public String value() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static NodeType fromValue(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.trim().toLowerCase()) {
            case "root" -> ROOT;
            case "purpose" -> PURPOSE;
            case "leaf" -> LEAF;
            default -> throw new IllegalArgumentException("未知的节点类型: " + value);
        };
    }
}
