package com.watercraft.api.controller;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.FileService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * 文件上传。
 *
 * <p>只有图片，按内容 SHA-256 去重：同样的一张图传 10 次，磁盘上只有一份、库里也只有一条。
 *
 * <p>注意这里**不传客户端声明的 MIME**：类型由服务端嗅探文件头决定，
 * 客户端说是 {@code image/png} 不算数。
 */
@RestController
@RequestMapping("/system/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:file:upload')")
    public Result<FileService.UploadedFile> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }

        Long uploaderId = CurrentUserHolder.require().userId();

        try (InputStream content = file.getInputStream()) {
            return Result.ok(fileService.store(
                    file.getOriginalFilename(),
                    file.getSize(),
                    content,
                    uploaderId));
        } catch (IOException e) {
            throw new BizException(400, "读取上传内容失败：" + e.getMessage());
        }
    }

    /** 后台文件列表 */
    @GetMapping
    @PreAuthorize("hasAuthority('system:file:list')")
    public Result<PageResult<FileService.StoredFileRow>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword) {
        return Result.ok(fileService.page(pageQuery, keyword));
    }

    /**
     * 删除文件（记录 + 磁盘）。
     *
     * <p>不检查引用：删掉之后，引用这张图的地方会裂图。界面里会先提示。
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:file:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        fileService.delete(id);
        return Result.ok();
    }
}
