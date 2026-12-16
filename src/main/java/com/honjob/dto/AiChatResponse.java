package com.honjob.dto;

import java.util.List;

public record AiChatResponse(
        String answer,
        List<AiChatJobResponse> recommendations,
        String intent,
        List<AiChatPolicyResponse> policies
) {
}
