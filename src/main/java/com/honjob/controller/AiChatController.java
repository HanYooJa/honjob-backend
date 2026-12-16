package com.honjob.controller;

import com.honjob.dto.AiChatRequest;
import com.honjob.dto.AiChatResponse;
import com.honjob.response.ApiResponse;
import com.honjob.service.AiChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai/chat")
public class AiChatController {

    private final AiChatService aiChatService;

    public AiChatController(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AiChatResponse>> chat(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody AiChatRequest request
    ) {

        AiChatResponse response =
                aiChatService.chat(userId, request.message(), request.history());

        return ResponseEntity.ok(
                new ApiResponse<>(true, "AI 채팅 응답에 성공했습니다.", response)
        );
    }
}
