package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CertificateCreateResponse {

    private Long certificateId;
    private String name;
}
