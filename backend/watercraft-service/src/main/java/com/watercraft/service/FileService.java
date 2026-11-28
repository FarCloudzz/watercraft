package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.io.InputStream;
import java.time.OffsetDateTime;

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

    /** 后台文件列表 */
    record StoredFileRow(
            Long id,
            String url,
            String originalName,
            long size,
            String mime,
            Long uploaderId,
            OffsetDateTime createdAt
    ) {
    }

    PageResult<StoredFileRow> page(PageQuery pageQuery, String keyword);

    /**
     * 删除文件（库里记录 + 磁盘文件）。
     *
     * <p><b>不检查引用</b>：同一个 URL 可能被文章、词条、生活记录引用着，
     * 删掉之后那些页面会裂图。这是有意为之 —— 引用关系散在多处长文本里，
     * 逐条 LIKE 扫描代价太高；删除前由界面明确提示。
     */
    void delete(Long id);
}
