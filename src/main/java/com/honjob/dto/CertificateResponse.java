package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class CertificateResponse {

    private Long certificateId;
    private String name;
    private String issuedBy;
    private LocalDate issuedAt;
    private LocalDate expiresAt;
}
