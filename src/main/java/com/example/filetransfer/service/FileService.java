package com.example.filetransfer.service;

import com.example.filetransfer.entity.TransferRecord;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 文件传输服务接口
 * 定义文件上传和下载的业务方法
 */
public interface FileService {

    /**
     * 上传文件
     *
     * @param file 上传的文件
     * @return 传输记录
     */
    TransferRecord uploadFile(MultipartFile file);

    /**
     * 下载文件
     *
     * @param id       传输记录ID，用于追踪进度
     * @param filePath 文件路径
     * @param response HTTP响应
     */
    void downloadFile(String id, String filePath, HttpServletResponse response);

    /**
     * 获取所有传输记录
     *
     * @return 按分类组织的传输记录
     */
    Map<String, List<TransferRecord>> getAllTransferRecords();
}
