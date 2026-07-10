package com.repair.modules.file.controller;

import com.repair.common.Result;
import com.repair.modules.file.config.MinioConfig;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.RemoveBucketArgs;
import io.minio.messages.Bucket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MinIO Bucket 管理接口（仅管理员可用）
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/minio")
public class MinioController {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    /** 列出所有 bucket */
    @GetMapping("/buckets")
    public Result<List<Map<String, Object>>> listBuckets() {
        List<Map<String, Object>> list = new ArrayList<>();
        try {
            for (Bucket b : minioClient.listBuckets()) {
                Map<String, Object> m = new HashMap<>();
                m.put("name", b.name());
                m.put("creationDate", b.creationDate());
                m.put("current", b.name().equals(minioConfig.getBucket()));
                list.add(m);
            }
        } catch (Exception e) {
            log.error("获取 MinIO bucket 列表失败", e);
            return Result.error("获取 bucket 列表失败：" + e.getMessage());
        }
        return Result.success(list);
    }

    /** 创建 bucket */
    @PostMapping("/buckets/{bucketName}")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> createBucket(@PathVariable String bucketName) {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (exists) {
                return Result.error("Bucket 已存在");
            }
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            return Result.<Void>success("Bucket 创建成功", null);
        } catch (Exception e) {
            log.error("创建 MinIO bucket 失败: {}", bucketName, e);
            return Result.error("创建失败：" + e.getMessage());
        }
    }

    /** 删除 bucket（仅空桶可删） */
    @DeleteMapping("/buckets/{bucketName}")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> deleteBucket(@PathVariable String bucketName) {
        try {
            minioClient.removeBucket(RemoveBucketArgs.builder().bucket(bucketName).build());
            return Result.<Void>success("Bucket 删除成功", null);
        } catch (Exception e) {
            log.error("删除 MinIO bucket 失败: {}", bucketName, e);
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    /** 获取当前使用的 bucket */
    @GetMapping("/bucket/current")
    public Result<Map<String, String>> getCurrentBucket() {
        Map<String, String> m = new HashMap<>();
        m.put("bucket", minioConfig.getBucket());
        return Result.success(m);
    }
}
