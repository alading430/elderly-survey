package com.hewang.survey.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "survey_question")
public class SurveyQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "survey_id", nullable = false)
    private Long surveyId;

    @Column(nullable = false, length = 20)
    private String type; // single, multi, text, rank, number

    @Column(nullable = false, length = 500)
    private String title;

    @Lob
    @Column
    @Setter
    @Getter(AccessLevel.NONE)
    private String options; // JSON array string

    @JsonRawValue
    public String getOptions() {
        return options;
    }

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private Boolean required = true;

    @Column(name = "create_time")
    private LocalDateTime createTime = LocalDateTime.now();
}
