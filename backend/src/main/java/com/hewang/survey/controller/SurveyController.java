package com.hewang.survey.controller;

import com.hewang.survey.dto.AnswerDTO;
import com.hewang.survey.dto.ApiResponse;
import com.hewang.survey.dto.AnalysisResultDTO;
import com.hewang.survey.dto.SurveyDTO;
import com.hewang.survey.model.Survey;
import com.hewang.survey.model.SurveyQuestion;
import com.hewang.survey.repository.SurveyQuestionRepository;
import com.hewang.survey.service.SurveyService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SurveyController {

    private final SurveyService surveyService;
    private final SurveyQuestionRepository questionRepository;

    public SurveyController(SurveyService surveyService, SurveyQuestionRepository questionRepository) {
        this.surveyService = surveyService;
        this.questionRepository = questionRepository;
    }

    // ========== 问卷管理 CRUD ==========

    @GetMapping("/surveys")
    public ApiResponse<List<Survey>> listSurveys() {
        return ApiResponse.success(surveyService.getAllSurveys());
    }

    @GetMapping("/surveys/{id}")
    public ApiResponse<Map<String, Object>> getSurvey(@PathVariable Long id) {
        Survey survey = surveyService.getSurveyWithQuestions(id);
        if (survey == null) {
            return ApiResponse.error(404, "问卷不存在");
        }
        List<SurveyQuestion> questions = questionRepository.findBySurveyIdOrderBySortOrderAsc(id);
        Map<String, Object> result = new HashMap<>();
        result.put("survey", survey);
        result.put("questions", questions);
        return ApiResponse.success(result);
    }

    @PostMapping("/surveys")
    public ApiResponse<Survey> createSurvey(@RequestBody SurveyDTO dto) {
        Survey survey = surveyService.createSurvey(dto);
        return ApiResponse.success(survey);
    }

    @PutMapping("/surveys/{id}")
    public ApiResponse<Survey> updateSurvey(@PathVariable Long id, @RequestBody SurveyDTO dto) {
        Survey survey = surveyService.updateSurvey(id, dto);
        if (survey == null) {
            return ApiResponse.error(404, "问卷不存在");
        }
        return ApiResponse.success(survey);
    }

    @DeleteMapping("/surveys/{id}")
    public ApiResponse<Void> deleteSurvey(@PathVariable Long id) {
        boolean ok = surveyService.deleteSurvey(id);
        return ok ? ApiResponse.success(null) : ApiResponse.error(404, "问卷不存在");
    }

    @PutMapping("/surveys/{id}/status")
    public ApiResponse<Survey> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        SurveyDTO dto = new SurveyDTO();
        dto.setStatus(status);
        Survey survey = surveyService.updateSurvey(id, dto);
        if (survey == null) {
            return ApiResponse.error(404, "问卷不存在");
        }
        return ApiResponse.success(survey);
    }

    // ========== 预制模板 ==========

    @GetMapping("/templates/default")
    public ApiResponse<SurveyDTO> getDefaultTemplate() {
        return ApiResponse.success(surveyService.getDefaultTemplate());
    }

    // ========== 问卷填写 ==========

    @PostMapping("/answers")
    public ApiResponse<Map<String, Long>> submitAnswer(@RequestBody AnswerDTO dto) {
        Long id = surveyService.submitAnswer(dto);
        Map<String, Long> result = new HashMap<>();
        result.put("id", id);
        return ApiResponse.success(result);
    }

    // ========== 数据分析 ==========

    @GetMapping("/analysis/{surveyId}")
    public ApiResponse<AnalysisResultDTO> analyzeSurvey(@PathVariable Long surveyId) {
        AnalysisResultDTO result = surveyService.analyzeSurvey(surveyId);
        return ApiResponse.success(result);
    }

    /**
     * 获取某个服务项的需求详情（选了该服务的所有用户的完整填写数据）
     */
    @GetMapping("/analysis/{surveyId}/filter-service")
    public ApiResponse<Map<String, Object>> filterByService(
            @PathVariable Long surveyId,
            @RequestParam String service) {
        return ApiResponse.success(surveyService.filterByService(surveyId, service));
    }

    // ========== 健康检查 ==========

    @GetMapping("/ping")
    public ApiResponse<String> ping() {
        return ApiResponse.success("pong");
    }
}
