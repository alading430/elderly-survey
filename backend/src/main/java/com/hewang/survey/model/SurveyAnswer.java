package com.hewang.survey.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "survey_answer")
public class SurveyAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "survey_id", nullable = false)
    private Long surveyId;

    @Column(name = "respondent_id", length = 64)
    private String respondentId;

    @Lob
    @Column(nullable = false)
    private String answers; // JSON: {"q1":"val1","q2":["a","b"]}

    @Column(length = 100)
    private String community;

    @Lob
    @Column(name = "extra_info")
    private String extraInfo; // 额外的用户信息JSON

    @Column(name = "submit_time")
    private LocalDateTime submitTime = LocalDateTime.now();

    @Column(nullable = false)
    private Boolean valid = true;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;
}
