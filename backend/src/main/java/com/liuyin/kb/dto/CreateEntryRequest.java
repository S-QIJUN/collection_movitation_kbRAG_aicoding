package com.liuyin.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEntryRequest(
        @NotNull(message = "必须指定父目的")
        Long parentId,

        @NotBlank(message = "标题不能为空")
        @Size(max = 120, message = "标题不能超过 120 个字符")
        String title,

        @Size(max = 500, message = "简介不能超过 500 个字符")
        String description,

        @NotBlank(message = "平台不能为空")
        @Size(max = 40, message = "平台不能超过 40 个字符")
        String platform,

        @NotBlank(message = "链接不能为空")
        @Size(max = 2048, message = "链接过长")
        String url,

        @NotBlank(message = "收藏动机不能为空")
        @Size(max = 50, message = "收藏动机不能超过 50 个字符")
        String whySaved) {
}
