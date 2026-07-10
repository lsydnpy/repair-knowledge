package com.repair.modules.file.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.file.dto.SysFileVO;
import com.repair.modules.file.entity.SysFile;
import com.repair.modules.file.service.FileService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 文件管理 Controller
 */
@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    /** 上传文件 */
    @PostMapping("/api/file/upload")
    public Result<SysFileVO> upload(@RequestParam("file") MultipartFile file,
                                   @RequestParam(required = false) Integer bizType) {
        return Result.success("上传成功", fileService.upload(file, bizType));
    }

    /** 文件列表 */
    @GetMapping("/api/file/list")
    public Result<PageResult<SysFile>> listFiles(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer bizType,
            @RequestParam(required = false) Long bizId) {
        return Result.success(fileService.listFiles(page, size, bizType, bizId));
    }

    /** 下载/预览文件（支持 MinIO + 本地回退） */
    @GetMapping("/api/file/download/{id}")
    public void download(@PathVariable Long id, HttpServletResponse response) {
        SysFile sf = fileService.getFile(id);
        try (InputStream in = fileService.getFileInputStream(sf)) {
            response.setContentType(sf.getFileType() != null ? sf.getFileType() : "application/octet-stream");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    "inline; filename=\"" + URLEncoder.encode(sf.getFileName(), StandardCharsets.UTF_8) + "\"");
            in.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** 删除文件 */
    @DeleteMapping("/api/file/{id}")
    public Result<Void> deleteFile(@PathVariable Long id) {
        fileService.deleteFile(id);
        return Result.success();
    }

    /** 文档解析入库 */
    @PostMapping("/api/file/parse")
    public Result<Map<String, Object>> parseDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String deviceModel,
            @RequestParam(required = false) String faultType) {
        return Result.success("文档解析并入库成功", fileService.parseDocument(file, deviceModel, faultType));
    }
}
