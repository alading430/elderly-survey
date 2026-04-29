package com.hewang.survey.repository;

import com.hewang.survey.model.SurveyQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SurveyQuestionRepository extends JpaRepository<SurveyQuestion, Long> {
    List<SurveyQuestion> findBySurveyIdOrderBySortOrderAsc(Long surveyId);
    void deleteBySurveyId(Long surveyId);
}
