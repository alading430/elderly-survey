package com.hewang.survey.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hewang.survey.dto.AnswerDTO;
import com.hewang.survey.dto.AnalysisResultDTO;
import com.hewang.survey.dto.QuestionDTO;
import com.hewang.survey.dto.SurveyDTO;
import com.hewang.survey.model.*;
import com.hewang.survey.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SurveyService {

    private final SurveyRepository surveyRepository;
    private final SurveyQuestionRepository questionRepository;
    private final SurveyAnswerRepository answerRepository;
    private final AnalysisReportRepository reportRepository;
    private final CommunityInfoRepository communityRepository;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // 养老服务预制项
    private static final Map<String, String> SERVICE_OPTIONS = new LinkedHashMap<>();
    static {
        SERVICE_OPTIONS.put("community_canteen", "社区食堂/助餐点");
        SERVICE_OPTIONS.put("home_care", "居家上门服务（保洁/做饭/陪护）");
        SERVICE_OPTIONS.put("medical_care", "医疗护理（量血压/换药/康复指导）");
        SERVICE_OPTIONS.put("chronic_disease", "慢病管理（用药提醒/定期体检）");
        SERVICE_OPTIONS.put("travel_escort", "出行陪护（看病/买菜配人陪）");
        SERVICE_OPTIONS.put("culture_entertainment", "文化娱乐（棋牌/书画/唱歌/舞蹈）");
        SERVICE_OPTIONS.put("elderly_education", "老年教育（智能手机培训/兴趣班）");
        SERVICE_OPTIONS.put("emergency_call", "紧急呼叫/24小时看护");
    }

    public SurveyService(SurveyRepository surveyRepository,
                         SurveyQuestionRepository questionRepository,
                         SurveyAnswerRepository answerRepository,
                         AnalysisReportRepository reportRepository,
                         CommunityInfoRepository communityRepository,
                         ObjectMapper objectMapper) {
        this.surveyRepository = surveyRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.reportRepository = reportRepository;
        this.communityRepository = communityRepository;
        this.objectMapper = objectMapper;
    }

    // ========== 问卷管理 ==========

    public List<Survey> getAllSurveys() {
        List<Survey> surveys = surveyRepository.findAllByOrderByCreateTimeDesc();
        for (Survey survey : surveys) {
            survey.setAnswerCount(answerRepository.countBySurveyId(survey.getId()));
        }
        return surveys;
    }

    public Survey getSurveyWithQuestions(Long id) {
        Survey survey = surveyRepository.findById(id).orElse(null);
        if (survey != null) {
            survey.setAnswerCount(answerRepository.countBySurveyId(survey.getId()));
        }
        return survey;
    }

    @Transactional
    public Survey createSurvey(SurveyDTO dto) {
        Survey survey = new Survey();
        survey.setTitle(dto.getTitle());
        survey.setDescription(dto.getDescription());
        survey.setStatus(dto.getStatus() != null ? dto.getStatus() : 0);
        if (dto.getStartTime() != null) {
            survey.setStartTime(LocalDateTime.parse(dto.getStartTime(), DTF));
        }
        if (dto.getEndTime() != null) {
            survey.setEndTime(LocalDateTime.parse(dto.getEndTime(), DTF));
        }
        survey = surveyRepository.save(survey);

        if (dto.getQuestions() != null) {
            int order = 0;
            for (QuestionDTO q : dto.getQuestions()) {
                SurveyQuestion question = new SurveyQuestion();
                question.setSurveyId(survey.getId());
                question.setType(q.getType());
                question.setTitle(q.getTitle());
                question.setSortOrder(q.getSortOrder() != null ? q.getSortOrder() : order);
                question.setRequired(q.getRequired() != null ? q.getRequired() : true);
                try {
                    question.setOptions(objectMapper.writeValueAsString(
                            q.getOptions() != null ? q.getOptions() : new ArrayList<>()));
                } catch (Exception e) {
                    question.setOptions("[]");
                }
                questionRepository.save(question);
                order++;
            }
        }

        return survey;
    }

    @Transactional
    public Survey updateSurvey(Long id, SurveyDTO dto) {
        Survey survey = surveyRepository.findById(id).orElse(null);
        if (survey == null) return null;

        if (dto.getTitle() != null) survey.setTitle(dto.getTitle());
        if (dto.getDescription() != null) survey.setDescription(dto.getDescription());
        if (dto.getStatus() != null) survey.setStatus(dto.getStatus());
        survey.setUpdateTime(LocalDateTime.now());
        surveyRepository.save(survey);

        if (dto.getQuestions() != null) {
            questionRepository.deleteBySurveyId(id);
            int order = 0;
            for (QuestionDTO q : dto.getQuestions()) {
                SurveyQuestion question = new SurveyQuestion();
                question.setSurveyId(id);
                question.setType(q.getType());
                question.setTitle(q.getTitle());
                question.setSortOrder(q.getSortOrder() != null ? q.getSortOrder() : order);
                question.setRequired(q.getRequired() != null ? q.getRequired() : true);
                try {
                    question.setOptions(objectMapper.writeValueAsString(
                            q.getOptions() != null ? q.getOptions() : new ArrayList<>()));
                } catch (Exception e) {
                    question.setOptions("[]");
                }
                questionRepository.save(question);
                order++;
            }
        }

        return survey;
    }

    @Transactional
    public boolean deleteSurvey(Long id) {
        if (!surveyRepository.existsById(id)) return false;
        questionRepository.deleteBySurveyId(id);
        surveyRepository.deleteById(id);
        return true;
    }

    // ========== 预制模板 ==========

    public SurveyDTO getDefaultTemplate() {
        SurveyDTO dto = new SurveyDTO();
        dto.setTitle("社区养老服务需求调研");
        dto.setDescription("亲爱的邻居您好！为了让社区养老服务更好地满足您的需要，请花3分钟填写这份问卷。您的意见将直接影响社区养老服务中心的服务规划和资源配置，感谢您的参与！");

        List<QuestionDTO> questions = new ArrayList<>();

        // 1. 基本信息 - 年龄段
        QuestionDTO q1 = new QuestionDTO();
        q1.setType("single");
        q1.setTitle("您的年龄段是？");
        q1.setOptions(List.of("60岁以下", "60-65岁", "66-70岁", "71-75岁", "76岁以上"));
        q1.setSortOrder(0);
        q1.setRequired(true);
        questions.add(q1);

        // 2. 基本信息 - 居住状态
        QuestionDTO q2 = new QuestionDTO();
        q2.setType("single");
        q2.setTitle("您目前的居住状态是？");
        q2.setOptions(List.of("独居（子女不在身边）", "与老伴同住", "与子女同住", "其他"));
        q2.setSortOrder(1);
        q2.setRequired(true);
        questions.add(q2);

        // 3. 服务需求 - 多选
        QuestionDTO q3 = new QuestionDTO();
        q3.setType("multi");
        q3.setTitle("您需要以下哪些养老服务？（可多选）");
        q3.setOptions(new ArrayList<>(SERVICE_OPTIONS.values()));
        q3.setSortOrder(2);
        q3.setRequired(true);
        questions.add(q3);

        // 4. 最需要的三项 - 排序
        QuestionDTO q4 = new QuestionDTO();
        q4.setType("rank");
        q4.setTitle("请选出您最需要的三项服务（按重要程度排序）");
        q4.setOptions(new ArrayList<>(SERVICE_OPTIONS.values()));
        q4.setSortOrder(3);
        q4.setRequired(true);
        questions.add(q4);

        // 5. 月预算
        QuestionDTO q5 = new QuestionDTO();
        q5.setType("single");
        q5.setTitle("您每月愿意为养老服务支付的预算是？");
        q5.setOptions(List.of("暂不考虑付费", "500元以下", "500-1000元", "1000-2000元", "2000元以上"));
        q5.setSortOrder(4);
        q5.setRequired(true);
        questions.add(q5);

        // 6. 服务时间偏好
        QuestionDTO q6 = new QuestionDTO();
        q6.setType("multi");
        q6.setTitle("您希望服务的时间段是？（可多选）");
        q6.setOptions(List.of("上午（8:00-12:00）", "下午（14:00-18:00）", "晚上（18:00-21:00）", "全天"));
        q6.setSortOrder(5);
        q6.setRequired(false);
        questions.add(q6);

        // 7. 意见和建议
        QuestionDTO q7 = new QuestionDTO();
        q7.setType("text");
        q7.setTitle("您对社区养老服务还有什么建议或意见？");
        q7.setOptions(new ArrayList<>());
        q7.setSortOrder(6);
        q7.setRequired(false);
        questions.add(q7);

        dto.setQuestions(questions);
        return dto;
    }

    // ========== 问卷填写 ==========

    @Transactional
    public Long submitAnswer(AnswerDTO dto) {
        SurveyAnswer answer = new SurveyAnswer();
        answer.setSurveyId(dto.getSurveyId());
        answer.setRespondentId(dto.getRespondentId());
        answer.setCommunity(dto.getCommunity());
        answer.setDurationSeconds(dto.getDurationSeconds());

        // 获取当前问卷的所有问题（按sortOrder排序），用于将索引转换为数据库ID
        List<SurveyQuestion> surveyQuestions = questionRepository.findBySurveyIdOrderBySortOrderAsc(dto.getSurveyId());
        Map<Long, Object> answerMap = new HashMap<>();
        if (dto.getAnswers() != null) {
            dto.getAnswers().forEach((key, value) -> {
                try {
                    int idx = Integer.parseInt(key);
                    // 将前端传来的索引转换为question的数据库ID
                    if (idx >= 0 && idx < surveyQuestions.size()) {
                        Long questionId = surveyQuestions.get(idx).getId();
                        answerMap.put(questionId, value);
                    } else {
                        answerMap.put((long) idx, value);
                    }
                } catch (NumberFormatException e) {
                    answerMap.put(0L, value);
                }
            });
        }
        try {
            answer.setAnswers(objectMapper.writeValueAsString(answerMap));
        } catch (Exception e) {
            answer.setAnswers("{}");
        }

        if (dto.getExtraInfo() != null) {
            try {
                answer.setExtraInfo(objectMapper.writeValueAsString(dto.getExtraInfo()));
            } catch (Exception e) {
                answer.setExtraInfo("{}");
            }
        }

        answer = answerRepository.save(answer);
        return answer.getId();
    }

    // ========== 数据分析 ==========

    public AnalysisResultDTO analyzeSurvey(Long surveyId) {
        AnalysisResultDTO result = new AnalysisResultDTO();
        List<SurveyAnswer> answers = answerRepository.findBySurveyId(surveyId);
        List<SurveyQuestion> questions = questionRepository.findBySurveyIdOrderBySortOrderAsc(surveyId);

        // 基础统计
        AnalysisResultDTO.BasicStats stats = new AnalysisResultDTO.BasicStats();
        stats.setTotalResponses(answers.size());
        stats.setValidResponses(answers.stream().filter(SurveyAnswer::getValid).count());
        stats.setCommunityCount((int) answers.stream().map(SurveyAnswer::getCommunity).filter(Objects::nonNull).distinct().count());

        List<SurveyAnswer> validAnswers = answers.stream().filter(SurveyAnswer::getValid).collect(Collectors.toList());
        stats.setCompletionRate(answers.size() > 0 ? (double) validAnswers.size() / answers.size() * 100 : 0);
        result.setBasicStats(stats);

        SurveyQuestion demandQuestion = questions.stream()
                .filter(q -> "multi".equals(q.getType()) && q.getTitle().contains("需要"))
                .findFirst().orElse(null);

        // 需求热度排行
        if (demandQuestion != null) {
            Map<String, Long> demandCount = new HashMap<>();
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object val = ans.get(demandQuestion.getId());
                    if (val instanceof List) {
                        for (Object v : (List) val) {
                            String key = v.toString();
                            demandCount.merge(key, 1L, Long::sum);
                        }
                    }
                } catch (Exception ignored) {}
            }

            List<AnalysisResultDTO.HeatmapItem> heatmap = demandCount.entrySet().stream()
                    .map(e -> {
                        AnalysisResultDTO.HeatmapItem item = new AnalysisResultDTO.HeatmapItem();
                        item.setLabel(e.getKey());
                        item.setCount(e.getValue());
                        item.setPercentage(Math.round((double) e.getValue() / validAnswers.size() * 1000) / 10.0);
                        return item;
                    })
                    .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                    .collect(Collectors.toList());
            result.setDemandHeatmap(heatmap);

            // 决策建议
            result.setDecisionSuggestions(generateDecisions(heatmap));
        }

        // 按年龄段分析
        SurveyQuestion ageQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("年龄段"))
                .findFirst().orElse(null);
        if (ageQuestion != null && demandQuestion != null) {
            Map<String, List<SurveyAnswer>> ageGroups = new HashMap<>();
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object ageVal = ans.get(ageQuestion.getId());
                    String group = ageVal != null ? ageVal.toString() : "未知";
                    ageGroups.computeIfAbsent(group, k -> new ArrayList<>()).add(a);
                } catch (Exception ignored) {}
            }

            List<AnalysisResultDTO.DemandByAge> byAge = new ArrayList<>();
            for (Map.Entry<String, List<SurveyAnswer>> entry : ageGroups.entrySet()) {
                AnalysisResultDTO.DemandByAge da = new AnalysisResultDTO.DemandByAge();
                da.setAgeGroup(entry.getKey());
                da.setCount(entry.getValue().size());
                da.setDemands(calcDemandForAnswers(entry.getValue(), demandQuestion));
                byAge.add(da);
            }
            result.setDemandByAge(byAge);
        }

        // 按小区分析
        if (demandQuestion != null) {
            Map<String, List<SurveyAnswer>> byCommunity = new HashMap<>();
            for (SurveyAnswer a : validAnswers) {
                if (a.getCommunity() != null) {
                    byCommunity.computeIfAbsent(a.getCommunity(), k -> new ArrayList<>()).add(a);
                }
            }
            List<AnalysisResultDTO.DemandByCommunity> byComm = new ArrayList<>();
            for (Map.Entry<String, List<SurveyAnswer>> entry : byCommunity.entrySet()) {
                AnalysisResultDTO.DemandByCommunity dc = new AnalysisResultDTO.DemandByCommunity();
                dc.setCommunity(entry.getKey());
                dc.setCount(entry.getValue().size());
                dc.setDemands(calcDemandForAnswers(entry.getValue(), demandQuestion));
                byComm.add(dc);
            }
            result.setDemandByCommunity(byComm);
        }

        return result;
    }

    private List<AnalysisResultDTO.HeatmapItem> calcDemandForAnswers(List<SurveyAnswer> answers, SurveyQuestion demandQuestion) {
        Map<String, Long> demandCount = new HashMap<>();
        for (SurveyAnswer a : answers) {
            try {
                Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                        new TypeReference<Map<Long, Object>>() {});
                Object val = ans.get(demandQuestion.getId());
                if (val instanceof List) {
                    for (Object v : (List) val) {
                        demandCount.merge(v.toString(), 1L, Long::sum);
                    }
                }
            } catch (Exception ignored) {}
        }

        long total = answers.size();
        return demandCount.entrySet().stream()
                .map(e -> {
                    AnalysisResultDTO.HeatmapItem item = new AnalysisResultDTO.HeatmapItem();
                    item.setLabel(e.getKey());
                    item.setCount(e.getValue());
                    item.setPercentage(Math.round((double) e.getValue() / total * 1000) / 10.0);
                    return item;
                })
                .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                .collect(Collectors.toList());
    }

    private List<AnalysisResultDTO.DecisionItem> generateDecisions(List<AnalysisResultDTO.HeatmapItem> heatmap) {
        List<AnalysisResultDTO.DecisionItem> decisions = new ArrayList<>();
        if (heatmap == null || heatmap.isEmpty()) return decisions;

        for (AnalysisResultDTO.HeatmapItem item : heatmap) {
            AnalysisResultDTO.DecisionItem d = new AnalysisResultDTO.DecisionItem();
            d.setServiceName(item.getLabel());
            d.setPercentage(item.getPercentage());

            if (item.getPercentage() >= 70) {
                d.setPriority("P0 必须");
                d.setSuggestion("建议优先投入资源，这是最受关注的养老服务需求");
                d.setBudgetEstimate("15-50万（视规模而定）");
            } else if (item.getPercentage() >= 40) {
                d.setPriority("P1 重要");
                d.setSuggestion("建议在P0项目后立即跟进");
                d.setBudgetEstimate("5-15万");
            } else {
                d.setPriority("P2 可选");
                d.setSuggestion("可作为后续扩展服务，根据实际反馈逐步投入");
                d.setBudgetEstimate("2-5万");
            }

            decisions.add(d);
        }

        return decisions;
    }
}
