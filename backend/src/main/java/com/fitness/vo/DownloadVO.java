package com.fitness.vo;

/** 响应附件的文件名及字节内容。 */
public final class DownloadVO {
    private final String fileName;
    private final byte[] content;

    public DownloadVO(String fileName, byte[] content) {
        this.fileName = fileName;
        this.content = content;
    }

    public String getFileName() {
        return fileName;
    }

    public byte[] getContent() {
        return content;
    }
}
