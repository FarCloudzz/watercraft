package com.watercraft.service;

import java.io.InputStream;

/**
 * 文件存储。
 *
 * <p>刻意不接收 {@code MultipartFile}：service 层不该依赖 spring-web，
 * 由 Controller 把上传内容拆成「文件名 + 大小 + 流」再传进来。
 *
 * <p>也不接收客户端声明的 MIME —— 类型由 {@code ImageSignature} 嗅探文件头决定。
 */
public interface FileService {

    /** 上传结果 */
    record UploadedFile(
            Long id,
            String url,
            String originalName,
            long size,
            String mime,
            String sha256,
            boolean deduped
    ) {
    }

    /**
     * 存一个文件。
     *
     * @param originalFilename 原始文件名（用来取扩展名和展示）
     * @param size             字节数
     * @param content          内容流（由调用方负责关闭）
     * @param uploaderId       上传者
     * @return 去重时 {@code deduped = true}，url 指向已存在的文件
     */
    UploadedFile store(String originalFilename,
                       long size,
                       InputStream content,
                       Long uploaderId);
}
