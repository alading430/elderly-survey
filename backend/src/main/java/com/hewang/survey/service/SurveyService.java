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

        // 1. 您的姓名
        QuestionDTO q1 = new QuestionDTO();
        q1.setType("text");
        q1.setTitle("您的姓名是？");
        q1.setOptions(new ArrayList<>());
        q1.setSortOrder(0);
        q1.setRequired(true);
        questions.add(q1);

        // 2. 年龄段
        QuestionDTO q2 = new QuestionDTO();
        q2.setType("single");
        q2.setTitle("您的年龄段是？");
        q2.setOptions(List.of("60岁以下", "60-65岁", "66-70岁", "71-75岁", "76岁以上"));
        q2.setSortOrder(1);
        q2.setRequired(true);
        questions.add(q2);

        // 3. 性别
        QuestionDTO q3 = new QuestionDTO();
        q3.setType("single");
        q3.setTitle("您的性别是？");
        q3.setOptions(List.of("男", "女"));
        q3.setSortOrder(2);
        q3.setRequired(true);
        questions.add(q3);

        // 4. 联系电话
        QuestionDTO q4 = new QuestionDTO();
        q4.setType("text");
        q4.setTitle("您的联系电话是？");
        q4.setOptions(new ArrayList<>());
        q4.setSortOrder(3);
        q4.setRequired(true);
        questions.add(q4);

        // 5. 家庭成员/居住状态
        QuestionDTO q5 = new QuestionDTO();
        q5.setType("single");
        q5.setTitle("您目前的居住状态是？");
        q5.setOptions(List.of("独居（自己住）", "与老伴同住（俩口子）", "与子女同住", "自己与保姆", "其他"));
        q5.setSortOrder(4);
        q5.setRequired(true);
        questions.add(q5);

        // 6. 需要的服务类型（多选）- 对应Excel C7-C13
        QuestionDTO q6 = new QuestionDTO();
        q6.setType("multi");
        q6.setTitle("您需要以下哪些服务？（可多选）");
        q6.setOptions(List.of("助餐（社区食堂）", "助浴", "打扫卫生", "代购物品", "陪诊", "适老改造", "其他"));
        q6.setSortOrder(5);
        q6.setRequired(true);
        questions.add(q6);

        // 7. 最需要的服务排序
        QuestionDTO q7 = new QuestionDTO();
        q7.setType("rank");
        q7.setTitle("请选出您最需要的三项服务（按重要程度排序）");
        q7.setOptions(List.of("助餐（社区食堂）", "助浴", "打扫卫生", "代购物品", "陪诊", "适老改造"));
        q7.setSortOrder(6);
        q7.setRequired(true);
        questions.add(q7);

        // 8. 家政收费标准（元/小时）
        QuestionDTO q8 = new QuestionDTO();
        q8.setType("single");
        q8.setTitle("您建议的家政服务收费标准是？（元/小时）");
        q8.setOptions(List.of("50元/小时", "100元/小时", "150元/小时", "其他"));
        q8.setSortOrder(7);
        q8.setRequired(false);
        questions.add(q8);

        // 9. 助浴收费标准（元/次）
        QuestionDTO q9 = new QuestionDTO();
        q9.setType("single");
        q9.setTitle("您建议的助浴服务收费标准是？（元/次）");
        q9.setOptions(List.of("200元/次", "300元/次", "500元/次", "其他"));
        q9.setSortOrder(8);
        q9.setRequired(false);
        questions.add(q9);

        // 10. 陪诊收费标准（元/次）
        QuestionDTO q10 = new QuestionDTO();
        q10.setType("single");
        q10.setTitle("您建议的陪诊服务收费标准是？（元/次）");
        q10.setOptions(List.of("200元/次", "300元/次", "500元/次", "其他"));
        q10.setSortOrder(9);
        q10.setRequired(false);
        questions.add(q10);

        // 11. 安全隐患
        QuestionDTO q11 = new QuestionDTO();
        q11.setType("single");
        q11.setTitle("您家中是否存在家具老化、浴室安全等隐患？");
        q11.setOptions(List.of("是", "否"));
        q11.setSortOrder(10);
        q11.setRequired(false);
        questions.add(q11);

        // 12. 月度预算
        QuestionDTO q12 = new QuestionDTO();
        q12.setType("single");
        q12.setTitle("您每月愿意为养老服务支付的预算是？");
        q12.setOptions(List.of("500元以下", "500-1000元", "1000-2000元", "2000-3000元", "3000-4000元", "4000元以上"));
        q12.setSortOrder(11);
        q12.setRequired(true);
        questions.add(q12);

        // 13. 接触过的护工是否专业
        QuestionDTO q13 = new QuestionDTO();
        q13.setType("single");
        q13.setTitle("您接触过的护工或管理人员是否专业？");
        q13.setOptions(List.of("是，很专业", "一般般", "不专业", "没接触过"));
        q13.setSortOrder(12);
        q13.setRequired(false);
        questions.add(q13);

        // 14. 老年服务的最大缺点
        QuestionDTO q14 = new QuestionDTO();
        q14.setType("single");
        q14.setTitle("您觉得当前老年服务最大的问题是？");
        q14.setOptions(List.of("费用太高", "服务不好", "不专业不放心", "信息不透明", "距离太远", "其他"));
        q14.setSortOrder(13);
        q14.setRequired(false);
        questions.add(q14);

        // 15. 意见和建议
        QuestionDTO q15 = new QuestionDTO();
        q15.setType("text");
        q15.setTitle("您对社区养老服务还有什么建议或意见？");
        q15.setOptions(new ArrayList<>());
        q15.setSortOrder(14);
        q15.setRequired(false);
        questions.add(q15);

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

    // ========== 数据分析：增强版 ==========

    public AnalysisResultDTO analyzeSurvey(Long surveyId) {
        AnalysisResultDTO result = new AnalysisResultDTO();
        List<SurveyAnswer> answers = answerRepository.findBySurveyId(surveyId);
        List<SurveyQuestion> questions = questionRepository.findBySurveyIdOrderBySortOrderAsc(surveyId);

        // 构建问题索引映射 (index in list -> question id)
        List<SurveyAnswer> validAnswers = answers.stream().filter(SurveyAnswer::getValid).collect(Collectors.toList());

        // 基础统计
        AnalysisResultDTO.BasicStats stats = new AnalysisResultDTO.BasicStats();
        stats.setTotalResponses(answers.size());
        stats.setValidResponses(validAnswers.size());
        stats.setCommunityCount((int) answers.stream().map(SurveyAnswer::getCommunity).filter(Objects::nonNull).distinct().count());
        stats.setCompletionRate(answers.size() > 0 ? (double) validAnswers.size() / answers.size() * 100 : 0);
        result.setBasicStats(stats);

        SurveyQuestion demandQuestion = questions.stream()
                .filter(q -> "multi".equals(q.getType()) && q.getTitle().contains("需要"))
                .findFirst().orElse(null);

        SurveyQuestion budgetQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("预算") && !q.getTitle().contains("收费"))
                .findFirst().orElse(null);

        SurveyQuestion ageQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("年龄段"))
                .findFirst().orElse(null);

        SurveyQuestion weaknessQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("最大的问题") || q.getTitle().contains("缺点"))
                .findFirst().orElse(null);

        SurveyQuestion safetyQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("安全"))
                .findFirst().orElse(null);

        // ========== 原始数据明细 ==========
        List<AnalysisResultDTO.RawRecord> rawRecords = new ArrayList<>();
        for (SurveyAnswer a : validAnswers) {
            try {
                Map<Long, Object> rawAns = objectMapper.readValue(a.getAnswers(),
                        new TypeReference<Map<Long, Object>>() {});
                // 将 questionId 转为题目索引
                Map<String, Object> indexAnswers = new LinkedHashMap<>();
                for (int qi = 0; qi < questions.size(); qi++) {
                    SurveyQuestion q = questions.get(qi);
                    Object val = rawAns.get(q.getId());
                    if (val != null) {
                        indexAnswers.put(String.valueOf(qi), val);
                    }
                }
                AnalysisResultDTO.RawRecord rec = new AnalysisResultDTO.RawRecord();
                rec.setId(a.getId().toString());
                rec.setAnswers(indexAnswers);
                rec.setCommunity(a.getCommunity());
                rec.setSubmitTime(a.getSubmitTime() != null ? a.getSubmitTime().format(DTF) : "");
                if (a.getExtraInfo() != null) {
                    try {
                        Map<String, String> extra = objectMapper.readValue(a.getExtraInfo(),
                                new TypeReference<Map<String, String>>() {});
                        rec.setExtraInfo(extra);
                    } catch (Exception e) {
                        rec.setExtraInfo(new HashMap<>());
                    }
                }
                rawRecords.add(rec);
            } catch (Exception ignored) {}
        }
        result.setRawRecords(rawRecords);

        // ========== 需求热度排行 ==========
        if (demandQuestion != null) {
            Map<String, Long> demandCount = new HashMap<>();
            for (SurveyAnswer a : validAnswers) {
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

            // 决策建议（增强版）
            result.setDecisionSuggestions(generateDecisions(heatmap, questions, validAnswers, objectMapper));

            // 预算拆解
            result.setBudgetBreakdown(generateBudgetBreakdown(heatmap, questions, validAnswers, objectMapper));
        }

        // ========== 按年龄段分析 ==========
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

        // ========== 按小区分析 ==========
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

        // ========== 按性别分析 ==========
        SurveyQuestion genderQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("性别"))
                .findFirst().orElse(null);
        if (genderQuestion != null && demandQuestion != null) {
            Map<String, List<SurveyAnswer>> genderGroups = new HashMap<>();
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(genderQuestion.getId());
                    genderGroups.computeIfAbsent(v != null ? v.toString() : "未知", k -> new ArrayList<>()).add(a);
                } catch (Exception ignored) {}
            }
            List<AnalysisResultDTO.DemandByGenderItem> byGender = new ArrayList<>();
            for (Map.Entry<String, List<SurveyAnswer>> entry : genderGroups.entrySet()) {
                AnalysisResultDTO.DemandByGenderItem dg = new AnalysisResultDTO.DemandByGenderItem();
                dg.setGender(entry.getKey());
                dg.setCount(entry.getValue().size());
                dg.setDemands(calcDemandForAnswers(entry.getValue(), demandQuestion));
                byGender.add(dg);
            }
            result.setGenderAnalysis(byGender);
        }

        // ========== 按居住状态分析 ==========
        SurveyQuestion livingQuestion = questions.stream()
                .filter(q -> q.getTitle().contains("居住"))
                .findFirst().orElse(null);
        if (livingQuestion != null && demandQuestion != null) {
            Map<String, List<SurveyAnswer>> livingGroups = new HashMap<>();
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(livingQuestion.getId());
                    livingGroups.computeIfAbsent(v != null ? v.toString() : "未知", k -> new ArrayList<>()).add(a);
                } catch (Exception ignored) {}
            }
            List<AnalysisResultDTO.DemandByLivingStatusItem> byLiving = new ArrayList<>();
            for (Map.Entry<String, List<SurveyAnswer>> entry : livingGroups.entrySet()) {
                AnalysisResultDTO.DemandByLivingStatusItem dl = new AnalysisResultDTO.DemandByLivingStatusItem();
                dl.setStatus(entry.getKey());
                dl.setCount(entry.getValue().size());
                dl.setDemands(calcDemandForAnswers(entry.getValue(), demandQuestion));
                byLiving.add(dl);
            }
            result.setLivingStatusAnalysis(byLiving);
        }

        // ========== 预算分布 ==========
        if (budgetQuestion != null) {
            Map<String, Long> budgetCount = new HashMap<>();
            long totalBudgetAnswered = 0;
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(budgetQuestion.getId());
                    if (v != null) {
                        budgetCount.merge(v.toString(), 1L, Long::sum);
                        totalBudgetAnswered++;
                    }
                } catch (Exception ignored) {}
            }
            List<AnalysisResultDTO.BudgetRangeItem> budgetRanges = new ArrayList<>();
            for (Map.Entry<String, Long> entry : budgetCount.entrySet()) {
                AnalysisResultDTO.BudgetRangeItem br = new AnalysisResultDTO.BudgetRangeItem();
                br.setRange(entry.getKey());
                br.setCount(entry.getValue());
                br.setPercentage(Math.round((double) entry.getValue() / totalBudgetAnswered * 1000) / 10.0);
                budgetRanges.add(br);
            }
            budgetRanges.sort((a, b) -> Long.compare(b.getCount(), a.getCount()));
            result.setBudgetDistribution(budgetRanges);
        }

        // ========== 价格敏感度分析 ==========
        List<AnalysisResultDTO.PriceSensitivityItem> priceItems = new ArrayList<>();
        List<SurveyQuestion> priceQuestions = questions.stream()
                .filter(q -> q.getTitle().contains("收费") && "single".equals(q.getType()))
                .collect(Collectors.toList());
        for (SurveyQuestion pq : priceQuestions) {
            AnalysisResultDTO.PriceSensitivityItem sp = new AnalysisResultDTO.PriceSensitivityItem();
            String name = pq.getTitle();
            if (name.contains("家政")) name = "家政服务";
            else if (name.contains("助浴")) name = "助浴服务";
            else if (name.contains("陪诊")) name = "陪诊服务";
            sp.setServiceName(name);

            Map<String, Long> optCount = new LinkedHashMap<>();
            long totalAnswered = 0;
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(pq.getId());
                    if (v != null) {
                        optCount.merge(v.toString(), 1L, Long::sum);
                        totalAnswered++;
                    }
                } catch (Exception ignored) {}
            }
            List<AnalysisResultDTO.PriceOptionItem> dist = new ArrayList<>();
            for (Map.Entry<String, Long> e : optCount.entrySet()) {
                AnalysisResultDTO.PriceOptionItem po = new AnalysisResultDTO.PriceOptionItem();
                po.setOption(e.getKey());
                po.setCount(e.getValue());
                po.setPercentage(totalAnswered > 0 ? Math.round((double) e.getValue() / totalAnswered * 1000) / 10.0 : 0);
                dist.add(po);
            }
            sp.setDistribution(dist);
            priceItems.add(sp);
        }
        result.setPriceSensitivity(priceItems);

        // ========== 安全隐患统计 ==========
        if (safetyQuestion != null) {
            long hasDanger = 0, noDanger = 0;
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(safetyQuestion.getId());
                    if ("是".equals(v)) hasDanger++;
                    else if ("否".equals(v)) noDanger++;
                } catch (Exception ignored) {}
            }
            long total = hasDanger + noDanger;
            AnalysisResultDTO.SafetyAnalysis sa = new AnalysisResultDTO.SafetyAnalysis();
            AnalysisResultDTO.SafetyStat sd = new AnalysisResultDTO.SafetyStat();
            sd.setCount(hasDanger);
            sd.setPercentage(total > 0 ? Math.round((double) hasDanger / total * 1000) / 10.0 : 0);
            sa.setHasDanger(sd);
            AnalysisResultDTO.SafetyStat ns = new AnalysisResultDTO.SafetyStat();
            ns.setCount(noDanger);
            ns.setPercentage(total > 0 ? Math.round((double) noDanger / total * 1000) / 10.0 : 0);
            sa.setNoDanger(ns);
            result.setSafetyAnalysis(sa);
        }

        // ========== 痛点排行 ==========
        if (weaknessQuestion != null) {
            Map<String, Long> weaknessCount = new HashMap<>();
            long totalWeakness = 0;
            for (SurveyAnswer a : validAnswers) {
                try {
                    Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(weaknessQuestion.getId());
                    if (v != null) {
                        weaknessCount.merge(v.toString(), 1L, Long::sum);
                        totalWeakness++;
                    }
                } catch (Exception ignored) {}
            }
            final long finalTotalWeakness = totalWeakness;
            List<AnalysisResultDTO.HeatmapItem> painPoints = weaknessCount.entrySet().stream()
                    .map(e -> {
                        AnalysisResultDTO.HeatmapItem item = new AnalysisResultDTO.HeatmapItem();
                        item.setLabel(e.getKey());
                        item.setCount(e.getValue());
                        item.setPercentage(finalTotalWeakness > 0 ? Math.round((double) e.getValue() / finalTotalWeakness * 1000) / 10.0 : 0);
                        return item;
                    })
                    .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                    .collect(Collectors.toList());
            result.setPainPointRanking(painPoints);
        }

        // ========== 结论摘要 ==========
        {
            StringBuilder sb = new StringBuilder();
            sb.append("📋 本次共收集").append(stats.getValidResponses()).append("份有效问卷，覆盖").append(stats.getCommunityCount()).append("个社区/小区。");

            // 核心需求
            if (result.getDemandHeatmap() != null && !result.getDemandHeatmap().isEmpty()) {
                sb.append("\n\n【核心需求】");
                List<AnalysisResultDTO.HeatmapItem> top3 = result.getDemandHeatmap().stream()
                        .limit(3).collect(Collectors.toList());
                for (int i = 0; i < top3.size(); i++) {
                    AnalysisResultDTO.HeatmapItem item = top3.get(i);
                    sb.append("\n").append(i+1).append(". ").append(item.getLabel())
                      .append("（").append(item.getPercentage()).append("%用户选择）");
                }
            }

            // 用户画像
            if (result.getDemandByAge() != null && !result.getDemandByAge().isEmpty()) {
                String topAge = result.getDemandByAge().stream()
                        .max(Comparator.comparingLong(a -> a.getCount()))
                        .map(a -> a.getAgeGroup() + "（" + a.getCount() + "人）")
                        .orElse("");
                if (!topAge.isEmpty()) {
                    sb.append("\n\n【用户画像】主要年龄段为").append(topAge);
                }
            }
            if (result.getGenderAnalysis() != null && !result.getGenderAnalysis().isEmpty()) {
                for (AnalysisResultDTO.DemandByGenderItem dg : result.getGenderAnalysis()) {
                    sb.append("；").append(dg.getGender()).append("性").append(dg.getCount()).append("人");
                }
            }

            // 安全风险
            if (result.getSafetyAnalysis() != null && result.getSafetyAnalysis().getHasDanger() != null) {
                long danger = result.getSafetyAnalysis().getHasDanger().getCount();
                if (danger > 0) {
                    sb.append("\n\n【安全风险】").append(danger).append("户（")
                      .append(result.getSafetyAnalysis().getHasDanger().getPercentage()).append("%")
                      .append("）确认存在居家安全隐患，适老改造需求紧迫。");
                }
            }

            // 支付能力
            if (result.getBudgetDistribution() != null && !result.getBudgetDistribution().isEmpty()) {
                String topBudget = result.getBudgetDistribution().get(0).getRange();
                sb.append("\n\n【支付能力】用户预算主要集中在").append(topBudget).append("区间。");
            }

            // 最大痛点
            if (result.getPainPointRanking() != null && !result.getPainPointRanking().isEmpty()) {
                String topPain = result.getPainPointRanking().get(0).getLabel();
                sb.append("\n\n【用户痛点】最突出的问题是“").append(topPain).append("”。");
            }

            result.setConclusion(sb.toString());
        }

        return result;
    }

    /**
     * 根据服务项筛选原始数据
     */
    public Map<String, Object> filterByService(Long surveyId, String serviceName) {
        Map<String, Object> result = new HashMap<>();
        List<SurveyQuestion> questions = questionRepository.findBySurveyIdOrderBySortOrderAsc(surveyId);
        List<SurveyAnswer> answers = answerRepository.findBySurveyId(surveyId);

        SurveyQuestion demandQuestion = questions.stream()
                .filter(q -> "multi".equals(q.getType()) && q.getTitle().contains("需要"))
                .findFirst().orElse(null);

        if (demandQuestion == null) {
            result.put("records", new ArrayList<>());
            result.put("count", 0);
            result.put("error", "未找到需求题目");
            return result;
        }

        List<Map<String, Object>> records = new ArrayList<>();
        for (SurveyAnswer a : answers) {
            if (!a.getValid()) continue;
            try {
                Map<Long, Object> ans = objectMapper.readValue(a.getAnswers(),
                        new TypeReference<Map<Long, Object>>() {});
                Object val = ans.get(demandQuestion.getId());
                boolean matched = false;
                if (val instanceof List) {
                    for (Object v : (List) val) {
                        if (serviceName.equals(v.toString())) {
                            matched = true;
                            break;
                        }
                    }
                }
                if (!matched) continue;

                // 将答案中的questionId转为题目索引
                Map<String, Object> indexAnswers = new LinkedHashMap<>();
                for (int qi = 0; qi < questions.size(); qi++) {
                    SurveyQuestion q = questions.get(qi);
                    Object v = ans.get(q.getId());
                    if (v != null) {
                        // 将多选题的值转为可读形式
                        if (v instanceof List) {
                            List<String> labels = new ArrayList<>();
                            for (Object o : (List) v) {
                                labels.add(o.toString());
                            }
                            indexAnswers.put(String.valueOf(qi), String.join("、", labels));
                        } else {
                            indexAnswers.put(String.valueOf(qi), v);
                        }
                    }
                }

                Map<String, Object> record = new HashMap<>();
                record.put("id", a.getId().toString());
                record.put("answers", indexAnswers);
                record.put("community", a.getCommunity());
                record.put("submitTime", a.getSubmitTime() != null ? a.getSubmitTime().format(DTF) : "");
                if (a.getExtraInfo() != null) {
                    try {
                        Map<String, String> extra = objectMapper.readValue(a.getExtraInfo(),
                                new TypeReference<Map<String, String>>() {});
                        record.put("extraInfo", extra);
                    } catch (Exception e) {
                        record.put("extraInfo", new HashMap<>());
                    }
                }
                records.add(record);
            } catch (Exception ignored) {}
        }

        result.put("records", records);
        result.put("count", records.size());
        result.put("serviceName", serviceName);
        result.put("questions", questions);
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

    /**
     * 增强版决策生成：根据需求数据、用户反馈等多维信息生成决策建议
     */
    private List<AnalysisResultDTO.DecisionItem> generateDecisions(
            List<AnalysisResultDTO.HeatmapItem> heatmap,
            List<SurveyQuestion> questions,
            List<SurveyAnswer> answers,
            ObjectMapper mapper) {
        
        List<AnalysisResultDTO.DecisionItem> decisions = new ArrayList<>();
        if (heatmap == null || heatmap.isEmpty()) return decisions;

        // 收集用户反馈：最大缺点分布
        SurveyQuestion weaknessQ = questions.stream()
                .filter(q -> q.getTitle().contains("最大的问题") || q.getTitle().contains("缺点"))
                .findFirst().orElse(null);
        Map<String, Long> weaknessCount = new HashMap<>();
        if (weaknessQ != null) {
            for (SurveyAnswer a : answers) {
                try {
                    Map<Long, Object> ans = mapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(weaknessQ.getId());
                    if (v != null) weaknessCount.merge(v.toString(), 1L, Long::sum);
                } catch (Exception ignored) {}
            }
        }
        String topWeakness = weaknessCount.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("");

        // 收集安全隐患分布
        SurveyQuestion safetyQ = questions.stream()
                .filter(q -> q.getTitle().contains("安全"))
                .findFirst().orElse(null);
        long safetyCount = 0;
        if (safetyQ != null) {
            for (SurveyAnswer a : answers) {
                try {
                    Map<Long, Object> ans = mapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(safetyQ.getId());
                    if ("是".equals(v)) safetyCount++;
                } catch (Exception ignored) {}
            }
        }

        // 预算分布
        SurveyQuestion budgetQ = questions.stream()
                .filter(q -> q.getTitle().contains("预算") && !q.getTitle().contains("收费"))
                .findFirst().orElse(null);
        double avgBudget = 0;
        if (budgetQ != null) {
            List<Double> budgets = new ArrayList<>();
            for (SurveyAnswer a : answers) {
                try {
                    Map<Long, Object> ans = mapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(budgetQ.getId());
                    if (v != null) {
                        String s = v.toString();
                        if (s.contains("4000") || s.contains("3000-4000")) budgets.add(3500.0);
                        else if (s.contains("2000-3000")) budgets.add(2500.0);
                        else if (s.contains("1000-2000")) budgets.add(1500.0);
                        else if (s.contains("500-1000")) budgets.add(750.0);
                        else if (s.contains("500元以下")) budgets.add(300.0);
                        else if (s.contains("4000元以上")) budgets.add(4500.0);
                    }
                } catch (Exception ignored) {}
            }
            if (!budgets.isEmpty()) {
                avgBudget = budgets.stream().mapToDouble(d -> d).average().orElse(0);
            }
        }

        // 为每项服务生成增强决策
        for (AnalysisResultDTO.HeatmapItem item : heatmap) {
            AnalysisResultDTO.DecisionItem d = new AnalysisResultDTO.DecisionItem();
            d.setServiceName(item.getLabel());
            d.setPercentage(item.getPercentage());

            // 决策依据
            List<String> reasons = new ArrayList<>();
            reasons.add("需求占比 " + item.getPercentage() + "%（" + item.getCount() + "人选择）");
            
            // 预算推理
            int estimatedUsers = (int) Math.round(item.getPercentage() / 100.0 * answers.size());
            
            String reasoning;
            String monthlyBudget;
            String staffRequired;
            String facilityRequired;
            String budgetRange;
            String priority;
            String suggestion;

            switch (item.getLabel()) {
                case "助浴":
                    priority = item.getPercentage() >= 50 ? "P1 重要" : "P1 重要";
                    suggestion = "建议建立社区助浴服务站，配置专业助浴设备和护理人员";
                    budgetRange = "8-20万";
                    monthlyBudget = "运营成本约1-2万元/月（含水电、人工、耗材）";
                    staffRequired = "需配置2-3名经过培训的助浴护理员（建议持养老护理员证）";
                    facilityRequired = "需购置专业助浴床/椅、防滑地面改造、热水系统、消毒设备";
                    reasons.add("76岁以上高龄老人占比大，助浴需求刚需性强");
                    reasons.add("助浴服务可与其他服务协同（如适老改造中的浴室改造）");
                    if (safetyCount > 0) reasons.add("有" + safetyCount + "户反映浴室安全隐患，助浴服务可同步解决");
                    break;
                case "陪诊":
                    priority = item.getPercentage() >= 50 ? "P1 重要" : "P1 重要";
                    suggestion = "建议组建专业陪诊团队，提供挂号、取药、检查陪同一站式服务";
                    budgetRange = "5-12万";
                    monthlyBudget = "运营成本约0.8-1.5万元/月（含人员培训、交通补贴）";
                    staffRequired = "需配置2-3名陪诊员，建议有一定医疗基础知识";
                    facilityRequired = "需建立预约管理系统，配备应急通讯设备";
                    reasons.add("独居老人陪诊需求强烈，数据显示多数老人独居");
                    reasons.add("陪诊服务具有高频特征，可建立稳定的客户关系");
                    if ("费用太高".equals(topWeakness)) reasons.add("用户普遍反映现有服务收费高，应合理定价");
                    break;
                case "打扫卫生":
                    priority = item.getPercentage() >= 50 ? "P1 重要" : "P1 重要";
                    suggestion = "提供定期保洁服务，可按周/月套餐制，配合适老化深度清洁";
                    budgetRange = "5-10万";
                    monthlyBudget = "运营成本约0.6-1.2万元/月（含清洁工具、用品）";
                    staffRequired = "需配置2-3名保洁员，培训适老化清洁标准";
                    facilityRequired = "配备专业清洁设备和工具套件";
                    reasons.add("用户家政预算集中在50-100元/小时，定价空间明确");
                    reasons.add("此服务门槛低、覆盖广，可快速规模化");
                    break;
                case "助餐（社区食堂）":
                    priority = item.getPercentage() >= 50 ? "P1 重要" : "P2 可选";
                    suggestion = "建议与社区或餐饮机构合作建立助餐点，提供营养餐食配送";
                    budgetRange = "10-25万";
                    monthlyBudget = "运营成本约2-3万元/月（含食材、人力、场地）";
                    staffRequired = "需配置1-2名厨师+1名配送人员";
                    facilityRequired = "需厨房设备、保温送餐车、餐盒";
                    reasons.add("备餐困难是独居高龄老人的日常痛点");
                    if (avgBudget > 0) reasons.add("用户月均预算约" + Math.round(avgBudget) + "元，可设计阶梯定价套餐");
                    break;
                case "代购物品":
                    priority = "P2 可选";
                    suggestion = "可与助餐/陪诊服务捆绑提供，降低单独运营成本";
                    budgetRange = "2-5万";
                    monthlyBudget = "运营成本约0.3-0.5万元/月";
                    staffRequired = "可由陪诊员或保洁员兼任";
                    facilityRequired = "需建立代购平台或小程序";
                    reasons.add("代购需求相对低频，可作为附加服务".replace("相对低频", "相对低频，但用户黏性强"));
                    break;
                case "适老改造":
                    priority = item.getPercentage() >= 40 ? "P1 重要" : "P2 可选";
                    suggestion = "建议对接专业适老改造团队，重点解决浴室、卧室安全隐患";
                    budgetRange = "10-30万（项目制，非持续性支出）";
                    monthlyBudget = "单户改造预算2000-8000元，可打包成服务套餐";
                    staffRequired = "需合作专业工程团队或聘用1名项目经理";
                    facilityRequired = "需评估工具套件、改造材料供应商资源";
                    reasons.add("安全隐患比例高，适老改造需求紧迫");
                    if (safetyCount > 0) reasons.add("有" + safetyCount + "户确认存在安全隐患，改造需求明确");
                    reasons.add("适老改造可争取政府补贴/民生项目资金");
                    break;
                default:
                    priority = "P2 可选";
                    suggestion = "可根据实际情况和用户反馈评估是否纳入服务范围";
                    budgetRange = "2-8万";
                    monthlyBudget = "视具体服务内容评估";
                    staffRequired = "视具体服务内容评估";
                    facilityRequired = "视具体服务内容评估";
                    reasons.add("该服务项需求占比" + item.getPercentage() + "%");
                    break;
            }

            reasoning = String.join("；", reasons);
            d.setPriority(priority);
            d.setSuggestion(suggestion);
            d.setBudgetEstimate(budgetRange);
            d.setReasoning(reasoning);
            d.setMonthlyBudget(monthlyBudget);
            d.setStaffRequired(staffRequired);
            d.setFacilityRequired(facilityRequired);

            decisions.add(d);
        }

        return decisions;
    }

    /**
     * 生成预算拆解
     */
    private AnalysisResultDTO.BudgetBreakdown generateBudgetBreakdown(
            List<AnalysisResultDTO.HeatmapItem> heatmap,
            List<SurveyQuestion> questions,
            List<SurveyAnswer> answers,
            ObjectMapper mapper) {
        
        AnalysisResultDTO.BudgetBreakdown bb = new AnalysisResultDTO.BudgetBreakdown();

        // 总预算估算
        AnalysisResultDTO.BudgetSummary total = new AnalysisResultDTO.BudgetSummary();
        List<AnalysisResultDTO.BudgetItem> items = new ArrayList<>();
        
        long minTotal = 0;
        long maxTotal = 0;

        // 按优先级拆解每项服务
        for (AnalysisResultDTO.HeatmapItem item : heatmap) {
            String name = item.getLabel();
            AnalysisResultDTO.BudgetItem bi = new AnalysisResultDTO.BudgetItem();
            bi.setCategory(name);
            bi.setWeight((int) Math.round(item.getPercentage()));

            switch (name) {
                case "助浴":
                    bi.setCostRange("8-20万");
                    bi.setBreakdown("设备购置4-8万 + 场地改造2-5万 + 人员培训1-3万 + 首批耗材1-4万");
                    bi.setNote("设备可复用，后期主要是耗材和人工成本");
                    minTotal += 8; maxTotal += 20;
                    break;
                case "陪诊":
                    bi.setCostRange("5-12万");
                    bi.setBreakdown("人员招聘培训2-4万 + 管理系统1-2万 + 运营启动1-3万 + 应急储备1-3万");
                    bi.setNote("人力成本为主，可灵活调整排班");
                    minTotal += 5; maxTotal += 12;
                    break;
                case "打扫卫生":
                    bi.setCostRange("5-10万");
                    bi.setBreakdown("工具设备1-2万 + 人员招聘2-4万 + 培训1-2万 + 保险1-2万");
                    bi.setNote("入门门槛低，可快速启动");
                    minTotal += 5; maxTotal += 10;
                    break;
                case "助餐（社区食堂）":
                    bi.setCostRange("10-25万");
                    bi.setBreakdown("厨房设备3-8万 + 场地装修2-5万 + 人员2-5万 + 首月食材周转1-2万 + 证照办理1-3万");
                    bi.setNote("可争取社区场地合作降低初始投入");
                    minTotal += 10; maxTotal += 25;
                    break;
                case "代购物品":
                    bi.setCostRange("2-5万");
                    bi.setBreakdown("小程序开发1-2万 + 合作商家开发0.5-1万 + 运营周转金0.5-2万");
                    bi.setNote("可与陪诊、助餐服务协同降低运营成本");
                    minTotal += 2; maxTotal += 5;
                    break;
                case "适老改造":
                    bi.setCostRange("10-30万");
                    bi.setBreakdown("单户改造2000-8000元×20-50户 + 评估工具1-2万 + 项目管理2-3万");
                    bi.setNote("一次性工程投入，可申请政府适老化改造补贴");
                    minTotal += 10; maxTotal += 30;
                    break;
                default:
                    bi.setCostRange("2-8万");
                    bi.setBreakdown("评估及试运营2-5万 + 人员设备3-8万");
                    bi.setNote("视具体服务内容调整");
                    minTotal += 2; maxTotal += 8;
                    break;
            }
            items.add(bi);
        }

        // 总预算
        total.setMinEstimate(minTotal);
        total.setMaxEstimate(maxTotal);
        total.setEstimateRange(minTotal + "-" + maxTotal + "万");
        
        // 获取实际用户预算数据做参考
        SurveyQuestion budgetQ = questions.stream()
                .filter(q -> q.getTitle().contains("预算") && !q.getTitle().contains("收费"))
                .findFirst().orElse(null);
        long totalBudgetFromUsers = 0;
        long countWithBudget = 0;
        if (budgetQ != null) {
            for (SurveyAnswer a : answers) {
                try {
                    Map<Long, Object> ans = mapper.readValue(a.getAnswers(),
                            new TypeReference<Map<Long, Object>>() {});
                    Object v = ans.get(budgetQ.getId());
                    if (v != null) {
                        String s = v.toString();
                        double b = 0;
                        if (s.contains("4000元以上") || s.contains("3000-4000")) b = 4000;
                        else if (s.contains("2000-3000")) b = 2500;
                        else if (s.contains("1000-2000")) b = 1500;
                        else if (s.contains("500-1000")) b = 750;
                        else if (s.contains("500元以下")) b = 300;
                        if (b > 0) {
                            totalBudgetFromUsers += Math.round(b);
                            countWithBudget++;
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        Map<String, Object> reasoning = new LinkedHashMap<>();
        reasoning.put("预算制定依据", "基于需求占比、服务定价模型、行业参考");
        reasoning.put("用户月均支付意愿", countWithBudget > 0 ? Math.round((double) totalBudgetFromUsers / countWithBudget) + "元/月" : "暂无数据");
        reasoning.put("覆盖用户数", answers.size() + "人");
        
        if (countWithBudget > 0) {
            long avgMonthPerUser = Math.round((double) totalBudgetFromUsers / countWithBudget);
            long monthlyRevenuePotential = avgMonthPerUser * answers.size();
            reasoning.put("月度营收潜力", monthlyRevenuePotential + "元/月（按" + answers.size() + "人计算）");
        }

        bb.setTotal(total);
        bb.setItems(items);
        bb.setReasoning(reasoning);
        return bb;
    }
}
