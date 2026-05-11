package com.hewang.survey.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 分析结果DTO - 增强版
 */
@Data
public class AnalysisResultDTO {
    private BasicStats basicStats;
    private List<HeatmapItem> demandHeatmap;
    private List<DemandByAge> demandByAge;
    private List<DemandByGenderItem> genderAnalysis;             // 性别交叉分析
    private List<DemandByLivingStatusItem> livingStatusAnalysis; // 居住状态交叉分析
    private List<DemandByCommunity> demandByCommunity;
    private List<DecisionItem> decisionSuggestions;
    private List<RawRecord> rawRecords;
    private BudgetBreakdown budgetBreakdown;
    private List<BudgetRangeItem> budgetDistribution;            // 预算分布
    private List<PriceSensitivityItem> priceSensitivity;         // 价格敏感度分析
    private SafetyAnalysis safetyAnalysis;                       // 安全隐患统计
    private List<HeatmapItem> painPointRanking;                  // 痛点排行
    private String conclusion;                                   // 结论摘要

    @Data
    public static class BasicStats {
        private long totalResponses;
        private long validResponses;
        private int communityCount;
        private double completionRate;
    }

    @Data
    public static class HeatmapItem {
        private String label;
        private long count;
        private double percentage;
    }

    @Data
    public static class DemandByAge {
        private String ageGroup;
        private long count;
        private List<HeatmapItem> demands;
    }

    @Data
    public static class DemandByGenderItem {
        private String gender;
        private long count;
        private List<HeatmapItem> demands;
    }

    @Data
    public static class DemandByLivingStatusItem {
        private String status;
        private long count;
        private List<HeatmapItem> demands;
    }

    @Data
    public static class DemandByCommunity {
        private String community;
        private long count;
        private List<HeatmapItem> demands;
    }

    @Data
    public static class DecisionItem {
        private String serviceName;
        private String priority;
        private String suggestion;
        private String budgetEstimate;
        private double percentage;
        private String reasoning;
        private String monthlyBudget;
        private String staffRequired;
        private String facilityRequired;
    }

    @Data
    public static class RawRecord {
        private String id;
        private Map<String, Object> answers;
        private String community;
        private String submitTime;
        private Map<String, String> extraInfo;
    }

    @Data
    public static class BudgetBreakdown {
        private BudgetSummary total;
        private List<BudgetItem> items;
        private Map<String, Object> reasoning;
    }

    @Data
    public static class BudgetSummary {
        private String estimateRange;
        private long minEstimate;
        private long maxEstimate;
        private String note;
    }

    @Data
    public static class BudgetItem {
        private String category;
        private String costRange;
        private String breakdown;
        private int weight;
        private String note;
    }

    @Data
    public static class BudgetRangeItem {
        private String range;
        private long count;
        private double percentage;
    }

    @Data
    public static class PriceSensitivityItem {
        private String serviceName;
        private List<PriceOptionItem> distribution;
    }

    @Data
    public static class PriceOptionItem {
        private String option;
        private long count;
        private double percentage;
    }

    @Data
    public static class SafetyAnalysis {
        private SafetyStat hasDanger;
        private SafetyStat noDanger;
    }

    @Data
    public static class SafetyStat {
        private long count;
        private double percentage;
    }
}
