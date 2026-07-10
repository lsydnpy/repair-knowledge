package com.repair.config;

import com.repair.modules.knowledge.service.KnowledgeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.File;

@Slf4j
@Component
@RequiredArgsConstructor
public class PdfImportRunner implements CommandLineRunner {

    private final KnowledgeService knowledgeService;

    @Value("${repair.pdf.import-path:}")
    private String pdfImportPath;

    @Override
    public void run(String... args) {
        if (!StringUtils.hasText(pdfImportPath)) {
            log.info("PDF 导入路径未配置（repair.pdf.import-path），跳过导入");
            return;
        }
        File file = new File(pdfImportPath);
        if (!file.exists()) {
            log.warn("PDF 文件不存在: {}", pdfImportPath);
            return;
        }
        // 判断一下是否已经导入过，如果数据库里有就不重复导了
        try {
            log.info("发现本地 PDF 手册，开始执行解析入库: {}", pdfImportPath);
            knowledgeService.importLocalPdf(pdfImportPath, "摩托车通用");
            log.info("PDF 手册入库完成！RAG 检索已就绪。");

            // 为了防止每次重启都重复导入，导入完成后将其重命名
            file.renameTo(new File(pdfImportPath + ".imported"));
        } catch (Exception e) {
            log.error("PDF 入库失败", e);
        }
    }
}
