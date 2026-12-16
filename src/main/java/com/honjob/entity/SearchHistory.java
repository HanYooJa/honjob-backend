package com.honjob.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "search_history")
@Getter
@Setter
@NoArgsConstructor
public class SearchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "search_history_id")
    private Long searchHistoryId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(length = 255)
    private String keyword;

    @Column(length = 100)
    private String location;

    @Column(name = "job_category", length = 100)
    private String jobCategory;

    @Column(name = "career_type", length = 20)
    private String careerType;

    @Column(name = "employment_type", length = 30)
    private String employmentType;

    @Column(name = "certificate", length = 100)
    private String certificate;

    @Column(name = "max_commute_time")
    private Integer maxCommuteTime;

    @Column(name = "searched_at", nullable = false)
    private LocalDateTime searchedAt;

    @PrePersist
    protected void prePersist() {
        this.searchedAt = LocalDateTime.now();
    }
}
