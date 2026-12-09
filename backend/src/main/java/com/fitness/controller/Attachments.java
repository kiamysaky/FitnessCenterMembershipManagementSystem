package com.fitness.controller;

import com.fitness.vo.DownloadVO;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** 统一报表和数据库备份的下载响应。 */
final class Attachments {
    private Attachments() {
    }

    static ResponseEntity<byte[]> download(DownloadVO file, MediaType contentType) {
        return ResponseEntity.ok().contentType(contentType).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.getFileName()).build().toString())
                .body(file.getContent());
    }
}
