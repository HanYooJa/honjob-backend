package com.honjob.dto;

import java.util.List;

public record AiChatResponse(
        String answer,
        List<AiChatJobResponse> recommendations,
        String intent,
        List<AiChatPolicyResponse> policies,
        AiChatCommuteData commuteData
) {
    public AiChatResponse(
            String answer,
            List<AiChatJobResponse> recommendations,
            String intent,
            List<AiChatPolicyResponse> policies
    ) {
        this(
                answer,
                recommendations,
                intent,
                policies,
                null
        );
    }
}