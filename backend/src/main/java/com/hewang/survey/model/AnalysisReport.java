package com.hewang.survey.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "analysis_report")
public class AnalysisReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "survey_id", nullable = false)
    private Long surveyId;

    @Column(nullable = false, length = 200)
    private String title;

    @Lob
    @Column
    private String reportData; // JSON

    @Lob
    @Column
    private String conclusion;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    @Column(name = "create_time")
    private LocalDateTime createTime = LocalDateTime.now();
}
