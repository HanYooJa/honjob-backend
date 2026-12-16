package com.honjob.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AiChatHistoryMessage (
        @NotBlank
        @Pattern(regexp = "user|assistant")
        String role,

        @NotBlank
        String content
) {
}
