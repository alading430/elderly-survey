package com.hewang.survey.dto;

import lombok.Data;
import java.util.List;

@Data
public class QuestionDTO {
    private String type; // single, multi, text, rank, number
    private String title;
    private List<String> options;
    private Integer sortOrder;
    private Boolean required;
}
