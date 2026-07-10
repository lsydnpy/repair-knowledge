package com.repair.modules.diagnosis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.diagnosis.dto.DiagnosisVO;
import com.repair.modules.diagnosis.entity.DiagnosisRecord;
import com.repair.modules.diagnosis.mapper.DiagnosisRecordMapper;
import com.repair.modules.file.service.FileService;
import com.repair.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosisService {

    private final DiagnosisRecordMapper diagnosisRecordMapper;
    private final Glm4vService glm4vService;
    private final TextDiagnosisService textDiagnosisService;
    private final FileService fileService;
    private final ObjectMapper objectMapper;

    public DiagnosisVO diagnose(MultipartFile[] images, String deviceModel, String apiKey) {
        if (images == null || images.length == 0) {
            throw new BusinessException(400, "请至少上传一张图片");
        }

        List<String> imageUrls = new ArrayList<>();
        List<String> base64List = new ArrayList<>();
        try {
            for (MultipartFile file : images) {
                com.repair.modules.file.dto.SysFileVO fileVo = fileService.upload(file, 2);
                imageUrls.add(fileVo.getUrl());
                byte[] bytes = file.getBytes();
                String base64 = Base64.getEncoder().encodeToString(bytes);
                base64List.add(base64);
            }
        } catch (Exception e) {
            throw new BusinessException(500, "图片上传失败");
        }

        DiagnosisRecord record = new DiagnosisRecord();
        record.setDeviceModel(deviceModel);
        record.setImageUrls(objectMapper.valueToTree(imageUrls).toString());
        record.setStatus(0);
        record.setCreateBy(SecurityUtils.getCurrentUserId());
        diagnosisRecordMapper.insert(record);
        Long diagnosisId = record.getId();

        try {
            // 步骤 1：多模态图片分析
            String visualResult = glm4vService.diagnose(base64List, deviceModel, apiKey);
            if (visualResult == null) {
                record.setStatus(2);
                diagnosisRecordMapper.updateById(record);
                return toVO(record);
            }

            Map<String, Object> visualJson = objectMapper.readValue(visualResult,
                new TypeReference<Map<String, Object>>() {});

            String faultType = (String) visualJson.getOrDefault("faultType", "");
            Double confidence = visualJson.get("confidence") instanceof Number
                ? ((Number) visualJson.get("confidence")).doubleValue() : 0.0;
            String faultLocation = (String) visualJson.getOrDefault("faultLocation", "");

            // 更新基本故障信息
            record.setFaultType(faultType);
            record.setConfidence(BigDecimal.valueOf(confidence));
            diagnosisRecordMapper.updateById(record);

            // 步骤 2：文字诊断
            String textResult = textDiagnosisService.diagnose(faultType, faultLocation, confidence, deviceModel);

            Map<String, Object> textJson = objectMapper.readValue(textResult,
                new TypeReference<Map<String, Object>>() {});

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> suggestionsRaw = (List<Map<String, Object>>) textJson.getOrDefault("repairSuggestions", new ArrayList<>());

            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("faultDescription", textJson.getOrDefault("faultDescription", ""));
            resultMap.put("faultLocation", faultLocation);
            resultMap.put("possibleCauses", textJson.getOrDefault("possibleCauses", new ArrayList<>()));
            record.setDiagnosisResult(objectMapper.writeValueAsString(resultMap));
            record.setRepairSuggestions(objectMapper.writeValueAsString(suggestionsRaw));
            record.setStatus(1);
            diagnosisRecordMapper.updateById(record);

        } catch (Exception e) {
            log.error("AI诊断失败 diagnosisId={}", diagnosisId, e);
            record.setStatus(2);
            diagnosisRecordMapper.updateById(record);
        }

        return toVO(record);
    }

    public DiagnosisVO getDiagnosis(Long id) {
        DiagnosisRecord record = diagnosisRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(404, "诊断记录不存在");
        return toVO(record);
    }

    public PageResult<DiagnosisVO> listHistory(long page, long size) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<DiagnosisRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) wrapper.eq(DiagnosisRecord::getCreateBy, userId);
        wrapper.orderByDesc(DiagnosisRecord::getCreateTime);

        Page<DiagnosisRecord> pg = diagnosisRecordMapper.selectPage(new Page<>(page, size), wrapper);
        List<DiagnosisVO> vos = pg.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    @SuppressWarnings("unchecked")
    private DiagnosisVO toVO(DiagnosisRecord record) {
        DiagnosisVO vo = new DiagnosisVO();
        vo.setId(record.getId());
        vo.setDeviceModel(record.getDeviceModel());
        vo.setFaultType(record.getFaultType());
        vo.setConfidence(record.getConfidence());
        vo.setStatus(record.getStatus());
        vo.setStatusName(getStatusName(record.getStatus()));
        vo.setCreateTime(record.getCreateTime() != null ? record.getCreateTime().toString() : null);

        try {
            if (record.getImageUrls() != null) {
                vo.setImageUrls(objectMapper.readValue(record.getImageUrls(),
                    new TypeReference<List<String>>() {}));
            }
            if (record.getDiagnosisResult() != null) {
                Map<String, Object> resultMap = objectMapper.readValue(record.getDiagnosisResult(),
                    new TypeReference<Map<String, Object>>() {});
                DiagnosisVO.DiagnosisResultDetail detail = new DiagnosisVO.DiagnosisResultDetail();
                detail.setFaultDescription((String) resultMap.getOrDefault("faultDescription", ""));
                detail.setFaultLocation((String) resultMap.getOrDefault("faultLocation", ""));
                detail.setPossibleCauses((List<String>) resultMap.getOrDefault("possibleCauses", new ArrayList<>()));
                vo.setDiagnosisResult(detail);
            }
            if (record.getRepairSuggestions() != null) {
                List<Map<String, Object>> suggestionsRaw = objectMapper.readValue(record.getRepairSuggestions(),
                    new TypeReference<List<Map<String, Object>>>() {});
                List<DiagnosisVO.RepairSuggestion> suggestions = suggestionsRaw.stream().map(m -> {
                    DiagnosisVO.RepairSuggestion s = new DiagnosisVO.RepairSuggestion();
                    s.setStep((String) m.getOrDefault("step", ""));
                    s.setTools((List<String>) m.getOrDefault("tools", new ArrayList<>()));
                    s.setSpareParts((List<String>) m.getOrDefault("spareParts", new ArrayList<>()));
                    return s;
                }).collect(Collectors.toList());
                vo.setRepairSuggestions(suggestions);
            }
        } catch (Exception e) {
            log.warn("解析诊断结果JSON失败 id={}", record.getId(), e);
        }
        return vo;
    }

    private String getStatusName(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 0 -> "诊断中";
            case 1 -> "诊断完成";
            case 2 -> "诊断失败";
            default -> "未知";
        };
    }
}
