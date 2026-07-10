package com.repair.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.BusinessException;
import com.repair.modules.system.entity.ModelConfig;
import com.repair.modules.system.mapper.ModelConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ModelConfigService {

    private final ModelConfigMapper modelConfigMapper;

    public List<ModelConfig> listAll() {
        return modelConfigMapper.selectList(
                new LambdaQueryWrapper<ModelConfig>().orderByDesc(ModelConfig::getUpdateTime));
    }

    public ModelConfig getById(Long id) {
        ModelConfig config = modelConfigMapper.selectById(id);
        if (config == null) {
            throw new BusinessException(404, "模型配置不存在");
        }
        return config;
    }

    @Transactional
    public void create(ModelConfig config) {
        Long count = modelConfigMapper.selectCount(
                new LambdaQueryWrapper<ModelConfig>().eq(ModelConfig::getModelId, config.getModelId()));
        if (count > 0) {
            throw new BusinessException(400, "模型标识已存在");
        }
        config.setId(null);
        modelConfigMapper.insert(config);
    }

    @Transactional
    public void update(Long id, ModelConfig config) {
        ModelConfig existing = getById(id);
        existing.setModelName(config.getModelName());
        existing.setType(config.getType());
        existing.setAccessType(config.getAccessType());
        existing.setApiEndpoint(config.getApiEndpoint());
        existing.setApiKey(config.getApiKey());
        existing.setModelIdentifier(config.getModelIdentifier());
        existing.setParams(config.getParams());
        modelConfigMapper.updateById(existing);
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        modelConfigMapper.deleteById(id);
    }

    @Transactional
    public void setDefault(Long id) {
        ModelConfig config = getById(id);
        // 清除该类型所有模型的默认标志
        modelConfigMapper.update(null,
                new LambdaQueryWrapper<ModelConfig>()
                        .eq(ModelConfig::getType, config.getType())
                        .eq(ModelConfig::getDefaultFlag, 1));
        // 设置当前模型为默认
        config.setDefaultFlag(1);
        modelConfigMapper.updateById(config);
    }

    @Transactional
    public void toggleEnabled(Long id) {
        ModelConfig config = getById(id);
        config.setEnabledFlag(config.getEnabledFlag() == 1 ? 0 : 1);
        modelConfigMapper.updateById(config);
    }
}
