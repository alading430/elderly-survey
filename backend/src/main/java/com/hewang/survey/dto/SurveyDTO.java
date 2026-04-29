package com.hewang.survey.dto;

import lombok.Data;
import java.util.List;

@Data
public class SurveyDTO {
    private String title;
    private String description;
    private Integer status;
    private String startTime;
    private String endTime;
    private List<QuestionDTO> questions;
}
