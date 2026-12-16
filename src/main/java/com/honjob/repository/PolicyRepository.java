package com.honjob.repository;

import com.honjob.entity.Policy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PolicyRepository extends JpaRepository<Policy, Long> {

    @Query("""
            SELECT p FROM Policy p
            WHERE (:keyword IS NULL
                   OR p.policyName LIKE CONCAT('%', :keyword, '%')
                   OR p.description LIKE CONCAT('%', :keyword, '%'))
              AND (
                   :region IS NULL
                   OR p.region IS NULL
                   OR p.region = '전국'
                   OR p.region LIKE CONCAT('%', :region, '%')

                   OR (
                       :region IN ('경기도', '경기')
                       AND p.region IN (
                           '수원시', '용인시', '고양시', '화성시',
                           '성남시', '부천시', '남양주시', '안산시',
                           '평택시', '안양시', '시흥시', '파주시',
                           '김포시', '의정부시', '광주시', '하남시',
                           '광명시', '군포시', '양주시', '오산시',
                           '이천시', '안성시', '구리시', '의왕시',
                           '포천시', '양평군', '여주시', '동두천시',
                           '과천시', '가평군', '연천군'
                       )
                   )

                   OR (
                       :region IN (
                           '수원시', '용인시', '고양시', '화성시',
                           '성남시', '부천시', '남양주시', '안산시',
                           '평택시', '안양시', '시흥시', '파주시',
                           '김포시', '의정부시', '광주시', '하남시',
                           '광명시', '군포시', '양주시', '오산시',
                           '이천시', '안성시', '구리시', '의왕시',
                           '포천시', '양평군', '여주시', '동두천시',
                           '과천시', '가평군', '연천군'
                       )
                       AND p.region IN ('경기도', '경기')
                   )
              )
              AND (:age IS NULL
                   OR ((p.minAge IS NULL OR p.minAge <= :age)
                   AND (p.maxAge IS NULL OR p.maxAge >= :age)))
              AND (:applicationType IS NULL
                   OR p.applicationType = :applicationType)
            ORDER BY p.policyId DESC
            """)
    List<Policy> searchPolicies(
            @Param("keyword") String keyword,
            @Param("region") String region,
            @Param("age") Integer age,
            @Param("applicationType") String applicationType
    );
}
