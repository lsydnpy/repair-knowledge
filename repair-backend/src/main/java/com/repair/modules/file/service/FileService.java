package com.repair.modules.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.file.config.MinioConfig;
import com.repair.modules.file.dto.SysFileVO;
import com.repair.modules.file.entity.SysFile;
import com.repair.modules.file.mapper.SysFileMapper;
import com.repair.security.SecurityUtils;
import io.minio.*;
import io.minio.errors.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 文件管理服务（支持 MinIO + 本地回退）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final SysFileMapper sysFileMapper;
    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    @Value("${file.upload-path:./uploads}")
    private String uploadPath;

    @Value("${file.max-image-size:10485760}")
    private long maxImageSize;

    @Value("${file.max-doc-size:52428800}")
    private long maxDocSize;

    public SysFileVO upload(MultipartFile file, Integer bizType) {
        // 校验文件大小
        String ext = getExtension(file.getOriginalFilename());
        long maxSize = isImage(ext) ? maxImageSize : maxDocSize;
        if (file.getSize() > maxSize) throw new BusinessException(400, "文件大小超过限制");

        // 生成存储路径
        String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String storedName = UUID.randomUUID().toString() + "." + ext;
        String objectName = dateDir + "/" + storedName;

        if (minioConfig.isEnabled()) {
            try {
                ensureBucketExists();
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(objectName)
                                .stream(file.getInputStream(), file.getSize(), -1)
                                .contentType(file.getContentType())
                                .build()
                );
            } catch (Exception e) {
                log.error("MinIO 上传失败，回退到本地存储", e);
                saveToLocal(file, objectName);
            }
        } else {
            saveToLocal(file, objectName);
        }

        // 保存文件记录
        SysFile sf = new SysFile();
        sf.setFileName(file.getOriginalFilename());
        sf.setFilePath(objectName);
        sf.setFileSize(file.getSize());
        sf.setFileType(file.getContentType());
        sf.setFileExt(ext);
        sf.setBizType(bizType != null ? bizType : 0);
        sf.setCreateBy(SecurityUtils.getCurrentUserId());
        sysFileMapper.insert(sf);

        SysFileVO vo = new SysFileVO();
        vo.setId(sf.getId());
        vo.setFileName(sf.getFileName());
        vo.setFileSize(sf.getFileSize());
        vo.setFileType(sf.getFileType());
        vo.setUrl("/api/file/download/" + sf.getId());
        return vo;
    }

    public PageResult<SysFile> listFiles(long page, long size, Integer bizType, Long bizId) {
        LambdaQueryWrapper<SysFile> wrapper = new LambdaQueryWrapper<>();
        if (bizType != null) wrapper.eq(SysFile::getBizType, bizType);
        if (bizId != null) wrapper.eq(SysFile::getBizId, bizId);
        wrapper.orderByDesc(SysFile::getCreateTime);

        Page<SysFile> pg = sysFileMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(pg.getRecords(), pg.getTotal(), page, size);
    }

    public SysFile getFile(Long id) {
        SysFile sf = sysFileMapper.selectById(id);
        if (sf == null) throw new BusinessException(404, "文件不存在");
        return sf;
    }

    public void deleteFile(Long id) {
        SysFile sf = sysFileMapper.selectById(id);
        if (sf == null) throw new BusinessException(404, "文件不存在");

        int rows = sysFileMapper.deleteById(id);
        if (rows == 0) throw new BusinessException(404, "文件不存在");

        // 从 MinIO 删除
        if (minioConfig.isEnabled()) {
            try {
                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(sf.getFilePath())
                                .build()
                );
            } catch (Exception e) {
                log.error("MinIO 删除文件失败: {}", sf.getFilePath(), e);
            }
        }

        // 从本地删除（兼容旧数据）
        Path localPath = Paths.get(uploadPath, sf.getFilePath());
        try {
            Files.deleteIfExists(localPath);
        } catch (IOException e) {
            log.error("本地文件删除失败: {}", localPath, e);
        }
    }

    /** 获取文件输入流（优先 MinIO，回退本地） */
    public InputStream getFileInputStream(SysFile sf) {
        if (minioConfig.isEnabled()) {
            try {
                return minioClient.getObject(
                        GetObjectArgs.builder()
                                .bucket(minioConfig.getBucket())
                                .object(sf.getFilePath())
                                .build()
                );
            } catch (Exception e) {
                log.error("MinIO 获取文件失败，回退到本地: {}", sf.getFilePath(), e);
            }
        }
        try {
            return Files.newInputStream(Paths.get(uploadPath, sf.getFilePath()));
        } catch (IOException e) {
            throw new BusinessException("文件读取失败");
        }
    }

    /** 文档解析入库（占位实现） */
    public Map<String, Object> parseDocument(MultipartFile file, String deviceModel, String faultType) {
        SysFileVO uploaded = upload(file, 0);
        Map<String, Object> result = new HashMap<>();
        result.put("fileId", uploaded.getId());
        result.put("knowledgeId", null); // TODO: 实际解析后入库
        result.put("title", file.getOriginalFilename());
        result.put("contentPreview", "（文档解析功能待实现）");
        result.put("chunkCount", 0);
        return result;
    }

    private void saveToLocal(MultipartFile file, String objectName) {
        Path destPath = Paths.get(uploadPath, objectName);
        try {
            Files.createDirectories(destPath.getParent());
            file.transferTo(destPath.toFile());
        } catch (IOException e) {
            log.error("本地文件上传失败", e);
            throw new BusinessException("文件上传失败");
        }
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(minioConfig.getBucket()).build()
        );
        if (!exists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(minioConfig.getBucket()).build()
            );
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "unknown";
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }

    private boolean isImage(String ext) {
        return "jpg".equals(ext) || "jpeg".equals(ext) || "png".equals(ext) || "bmp".equals(ext);
    }
}
