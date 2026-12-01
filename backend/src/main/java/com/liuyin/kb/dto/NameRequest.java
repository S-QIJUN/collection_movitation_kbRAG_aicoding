package com.liuyin.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NameRequest(
        @NotBlank(message = "名称不能为空")
        @Size(max = 80, message = "名称不能超过 80 个字符")
        String name) {
}
