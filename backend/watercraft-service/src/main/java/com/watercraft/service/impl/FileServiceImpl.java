package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.SysFile;
import com.watercraft.dao.mapper.SysFileMapper;
import com.watercraft.service.FileService;
import com.watercraft.service.storage.ImageSignature;
import com.watercraft.service.storage.StorageProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class FileServiceImpl implements FileService {

    private static final int ORIGINAL_NAME_MAX = 255;

    private final SysFileMapper fileMapper;
    private final StorageProperties properties;

    public FileServiceImpl(SysFileMapper fileMapper, StorageProperties properties) {
        this.fileMapper = fileMapper;
        this.properties = properties;
    }

    @Override
    @Transactional
    public UploadedFile store(String originalFilename, long size, InputStream content, Long uploaderId) {
        if (size <= 0) {
            throw new BizException(400, "文件内容为空");
        }
        if (size > properties.getMaxSizeBytes()) {
            throw new BizException(400,
                    "文件超过大小上限 " + (properties.getMaxSizeBytes() / 1024 / 1024) + "MB");
        }

        String extension = extensionOf(originalFilename);
        if (!properties.getAllowedExtensions().contains(extension)) {
            throw new BizException(400, "不支持的文件类型：." + extension);
        }

        byte[] bytes;
        try {
            bytes = content.readAllBytes();
        } catch (IOException e) {
            throw new BizException(400, "读取上传内容失败：" + e.getMessage());
        }
        if (bytes.length == 0) {
            throw new BizException(400, "文件内容为空");
        }

        // 以文件头为准，不看客户端声明的 MIME
        ImageSignature.Sniffed sniffed = ImageSignature.sniff(bytes);
        if (sniffed == null) {
            throw new BizException(400,
                    "文件内容不是受支持的图片格式（支持 png / jpg / webp / gif / avif）");
        }
        if (!sniffed.extension().equals(normalizeExtension(extension))) {
            throw new BizException(400,
                    "扩展名与文件内容不匹配：声明 ." + extension + "，实际是 " + sniffed.extension());
        }

        String sha256 = sha256(bytes);
        Path root = Paths.get(properties.getRoot()).toAbsolutePath().normalize();

        SysFile existing = fileMapper.selectBySha256(sha256);
        if (existing != null) {
            // 内容相同：沿用原记录（url 不变），必要时把丢失的文件补回去
            Path existingPath = root.resolve(existing.getStoredPath()).normalize();
            if (!Files.exists(existingPath)) {
                write(existingPath, bytes);
            }
            return toResult(existing, true);
        }

        String relativePath = relativePathOf(sha256, sniffed.extension());
        write(root.resolve(relativePath).normalize(), bytes);

        SysFile row = new SysFile();
        row.setOriginalName(truncate(originalFilename, ORIGINAL_NAME_MAX));
        row.setStoredPath(relativePath);
        row.setUrl(urlOf(relativePath));
        row.setMime(sniffed.mime());
        row.setFileSize((long) bytes.length);
        row.setSha256(sha256);
        row.setUploaderId(uploaderId);
        fileMapper.insert(row);

        return toResult(row, false);
    }

    // ------------------------------------------------------------------ 后台

    @Override
    public PageResult<StoredFileRow> page(PageQuery pageQuery, String keyword) {
        LambdaQueryWrapper<SysFile> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(SysFile::getOriginalName, value).or().like(SysFile::getUrl, value));
        }
        wrapper.orderByDesc(SysFile::getId);

        Page<SysFile> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<SysFile> result = fileMapper.selectPage(page, wrapper);

        List<StoredFileRow> list = new ArrayList<>(result.getRecords().size());
        for (SysFile row : result.getRecords()) {
            list.add(new StoredFileRow(
                    row.getId(),
                    row.getUrl(),
                    row.getOriginalName(),
                    row.getFileSize() == null ? 0L : row.getFileSize(),
                    row.getMime(),
                    row.getUploaderId(),
                    row.getCreatedAt()
            ));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysFile row = fileMapper.selectById(id);
        if (row == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文件不存在");
        }
        // 先删库再删盘：库删失败了请求会回滚，文件还在，不会出现"有文件没记录"
        fileMapper.deleteById(id);
        Path path = Paths.get(properties.getRoot()).toAbsolutePath().normalize()
                .resolve(row.getStoredPath()).normalize();
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            // 磁盘删不掉不该让整个操作失败：记录已经没了，残留文件顶多占点空间
        }
    }

    // ------------------------------------------------------------------ 内部

    /** 按「年/月/哈希前两位」分层存，避免单目录堆几十万个文件 */
    private String relativePathOf(String sha256, String extension) {
        LocalDate today = LocalDate.now();
        return String.join("/",
                String.valueOf(today.getYear()),
                String.format("%02d", today.getMonthValue()),
                sha256.substring(0, 2),
                sha256 + "." + extension);
    }

    private String urlOf(String relativePath) {
        String prefix = properties.getUrlPrefix();
        if (!prefix.endsWith("/")) {
            prefix = prefix + "/";
        }
        return prefix + relativePath;
    }

    private void write(Path path, byte[] bytes) {
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, bytes);
        } catch (IOException e) {
            throw new BizException(500, "写入磁盘失败：" + e.getMessage());
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null) {
            throw new BizException(400, "文件名不能为空");
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            throw new BizException(400, "文件缺少扩展名");
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** jpeg 与 jpg 视为同一类型 */
    private static String normalizeExtension(String extension) {
        return "jpeg".equals(extension) ? "jpg" : extension;
    }

    private static String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JVM 不支持 SHA-256", e);
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static UploadedFile toResult(SysFile row, boolean deduped) {
        return new UploadedFile(
                row.getId(),
                row.getUrl(),
                row.getOriginalName(),
                row.getFileSize() == null ? 0L : row.getFileSize(),
                row.getMime(),
                row.getSha256(),
                deduped
        );
    }
}
