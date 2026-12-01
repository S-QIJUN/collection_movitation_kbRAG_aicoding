package com.liuyin.kb.dto;

import com.liuyin.kb.domain.EntryStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull(message = "状态不能为空")
        EntryStatus status) {
}
