package com.hewang.survey.repository;

import com.hewang.survey.model.SurveyAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SurveyAnswerRepository extends JpaRepository<SurveyAnswer, Long> {
    List<SurveyAnswer> findBySurveyId(Long surveyId);
    Long countBySurveyId(Long surveyId);
    Long countBySurveyIdAndValid(Long surveyId, Boolean valid);
}
