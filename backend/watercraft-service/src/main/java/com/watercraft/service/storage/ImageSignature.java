package com.watercraft.service.storage;

/**
 * 图片文件头（魔数）嗅探。
 *
 * <p>为什么不能信客户端传来的 {@code Content-Type}：
 * <ul>
 *   <li>很多客户端（含 PowerShell 的 <code>-Form</code>、部分 HTTP 库）统一发 {@code application/octet-stream}</li>
 *   <li>它完全由调用方决定，把 {@code .exe} 改名成 {@code .png} 再声明 {@code image/png} 一样能过</li>
 * </ul>
 *
 * <p>所以真正可靠的是**看文件内容开头几个字节**。这里只认常见位图格式，
 * 认不出来的一律拒绝。
 */
public final class ImageSignature {

    /** 嗅探结果：规范扩展名 + 对应的 MIME */
    public record Sniffed(String extension, String mime) {
    }

    private ImageSignature() {
    }

    /**
     * @return 认出来了返回类型；认不出来返回 {@code null}
     */
    public static Sniffed sniff(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }

        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (startsWith(bytes, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return new Sniffed("png", "image/png");
        }
        // JPEG: FF D8 FF
        if (startsWith(bytes, 0xFF, 0xD8, 0xFF)) {
            return new Sniffed("jpg", "image/jpeg");
        }
        // GIF: "GIF8"
        if (startsWith(bytes, 0x47, 0x49, 0x46, 0x38)) {
            return new Sniffed("gif", "image/gif");
        }
        // WebP: "RIFF" + 4 字节长度 + "WEBP"
        if (asciiAt(bytes, 0, "RIFF") && asciiAt(bytes, 8, "WEBP")) {
            return new Sniffed("webp", "image/webp");
        }
        // AVIF: 4 字节长度 + "ftyp" + "avif"/"avis"
        if (asciiAt(bytes, 4, "ftyp") && (asciiAt(bytes, 8, "avif") || asciiAt(bytes, 8, "avis"))) {
            return new Sniffed("avif", "image/avif");
        }

        return null;
    }

    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((bytes[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean asciiAt(byte[] bytes, int offset, String ascii) {
        if (bytes.length < offset + ascii.length()) {
            return false;
        }
        for (int i = 0; i < ascii.length(); i++) {
            if ((bytes[offset + i] & 0xFF) != ascii.charAt(i)) {
                return false;
            }
        }
        return true;
    }
}
