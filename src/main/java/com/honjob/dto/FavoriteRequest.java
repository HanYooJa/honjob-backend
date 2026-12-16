package com.honjob.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class FavoriteRequest {

    @NotNull(message = "채용공고 ID는 필수입니다.")
    @Positive(message = "채용공고 ID는 양수여야 합니다.")
    private Long jobId;
}