package com.watercraft.api.content;

import com.watercraft.common.exception.BizException;
import com.watercraft.service.FileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 文件上传测试。
 *
 * <p>存储根目录指向 {@code target/test-uploads}，不碰真实 uploads；
 * 数据库写入靠 {@code @Transactional} 回滚，磁盘文件在 {@code @AfterEach} 清掉。
 *
 * <p>重点：类型判定只看**文件头魔数**，不看客户端声明的 MIME。
 */
@SpringBootTest
@ActiveProfiles({"local", "test"})
@Transactional
@TestPropertySource(properties = {
        "watercraft.storage.root=target/test-uploads"
})
class FileServiceIntegrationTest {

    /** PNG 文件头：89 50 4E 47 0D 0A 1A 0A */
    private static final byte[] PNG_BYTES = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    /** JPEG 文件头：FF D8 FF */
    private static final byte[] JPEG_BYTES = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46
    };

    private static final Path STORAGE_ROOT =
            Paths.get("target/test-uploads").toAbsolutePath().normalize();

    @Autowired
    private FileService fileService;

    @AfterEach
    void cleanUp() throws IOException {
        if (!Files.exists(STORAGE_ROOT)) {
            return;
        }
        try (var paths = Files.walk(STORAGE_ROOT)) {
            paths.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // 清理失败不影响断言
                        }
                    });
        }
    }

    private FileService.UploadedFile upload(byte[] bytes, String filename) {
        return fileService.store(filename, bytes.length, new ByteArrayInputStream(bytes), 1L);
    }

    @Test
    @DisplayName("上传 PNG：嗅探出 image/png，写盘并返回 URL")
    void storesPng() {
        FileService.UploadedFile result = upload(PNG_BYTES, "封面图.png");

        assertThat(result.deduped()).isFalse();
        assertThat(result.url()).startsWith("/api/uploads/").endsWith(".png");
        assertThat(result.mime()).isEqualTo("image/png");
        assertThat(result.sha256()).hasSize(64);
        assertThat(result.size()).isEqualTo(PNG_BYTES.length);

        String relative = result.url().substring("/api/uploads/".length());
        assertThat(STORAGE_ROOT.resolve(relative)).exists();
    }

    @Test
    @DisplayName("jpeg 扩展名同样识别为 image/jpeg")
    void storesJpegWithJpegExtension() {
        FileService.UploadedFile result = upload(JPEG_BYTES, "照片.jpeg");

        assertThat(result.mime()).isEqualTo("image/jpeg");
        // 规范扩展名统一成 jpg
        assertThat(result.url()).endsWith(".jpg");
    }

    @Test
    @DisplayName("同内容二次上传走去重：同一条记录、同一个 URL")
    void dedupesSameContent() {
        FileService.UploadedFile first = upload(PNG_BYTES, "a.png");
        FileService.UploadedFile second = upload(PNG_BYTES, "b.png");

        assertThat(second.deduped()).isTrue();
        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.url()).isEqualTo(first.url());
    }

    @Test
    @DisplayName("非图片扩展名直接拒绝")
    void rejectsNonImageExtension() {
        assertThatThrownBy(() -> upload("hello".getBytes(), "note.txt"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不支持的文件类型");
    }

    @Test
    @DisplayName("扩展名是图片但内容不是 → 魔数嗅探拒绝")
    void rejectsFakeImage() {
        assertThatThrownBy(() -> upload("<html>hack</html>".getBytes(), "fake.png"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不是受支持的图片格式");
    }

    @Test
    @DisplayName("扩展名与内容不匹配时拒绝（PNG 内容命名成 .gif）")
    void rejectsExtensionMismatch() {
        assertThatThrownBy(() -> upload(PNG_BYTES, "伪装.gif"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("扩展名与文件内容不匹配");
    }

    @Test
    @DisplayName("空文件被拒绝")
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> upload(new byte[0], "empty.png"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("为空");
    }

    @Test
    @DisplayName("没有扩展名被拒绝")
    void rejectsMissingExtension() {
        assertThatThrownBy(() -> upload(PNG_BYTES, "noextension"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("扩展名");
    }
}
