/**
 * 把 public/images 下的原图导出成多尺寸 WebP，供 <img srcset> 使用。
 *
 * 用法：pnpm images
 *
 * 产物：public/images/<name>-480.webp、<name>-960.webp
 * 原图（.jpg）保留作为源文件与 og:image 兜底，脚本只读不删。
 *
 * 为什么要有这个脚本：
 * 卡片实际显示宽度只有 384px，而原图是 1400px —— 手机上白白多下 3~4 倍像素，
 * 目录页光图片就有 1.2 MB，LCP 被拖到 8 秒。
 */
import sharp from 'sharp'
import { readdir, stat } from 'node:fs/promises'
import path from 'node:path'

const SRC_DIR = 'public/images'
/**
 * 三档宽度：手机上卡片约 342px 宽，DPR 2 时需要 ~684px，
 * 所以必须有 720 这一档，否则浏览器会一路跳到 960w（多下 40%）。
 */
const WIDTHS = [480, 720, 960]
const QUALITY = 78

const files = (await readdir(SRC_DIR)).filter((f) => /\.(jpe?g|png)$/i.test(f))

if (files.length === 0) {
  console.log('没有找到源图，跳过')
  process.exit(0)
}

let before = 0
let after = 0

for (const file of files) {
  const name = path.parse(file).name.toLowerCase()
  const input = path.join(SRC_DIR, file)
  const sourceSize = (await stat(input)).size
  const meta = await sharp(input).metadata()

  before += sourceSize
  const outputs = []

  for (const width of WIDTHS) {
    // 小图不放大
    if (meta.width && meta.width < width) continue

    const out = path.join(SRC_DIR, `${name}-${width}.webp`)
    const info = await sharp(input)
      .resize({ width, withoutEnlargement: true })
      .webp({ quality: QUALITY })
      .toFile(out)

    outputs.push(`${width}w ${Math.round(info.size / 1024)}KB`)
    after += info.size
  }

  console.log(
    `${file.padEnd(14)} ${String(meta.width).padStart(4)}px ${String(Math.round(sourceSize / 1024)).padStart(5)}KB  →  ${outputs.join(' · ')}`,
  )
}

console.log(
  `\n合计：源图 ${(before / 1024 / 1024).toFixed(2)} MB → 衍生图 ${(after / 1024 / 1024).toFixed(2)} MB（${WIDTHS.join('w / ')}w，WebP q${QUALITY}）`,
)
