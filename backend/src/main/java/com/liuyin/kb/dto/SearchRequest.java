package com.liuyin.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 200, message = "问题不能超过 200 个字符")
        String query) {
}
