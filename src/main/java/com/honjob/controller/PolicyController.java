package com.honjob.controller;

import com.honjob.dto.PolicyDetailResponse;
import com.honjob.dto.PolicyListResponse;
import com.honjob.entity.Policy;
import com.honjob.service.PolicyService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/policies")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;

    @GetMapping
    public List<PolicyListResponse> getPolicies(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) Integer age,
            @RequestParam(required = false) String applicationType
    ) {
        return policyService.getPolicies(keyword, region, age, applicationType)
                .stream()
                .map(p -> new PolicyListResponse(
                        p.getPolicyId(),
                        p.getPolicyName(),
                        p.getDescription(),
                        p.getRegion(),
                        p.getMinAge(),
                        p.getMaxAge(),
                        p.getApplicationType(),
                        p.getApplicationStart(),
                        p.getApplicationEnd()
                ))
                .toList();
    }

    @GetMapping("/{policyId}")
    public PolicyDetailResponse getPolicy(@PathVariable Long policyId) {
        Policy p = policyService.getPolicy(policyId);

        return new PolicyDetailResponse(
                p.getPolicyId(),
                p.getPolicyName(),
                p.getDescription(),
                p.getRegion(),
                p.getMinAge(),
                p.getMaxAge(),
                p.getEligibility(),
                p.getSupportDetails(),
                p.getApplicationType(),
                p.getApplicationStart(),
                p.getApplicationEnd(),
                p.getApplicationUrl(),
                p.getSourceUrl(),
                p.getLastVerifiedAt()
        );
    }
}
