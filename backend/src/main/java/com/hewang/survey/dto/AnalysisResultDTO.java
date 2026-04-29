package com.hewang.survey.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 分析结果DTO
 */
@Data
public class AnalysisResultDTO {
    private BasicStats basicStats;
    private List<HeatmapItem> demandHeatmap;
    private List<DemandByAge> demandByAge;
    private List<DemandByCommunity> demandByCommunity;
    private List<DecisionItem> decisionSuggestions;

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
    public static class DemandByCommunity {
        private String community;
        private long count;
        private List<HeatmapItem> demands;
    }

    @Data
    public static class DecisionItem {
        private String serviceName;
        private String priority; // P0必须, P1重要, P2可选
        private String suggestion;
        private String budgetEstimate;
        private double percentage;
    }
}
