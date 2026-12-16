package com.honjob.service;

import com.honjob.entity.Policy;
import com.honjob.exception.ApiException;
import com.honjob.repository.PolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PolicyService {

    private final PolicyRepository policyRepository;

    public List<Policy> getPolicies(
            String keyword,
            String region,
            Integer age,
            String applicationType
    ) {
        return policyRepository.searchPolicies(
                keyword,
                region,
                age,
                applicationType
        );
    }

    public Policy getPolicy(Long policyId) {
        return policyRepository.findById(policyId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "POLICY_NOT_FOUND",
                        "해당 정책을 찾을 수 없습니다. policyId: " + policyId
                ));
    }
}