package com.hewang.survey.repository;

import com.hewang.survey.model.AnalysisReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AnalysisReportRepository extends JpaRepository<AnalysisReport, Long> {
    List<AnalysisReport> findBySurveyIdOrderByCreateTimeDesc(Long surveyId);
}
