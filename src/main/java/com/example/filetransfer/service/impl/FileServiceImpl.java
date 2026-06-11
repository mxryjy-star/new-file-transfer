package com.example.filetransfer.service.impl;

import com.example.filetransfer.common.TransferStatus;
import com.example.filetransfer.entity.TransferRecord;
import com.example.filetransfer.service.FileService;
import com.example.filetransfer.websocket.ProgressTracker;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 文件传输服务实现类
 * 实现文件上传和下载的具体业务逻辑
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Logger log = LoggerFactory.getLogger(FileServiceImpl.class);

    /** 上传文件存储目录 */
    @Value("${file.upload-dir:${user.dir}/uploads}")
    private String uploadDir;

    /** 进度追踪器 */
    private final ProgressTracker progressTracker;

    public FileServiceImpl(ProgressTracker progressTracker) {
        this.progressTracker = progressTracker;
    }

    @Override
    public TransferRecord uploadFile(MultipartFile file) {
        // 校验文件是否为空
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            originalFilename = "unknown";
        }

        long fileSize = file.getSize();

        // 创建传输记录，初始状态为上传中
        TransferRecord record = progressTracker.createTransfer(originalFilename, fileSize, "upload");

        try {
            // 确保上传目录存在
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // 生成唯一文件名，防止覆盖
            String uniqueFileName = record.getId() + "_" + originalFilename;
            Path targetPath = uploadPath.resolve(uniqueFileName);

            // 使用缓冲流写入文件，同时追踪进度
            try (InputStream inputStream = file.getInputStream();
                 OutputStream outputStream = new FileOutputStream(targetPath.toFile())) {

                byte[] buffer = new byte[8192];
                long totalBytesRead = 0;
                int bytesRead;
                long lastPushTime = System.currentTimeMillis();

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;

                    // 控制推送频率，避免过于频繁（每200ms推送一次）
                    long currentTime = System.currentTimeMillis();
                    if (currentTime - lastPushTime > 200) {
                        progressTracker.updateProgress(record.getId(), totalBytesRead);
                        lastPushTime = currentTime;
                    }
                }

                // 写入完成后设置文件路径并标记成功
                record.setFilePath(targetPath.toString());
                progressTracker.updateProgress(record.getId(), totalBytesRead);
                progressTracker.completeSuccess(record.getId());

                log.info("文件上传成功: {} ({} bytes)", originalFilename, fileSize);
            }

        } catch (Exception e) {
            log.error("文件上传失败: {}", originalFilename, e);
            progressTracker.completeFailed(record.getId(), "上传失败: " + e.getMessage());
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }

        // 返回最终状态的记录
        return progressTracker.getTransfer(record.getId());
    }

    @Override
    public void downloadFile(String id, String filePath, HttpServletResponse response) {
        File file = new File(filePath);

        // 校验文件是否存在
        if (!file.exists() || !file.isFile()) {
            log.error("下载文件不存在: {}", filePath);
            progressTracker.completeFailed(id, "文件不存在");
            throw new RuntimeException("文件不存在: " + filePath);
        }

        String fileName = file.getName();
        // 去除ID前缀，还原原始文件名
        String originalFileName = fileName;
        int underscoreIndex = fileName.indexOf('_');
        if (underscoreIndex > 0) {
            originalFileName = fileName.substring(underscoreIndex + 1);
        }

        long fileSize = file.length();

        // 更新记录状态为下载中
        TransferRecord record = progressTracker.getTransfer(id);
        if (record != null) {
            record.setStatus(TransferStatus.DOWNLOADING);
            record.setTransferredBytes(0);
            // 将记录加入活跃列表
            progressTracker.getActiveTransfers().put(id, record);
            progressTracker.broadcastProgress(record);
        }

        // 设置HTTP响应头
        response.setContentType("application/octet-stream");
        response.setContentLengthLong(fileSize);

        // 使用UTF-8编码文件名，解决中文文件名乱码问题
        String encodedFileName = URLEncoder.encode(originalFileName, StandardCharsets.UTF_8)
                .replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encodedFileName + "\"; filename*=UTF-8''" + encodedFileName);

        // 使用缓冲流传输文件，同时追踪进度
        try (InputStream inputStream = new FileInputStream(file);
             OutputStream outputStream = response.getOutputStream()) {

            byte[] buffer = new byte[8192];
            long totalBytesSent = 0;
            int bytesRead;
            long lastPushTime = System.currentTimeMillis();

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
                totalBytesSent += bytesRead;

                // 控制推送频率（每200ms推送一次）
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastPushTime > 200) {
                    progressTracker.updateProgress(id, totalBytesSent);
                    lastPushTime = currentTime;
                }
            }

            outputStream.flush();

            // 标记下载完成
            progressTracker.updateProgress(id, totalBytesSent);
            progressTracker.completeSuccess(id);

            log.info("文件下载成功: {} ({} bytes)", originalFileName, fileSize);

        } catch (IOException e) {
            log.error("文件下载失败: {}", originalFileName, e);
            progressTracker.completeFailed(id, "下载失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, List<TransferRecord>> getAllTransferRecords() {
        // 获取所有传输记录
        Map<String, TransferRecord> allTransfers = progressTracker.getAllTransfers();

        // 按状态分类
        List<TransferRecord> uploading = new ArrayList<>();
        List<TransferRecord> downloading = new ArrayList<>();
        List<TransferRecord> success = new ArrayList<>();
        List<TransferRecord> failed = new ArrayList<>();

        for (TransferRecord record : allTransfers.values()) {
            switch (record.getStatus()) {
                case UPLOADING:
                    uploading.add(record);
                    break;
                case DOWNLOADING:
                    downloading.add(record);
                    break;
                case SUCCESS:
                    success.add(record);
                    break;
                case FAILED:
                    failed.add(record);
                    break;
            }
        }

        // 按创建时间排序（最新的在前）
        Comparator<TransferRecord> byTime = (a, b) -> b.getCreateTime().compareTo(a.getCreateTime());

        uploading.sort(byTime);
        downloading.sort(byTime);
        success.sort(byTime);
        failed.sort(byTime);

        Map<String, List<TransferRecord>> result = new LinkedHashMap<>();
        result.put("uploading", uploading);
        result.put("downloading", downloading);
        result.put("success", success);
        result.put("failed", failed);

        return result;
    }
}
