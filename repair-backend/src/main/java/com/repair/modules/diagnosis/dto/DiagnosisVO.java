package com.repair.modules.diagnosis.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class DiagnosisVO {
    private Long id;
    private String deviceModel;
    private List<String> imageUrls;
    private String faultType;
    private BigDecimal confidence;
    /** AI诊断详细结果 */
    private DiagnosisResultDetail diagnosisResult;
    /** 检修建议列表 */
    private List<RepairSuggestion> repairSuggestions;
    private Integer status;
    private String statusName;
    private String createTime;

    @Data
    public static class DiagnosisResultDetail {
        private String faultDescription;
        private List<String> possibleCauses;
        private String faultLocation;
    }

    @Data
    public static class RepairSuggestion {
        private String step;
        private List<String> tools;
        private List<String> spareParts;
    }
}
