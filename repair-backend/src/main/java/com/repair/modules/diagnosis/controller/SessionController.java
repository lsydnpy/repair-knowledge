package com.repair.modules.diagnosis.controller;

import com.repair.common.Result;
import com.repair.modules.diagnosis.service.SessionStore;
import com.repair.modules.file.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class SessionController {

    private final SessionStore sessionStore;
    private final FileService fileService;

    @PostMapping("/api/diagnosis/session/create")
    public Result<Map<String, String>> createSession() {
        String sessionId = sessionStore.createSession();
        return Result.success(Map.of("sessionId", sessionId));
    }

    @PostMapping("/api/diagnosis/session/{sessionId}/upload")
    public Result<Void> uploadPhoto(
            @PathVariable String sessionId,
            @RequestParam("image") MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return Result.error(400, "请上传图片");
        }
        try {
            var fileVo = fileService.upload(image, 2);
            sessionStore.addPhoto(sessionId, image.getOriginalFilename(), fileVo.getUrl());
            return Result.success(null);
        } catch (Exception e) {
            return Result.error(500, "图片上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/api/diagnosis/session/{sessionId}/photos")
    public Result<List<SessionStore.PhotoInfo>> getPhotos(@PathVariable String sessionId) {
        return Result.success(sessionStore.getPhotos(sessionId));
    }
}
