/**
 * 把 MySQL `forcaritas.article` 的历史文章导入 watercraft。
 *
 * 用法：
 *   1) 先从 MySQL 导出 JSONL（每行一个 JSON 对象）：
 *      mysql -u root -p --default-character-set=utf8mb4 -N -B --raw \
 *        -e "select json_object('id',id,'title',title,'question',question,'zhihu',zhihu_link,
 *             'author',author,'tags',tags,'content',content)
 *             from forcaritas.article order by id" > caritas.jsonl
 *   2) node scripts/import-caritas.mjs caritas.jsonl
 *
 * 为什么走 HTTP 接口而不是直接 INSERT：
 *   content_html 必须由后端渲染（commonmark + jsoup 消毒），
 *   摘要、slug 去重、标签关联也都是服务层逻辑，直接写库会绕过它们。
 *
 * 幂等性：slug 由标题确定性生成（重名时补 MySQL id），
 * 重复执行时后端会返回 1004（slug 已占用），脚本按「已导入」跳过。
 *
 * 环境变量：
 *   API_BASE  默认 http://127.0.0.1:8082/api
 *   ADMIN_EMAIL / ADMIN_PASSWORD  默认取开发环境的 admin
 *   CONCURRENCY 默认 8
 */
import { createReadStream } from 'node:fs'
import { createInterface } from 'node:readline'

const API_BASE = process.env.API_BASE ?? 'http://127.0.0.1:8082/api'
const ADMIN_EMAIL = process.env.ADMIN_EMAIL ?? 'admin@watercraft.local'
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD ?? '123456'
const CONCURRENCY = Number(process.env.CONCURRENCY ?? 8)
const CATEGORY_NAME = 'Caritas'

const file = process.argv[2]
if (!file) {
  console.error('用法: node scripts/import-caritas.mjs <caritas.jsonl>')
  process.exit(1)
}

// ---------------------------------------------------------------- 工具

/** 对齐后端 SlugUtils：保留汉字 / a-z / 0-9 / 连字符 */
function slugify(title, max = 200) {
  let slug = title.trim().replace(/\s+/g, '-').toLowerCase()
  slug = slug.replace(/[^\p{Script=Han}a-z0-9-]/gu, '-')
  slug = slug.replace(/-{2,}/g, '-').replace(/^-+|-+$/g, '')
  if (slug.length > max) {
    slug = slug.slice(0, max).replace(/^-+|-+$/g, '')
  }
  return slug
}

/** 标签只取层级路径的末级：「1-家族/1B-处世/2d-文责意识」→「2d-文责意识」 */
function normalizeTags(raw) {
  if (!raw) return []
  let list
  try {
    list = JSON.parse(raw)
  } catch {
    return []
  }
  if (!Array.isArray(list)) return []

  const seen = new Set()
  const result = []
  for (const item of list) {
    if (typeof item !== 'string') continue
    const name = item.split('/').pop()?.trim()
    if (!name || seen.has(name)) continue
    seen.add(name)
    result.push(name)
  }
  return result
}

function normalizeAuthor(raw) {
  if (!raw) return null
  const name = raw.trim().replace(/^#/, '').trim()
  return name || null
}

async function eachLine(handler) {
  const stream = createReadStream(file, { encoding: 'utf8' })
  const reader = createInterface({ input: stream, crlfDelay: Infinity })
  let index = 0
  for await (const line of reader) {
    const text = line.trim()
    if (!text) continue
    index += 1
    await handler(JSON.parse(text), index)
  }
  return index
}

let token = ''

async function api(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(options.headers ?? {}),
    },
  })
  const body = await res.json().catch(() => ({}))
  return { status: res.status, ...body }
}

// ---------------------------------------------------------------- 1. 登录

const login = await api('/auth/login', {
  method: 'POST',
  body: JSON.stringify({ email: ADMIN_EMAIL, password: ADMIN_PASSWORD }),
})
if (!login.data?.token) {
  console.error('登录失败：', login.message ?? login.status)
  process.exit(1)
}
token = login.data.token
console.log('登录成功')

// ---------------------------------------------------------------- 2. 分类

let categoryId
{
  const flat = await api('/blog/categories/flat')
  const existing = (flat.data ?? []).find((item) => item.name === CATEGORY_NAME)
  if (existing) {
    categoryId = existing.id
    console.log(`分类已存在：${CATEGORY_NAME} (id=${categoryId})`)
  } else {
    const created = await api('/blog/categories', {
      method: 'POST',
      body: JSON.stringify({ name: CATEGORY_NAME, slug: 'caritas', sort: 10, parentId: 0 }),
    })
    categoryId = created.data
    console.log(`新建分类：${CATEGORY_NAME} (id=${categoryId})`)
  }
}

// ---------------------------------------------------------------- 3. 标签

console.log('扫描标签…')
const tagNames = new Set()
await eachLine((row) => {
  for (const name of normalizeTags(row.tags)) tagNames.add(name)
})
console.log(`共 ${tagNames.size} 个标签`)

const tagMap = new Map()
{
  const existing = await api('/blog/tags')
  for (const tag of existing.data ?? []) {
    tagMap.set(tag.name, tag.id)
  }
  const toCreate = [...tagNames].filter((name) => !tagMap.has(name))
  console.log(`已有 ${tagMap.size} 个，需新建 ${toCreate.length} 个`)

  for (const name of toCreate) {
    if (tagMap.has(name)) continue
    const created = await api('/blog/tags', {
      method: 'POST',
      body: JSON.stringify({ name, slug: slugify(name, 64) || undefined }),
    })
    if (created.data) {
      tagMap.set(name, created.data)
    } else {
      console.warn(`  标签创建失败 ${name}: ${created.message}`)
    }
  }
  console.log(`标签就绪：${tagMap.size}`)
}

// ---------------------------------------------------------------- 4. 文章

const usedSlugs = new Set()
const stats = { total: 0, created: 0, skipped: 0, failed: 0 }
const failures = []

async function importOne(row) {
  const title = (row.title?.trim() || row.question?.trim() || '未命名').slice(0, 200)
  const content = row.content ?? ''

  let slug = slugify(title) || `caritas-${row.id}`
  if (usedSlugs.has(slug)) {
    // 同一批里标题重复：补 MySQL id，保证确定且唯一
    slug = `${slug}-${row.id}`
  }
  usedSlugs.add(slug)

  const tagIds = normalizeTags(row.tags)
    .map((name) => tagMap.get(name))
    .filter(Boolean)

  const payload = {
    title,
    slug,
    contentMd: content,
    categoryId,
    status: 1,
    isTop: false,
    tagIds,
    sourceAuthor: normalizeAuthor(row.author),
    sourceUrl: row.zhihu?.trim() || null,
  }

  const result = await api('/blog/articles', { method: 'POST', body: JSON.stringify(payload) })

  if (result.code === 200) {
    stats.created += 1
  } else if (result.code === 1004) {
    // slug 已占用 = 上次已经导入过
    stats.skipped += 1
  } else {
    stats.failed += 1
    if (failures.length < 20) {
      failures.push({ id: row.id, title, message: result.message })
    }
  }
}

/** 固定并发的工作池 */
async function run() {
  const rows = []
  await eachLine((row) => {
    rows.push(row)
  })
  stats.total = rows.length
  console.log(`共 ${rows.length} 条待导入，并发 ${CONCURRENCY}`)

  let cursor = 0
  let done = 0
  const startedAt = Date.now()

  async function worker() {
    while (cursor < rows.length) {
      const row = rows[cursor++]
      try {
        await importOne(row)
      } catch (error) {
        stats.failed += 1
        if (failures.length < 20) {
          failures.push({ id: row.id, title: row.title, message: String(error) })
        }
      }
      done += 1
      if (done % 200 === 0 || done === rows.length) {
        const seconds = ((Date.now() - startedAt) / 1000).toFixed(0)
        console.log(
          `  ${done}/${rows.length}  新建 ${stats.created}  跳过 ${stats.skipped}  失败 ${stats.failed}  (${seconds}s)`,
        )
      }
    }
  }

  await Promise.all(Array.from({ length: CONCURRENCY }, worker))
}

await run()

console.log('\n=== 完成 ===')
console.log(`  总数 ${stats.total}`)
console.log(`  新建 ${stats.created}`)
console.log(`  跳过（已存在）${stats.skipped}`)
console.log(`  失败 ${stats.failed}`)
if (failures.length) {
  console.log('  失败样例：')
  for (const item of failures) {
    console.log(`    #${item.id} ${item.title} → ${item.message}`)
  }
}
