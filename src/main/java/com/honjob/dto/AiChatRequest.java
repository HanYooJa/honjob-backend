package com.honjob.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AiChatRequest(
        @NotBlank(message = "메시지를 입력해주세요.")
        String message,

        @Valid
        @Size(max = 10)
        List<AiChatHistoryMessage> history
) {
}
