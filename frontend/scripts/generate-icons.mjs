/**
 * 生成 App 图标（iOS 加到主屏 / Android 安装 / 浏览器标签页）。
 *
 * 用法：pnpm icons            用默认方案 a
 *       pnpm icons b          方案 b
 *       pnpm icons c          方案 c
 *
 * 为什么必须单独有 apple-touch-icon：
 *   iOS Safari「添加到主屏幕」时，如果页面没有 <link rel="apple-touch-icon">，
 *   它会拿**网页截图**当图标 —— 这就是图标很丑的原因。它不会用 favicon.ico。
 *
 * 三条硬性约束（iOS 的规矩）：
 *   1. 必须是 PNG，不能是 SVG（iOS 不认 SVG 图标）
 *   2. 必须**不透明**：透明区域会被 iOS 填成黑色
 *   3. 必须**不留圆角**：iOS 自己会套圆角遮罩，预先切圆角会变成双层圆角
 */
import sharp from 'sharp'
import { mkdir, writeFile } from 'node:fs/promises'
import path from 'node:path'

const OUT_DIR = 'public/icons'
const VARIANT = (process.argv[2] ?? 'a').toLowerCase()

/** 三个候选方案的配色与字形 */
const VARIANTS = {
  /** a：极光渐变底 + 白色「水」 */
  a: {
    bg: `
      <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#38bdf8"/>
        <stop offset="48%" stop-color="#6366f1"/>
        <stop offset="100%" stop-color="#a855f7"/>
      </linearGradient>
      <radialGradient id="glow" cx="0.28" cy="0.22" r="0.85">
        <stop offset="0%" stop-color="#ffffff" stop-opacity="0.45"/>
        <stop offset="60%" stop-color="#ffffff" stop-opacity="0"/>
      </radialGradient>`,
    layers: `<rect width="512" height="512" fill="url(#bg)"/>
      <rect width="512" height="512" fill="url(#glow)"/>`,
    glyph: (s) => `
      <text x="256" y="272" text-anchor="middle" dominant-baseline="middle"
            font-family="Microsoft YaHei, PingFang SC, Noto Sans CJK SC, Source Han Sans SC, sans-serif"
            font-weight="700" font-size="${Math.round(330 * s)}" fill="#ffffff"
            fill-opacity="0.97">水</text>`,
  },

  /** b：深夜底 + 极光光弧 + 白色 W */
  b: {
    bg: `
      <linearGradient id="arc1" x1="0" y1="0" x2="1" y2="0.2">
        <stop offset="0%" stop-color="#0ea5e9" stop-opacity="0"/>
        <stop offset="45%" stop-color="#22d3ee" stop-opacity="0.95"/>
        <stop offset="100%" stop-color="#818cf8" stop-opacity="0"/>
      </linearGradient>
      <linearGradient id="arc2" x1="0" y1="0" x2="1" y2="0.4">
        <stop offset="0%" stop-color="#a855f7" stop-opacity="0"/>
        <stop offset="50%" stop-color="#c084fc" stop-opacity="0.8"/>
        <stop offset="100%" stop-color="#38bdf8" stop-opacity="0"/>
      </linearGradient>`,
    layers: `<rect width="512" height="512" fill="#080b16"/>
      <g transform="rotate(-18 256 256)">
        <rect x="-120" y="150" width="760" height="52" rx="26" fill="url(#arc1)"/>
        <rect x="-120" y="228" width="760" height="34" rx="17" fill="url(#arc1)" opacity="0.5"/>
        <rect x="-120" y="300" width="760" height="64" rx="32" fill="url(#arc2)" opacity="0.55"/>
      </g>`,
    glyph: (s) => `
      <text x="256" y="272" text-anchor="middle" dominant-baseline="middle"
            font-family="Segoe UI, Helvetica, Arial, sans-serif"
            font-weight="700" font-size="${Math.round(260 * s)}" fill="#ffffff"
            letter-spacing="${Math.round(-8 * s)}">W</text>`,
  },

  /** c：天空渐变底 + 水滴（延续现有 favicon 的记号） */
  c: {
    bg: `
      <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#38bdf8"/>
        <stop offset="100%" stop-color="#0ea5e9"/>
      </linearGradient>
      <radialGradient id="glow" cx="0.3" cy="0.2" r="0.8">
        <stop offset="0%" stop-color="#ffffff" stop-opacity="0.4"/>
        <stop offset="60%" stop-color="#ffffff" stop-opacity="0"/>
      </radialGradient>`,
    layers: `<rect width="512" height="512" fill="url(#bg)"/>
      <rect width="512" height="512" fill="url(#glow)"/>`,
    glyph: (s) => `
      <g transform="translate(256 268) scale(${1.55 * s}) translate(-256 -268)">
        <path d="M256 96c67 83 104 137 104 181a104 104 0 1 1-208 0c0-44 37-98 104-181z"
              fill="#ffffff" fill-opacity="0.96"/>
      </g>`,
  },
}

const variant = VARIANTS[VARIANT]
if (!variant) {
  console.error(`未知方案：${VARIANT}（可选 a / b / c）`)
  process.exit(1)
}

/**
 * @param size 输出边长
 * @param scale 字形缩放（maskable 版本要留出安全区）
 */
function buildSvg(size, scale = 1) {
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 512 512">
    <defs>${variant.bg}</defs>
    ${variant.layers}
    ${variant.glyph(scale)}
  </svg>`
}

await mkdir(OUT_DIR, { recursive: true })

const outputs = [
  // iOS 主屏图标：180×180，不透明、直角
  { file: 'apple-touch-icon.png', size: 180, scale: 1 },
  // Android / PWA
  { file: 'icon-192.png', size: 192, scale: 1 },
  { file: 'icon-512.png', size: 512, scale: 1 },
  // maskable：内容压到 72%，避开 Android 的自适应裁切
  { file: 'icon-maskable-512.png', size: 512, scale: 0.72 },
]

for (const item of outputs) {
  const svg = buildSvg(item.size, item.scale ?? 1)
  await sharp(Buffer.from(svg))
    .flatten({ background: '#0b1220' }) // 兜底：确保没有任何透明像素
    .png({ compressionLevel: 9 })
    .toFile(path.join(OUT_DIR, item.file))
  console.log(`  ${item.file.padEnd(26)} ${item.size}×${item.size}  字形 ${Math.round((item.scale ?? 1) * 100)}%`)
}

// 顺手更新 favicon.svg，让标签页图标和主屏图标是同一个
await writeFile('public/favicon.svg', buildSvg(512, 1).replace('width="512" height="512"', 'width="32" height="32"'), 'utf8')
console.log('  favicon.svg                已同步')

// 评审用的三联图（不参与构建）
const sheet = sharp({
  create: { width: 3 * 200 + 4 * 16, height: 200 + 32, channels: 4, background: '#e4e4e7' },
})
const composites = []
for (const [index, key] of ['a', 'b', 'c'].entries()) {
  const v = VARIANTS[key]
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200" viewBox="0 0 512 512">
    <defs>${v.bg}</defs>${v.layers}${v.glyph(1)}</svg>`
  const png = await sharp(Buffer.from(svg)).flatten({ background: '#0b1220' }).png().toBuffer()
  composites.push({ input: png, left: 16 + index * 216, top: 16 })
}
await sheet.composite(composites).png().toFile(path.join(process.env.TEMP ?? '.', 'wc-icons-sheet.png'))
console.log(`\n评审图：${path.join(process.env.TEMP ?? '.', 'wc-icons-sheet.png')}（左 a / 中 b / 右 c）`)
