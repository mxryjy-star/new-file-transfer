package com.example.filetransfer.controller;

import com.example.filetransfer.common.Result;
import com.example.filetransfer.entity.TransferRecord;
import com.example.filetransfer.service.FileService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 文件传输控制器
 * 提供文件上传和下载的REST接口
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * 上传文件接口
     * 支持multipart/form-data格式的文件上传
     *
     * @param file 上传的文件
     * @return 传输记录
     */
    @PostMapping("/upload")
    public Result<TransferRecord> uploadFile(@RequestParam("file") MultipartFile file) {
        log.info("收到文件上传请求: {}", file.getOriginalFilename());

        if (file.isEmpty()) {
            return Result.error("上传文件不能为空");
        }

        try {
            TransferRecord record = fileService.uploadFile(file);
            return Result.success(record);
        } catch (Exception e) {
            log.error("文件上传异常", e);
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 下载文件接口
     * 直接通过HTTP响应流返回文件内容
     *
     * @param id       传输记录ID，用于追踪进度
     * @param filePath 文件路径
     * @param response HTTP响应
     */
    @GetMapping("/download")
    public void downloadFile(
            @RequestParam("id") String id,
            @RequestParam("filePath") String filePath,
            HttpServletResponse response) {
        log.info("收到文件下载请求, ID: {}, 路径: {}", id, filePath);
        fileService.downloadFile(id, filePath, response);
    }

    /**
     * 获取所有传输记录接口
     * 按状态分类返回：上传中、下载中、成功、失败
     *
     * @return 分类后的传输记录
     */
    @GetMapping("/records")
    public Result<Map<String, List<TransferRecord>>> getTransferRecords() {
        Map<String, List<TransferRecord>> records = fileService.getAllTransferRecords();
        return Result.success(records);
    }

}
