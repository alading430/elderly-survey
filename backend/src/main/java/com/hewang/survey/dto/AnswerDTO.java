package com.hewang.survey.dto;

import lombok.Data;
import java.util.Map;

@Data
public class AnswerDTO {
    private Long surveyId;
    private String respondentId;
    private Map<String, Object> answers; // question_id -> value
    private String community;
    private Map<String, String> extraInfo;
    private Integer durationSeconds;
}
