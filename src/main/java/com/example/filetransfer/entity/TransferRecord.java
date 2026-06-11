package com.example.filetransfer.entity;

import com.example.filetransfer.common.TransferStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 传输记录实体
 * 记录每次文件上传或下载的详细信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferRecord {

    /** 传输记录ID */
    private String id;

    /** 文件名 */
    private String fileName;

    /** 文件大小（字节） */
    private long fileSize;

    /** 文件大小（格式化后显示） */
    private String fileSizeDisplay;

    /** 传输类型：upload-上传，download-下载 */
    private String transferType;

    /** 传输状态 */
    private TransferStatus status;

    /** 已传输字节数 */
    private long transferredBytes;

    /** 错误信息（传输失败时记录） */
    private String errorMessage;

    /** 文件存储路径 */
    private String filePath;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 完成时间 */
    private LocalDateTime completeTime;

    /**
     * 获取进度百分比（根据已传输字节数/文件大小动态计算）
     */
    public int getProgress() {
        if (fileSize <= 0) {
            return 0;
        }
        return (int) (transferredBytes * 100 / fileSize);
    }

    /**
     * 获取格式化后的文件大小
     */
    public static String formatFileSize(long size) {
        if (size <= 0) {
            return "0 B";
        }
        final String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unitIndex = (int) (Math.log10(size) / Math.log10(1024));
        double displaySize = size / Math.pow(1024, unitIndex);
        return String.format("%.2f %s", displaySize, units[unitIndex]);
    }
}
