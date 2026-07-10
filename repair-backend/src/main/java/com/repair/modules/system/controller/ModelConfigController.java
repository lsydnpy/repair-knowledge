package com.repair.modules.system.controller;

import com.repair.common.Result;
import com.repair.modules.system.entity.ModelConfig;
import com.repair.modules.system.service.ModelConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ModelConfigController {

    private final ModelConfigService modelConfigService;

    @GetMapping("/api/model/list")
    @PreAuthorize("hasRole('管理员')")
    public Result<List<ModelConfig>> list() {
        return Result.success(modelConfigService.listAll());
    }

    @GetMapping("/api/model/{id}")
    @PreAuthorize("hasRole('管理员')")
    public Result<ModelConfig> getById(@PathVariable Long id) {
        return Result.success(modelConfigService.getById(id));
    }

    @PostMapping("/api/model")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> create(@RequestBody ModelConfig config) {
        modelConfigService.create(config);
        return Result.success();
    }

    @PutMapping("/api/model/{id}")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> update(@PathVariable Long id, @RequestBody ModelConfig config) {
        modelConfigService.update(id, config);
        return Result.success();
    }

    @DeleteMapping("/api/model/{id}")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> delete(@PathVariable Long id) {
        modelConfigService.delete(id);
        return Result.success();
    }

    @PutMapping("/api/model/{id}/default")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> setDefault(@PathVariable Long id) {
        modelConfigService.setDefault(id);
        return Result.success();
    }

    @PutMapping("/api/model/{id}/toggle-enabled")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> toggleEnabled(@PathVariable Long id) {
        modelConfigService.toggleEnabled(id);
        return Result.success();
    }
}
