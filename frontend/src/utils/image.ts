/**
 * 响应式图片工具。
 *
 * 图片由 `pnpm images`（scripts/optimize-images.mjs）从 public/images 下的原图
 * 生成 480 / 720 / 960 三档 WebP；这里负责拼出 `srcset`。
 *
 * 为什么不直接写 <img src="...jpg">：
 * 卡片实际显示宽度只有 384px，原图 1400px，手机上等于多下 3~4 倍像素。
 * 目录页因此从 1.2MB 图片降到 200KB 上下。
 */
export const IMAGE_WIDTHS = [480, 720, 960] as const

export interface ResponsiveImage {
  /** 最大尺寸，作为 src 兜底（老浏览器 / 不支持 srcset 时用） */
  src: string
  /** 形如 "/images/me1-480.webp 480w, ..." */
  srcset: string
}

/**
 * @param name 不带扩展名的文件名（小写），如 'me1'
 */
export function responsiveImage(name: string): ResponsiveImage {
  const base = `/images/${name}`
  const largest = IMAGE_WIDTHS[IMAGE_WIDTHS.length - 1]
  return {
    src: `${base}-${largest}.webp`,
    srcset: IMAGE_WIDTHS.map((width) => `${base}-${width}.webp ${width}w`).join(', '),
  }
}
