package com.example.filetransfer.common;

/**
 * 传输状态枚举
 * 定义文件传输的各个状态
 */
public enum TransferStatus {

    /** 上传中 */
    UPLOADING("uploading", "正在上传"),

    /** 下载中 */
    DOWNLOADING("downloading", "正在下载"),

    /** 传输成功 */
    SUCCESS("success", "传输成功"),

    /** 传输失败 */
    FAILED("failed", "传输失败");

    /** 状态编码 */
    private final String code;

    /** 状态描述 */
    private final String description;

    TransferStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
