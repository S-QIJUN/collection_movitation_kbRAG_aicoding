package com.liuyin.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WhySavedRequest(
        @NotBlank(message = "请先填写标题")
        @Size(max = 120, message = "标题不能超过 120 个字符")
        String title,

        @Size(max = 500, message = "简介不能超过 500 个字符")
        String description,

        @NotBlank(message = "请先填写平台")
        @Size(max = 40, message = "平台不能超过 40 个字符")
        String platform,

        @NotBlank(message = "缺少父目的")
        @Size(max = 80, message = "父目的名称过长")
        String purposeName) {
}
