<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile } from '@/api/profile'
import { BizError } from '@/api/http'
import ImageUploader from '@/components/biz/ImageUploader.vue'

/**
 * 站点资料（关于页）。
 *
 * socials 在库里是 jsonb 对象，这里用「键值对行」来编辑：
 * 键是展示名（GitHub / 邮箱 / 本站源码），值是链接或地址。
 *
 * timeline 在库里是 jsonb 数组。页面上是带时间轴的卡片，所以这里也按「一段一段」编辑，
 * 要点用多行文本（一行一条）、标签用逗号分隔 —— 比让人写 JSON 现实。
 */
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  displayName: '',
  headline: '',
  avatarUrl: '',
  bioMd: '',
  resumeMd: '',
})

/** 图集：关于页左上那几张照片 */
const gallery = ref<string[]>([])

/** 键值对行；保存时收集成对象，空行忽略 */
const socialRows = ref<Array<{ key: string; value: string }>>([])

/** 时间线：编辑态用文本字段，保存时再拆成数组 */
interface TimelineDraft {
  period: string
  role: string
  org: string
  pointsText: string
  tagsText: string
}

const timeline = ref<TimelineDraft[]>([])

function addSocial() {
  socialRows.value.push({ key: '', value: '' })
}

function removeSocial(index: number) {
  socialRows.value.splice(index, 1)
}

function addTimeline() {
  timeline.value.push({ period: '', role: '', org: '', pointsText: '', tagsText: '' })
}

function removeTimeline(index: number) {
  timeline.value.splice(index, 1)
}

function moveTimeline(index: number, delta: number) {
  const target = index + delta
  if (target < 0 || target >= timeline.value.length) return
  const list = [...timeline.value]
  const [item] = list.splice(index, 1)
  list.splice(target, 0, item)
  timeline.value = list
}

async function load() {
  loading.value = true
  try {
    const profile = await getProfile()
    form.displayName = profile.displayName
    form.headline = profile.headline ?? ''
    form.avatarUrl = profile.avatarUrl ?? ''
    form.bioMd = profile.bioMd
    form.resumeMd = profile.resumeMd
    socialRows.value = Object.entries(profile.socials).map(([key, value]) => ({ key, value }))
    gallery.value = [...profile.gallery]
    timeline.value = profile.timeline.map((item) => ({
      period: item.period ?? '',
      role: item.role ?? '',
      org: item.org ?? '',
      pointsText: item.points.join('\n'),
      tagsText: item.tags.join(', '),
    }))
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!form.displayName.trim()) {
    ElMessage.warning('显示名不能为空')
    return
  }
  const socials: Record<string, string> = {}
  for (const row of socialRows.value) {
    if (row.key.trim() && row.value.trim()) socials[row.key.trim()] = row.value.trim()
  }

  const timelinePayload = timeline.value
    .map((item) => ({
      period: item.period.trim() || null,
      role: item.role.trim() || null,
      org: item.org.trim() || null,
      points: item.pointsText
        .split('\n')
        .map((line) => line.trim())
        .filter(Boolean),
      tags: item.tagsText
        .split(/[,，]/)
        .map((tag) => tag.trim())
        .filter(Boolean),
    }))
    // 时间与职位都空的那段直接丢掉，避免存一堆空卡片
    .filter((item) => item.period || item.role)

  saving.value = true
  try {
    await updateProfile({
      displayName: form.displayName.trim(),
      headline: form.headline.trim() || null,
      avatarUrl: form.avatarUrl.trim() || null,
      bioMd: form.bioMd,
      resumeMd: form.resumeMd,
      socials,
      timeline: timelinePayload,
      gallery: gallery.value,
    })
    ElMessage.success('已保存，前台刷新后生效')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="space-y-3">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white px-3 py-2 dark:border-zinc-800 dark:bg-zinc-900">
      <span class="text-sm font-medium">关于我</span>
      <span class="text-xs text-zinc-400">这些内容显示在前台「关于」页</span>
      <div class="ml-auto">
        <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </div>

    <div class="grid gap-3 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900 md:grid-cols-2">
      <div class="space-y-1">
        <label class="text-xs text-zinc-500">显示名</label>
        <el-input v-model="form.displayName" maxlength="50" />
      </div>
      <div class="space-y-1">
        <label class="text-xs text-zinc-500">一句话副标题（关于页标题下那行）</label>
        <el-input v-model="form.headline" maxlength="100" />
      </div>
      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">头像</label>
        <ImageUploader v-model="form.avatarUrl" />
      </div>
    </div>

    <!-- 图集 -->
    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <div class="mb-2 flex items-center gap-2">
        <label class="text-xs text-zinc-500">图集（关于页左上那几张照片，可拖拽排序前请自行调整顺序）</label>
        <span class="text-xs text-zinc-400">{{ gallery.length }} 张</span>
      </div>
      <ImageUploader v-model="gallery" multiple :max="9" />
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <label class="text-xs text-zinc-500">简介（Markdown，显示在简历上方）</label>
      <textarea
        v-model="form.bioMd"
        rows="5"
        class="mt-1 w-full resize-y rounded border border-zinc-200 bg-transparent p-2 font-mono text-[13px] leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
      />
    </div>

    <!-- 时间线 -->
    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <div class="mb-2 flex flex-wrap items-center gap-2">
        <label class="text-xs text-zinc-500">经历（关于页的时间线，按这里的顺序显示）</label>
        <span class="text-xs text-zinc-400">{{ timeline.length }} 段</span>
        <el-button size="small" class="ml-auto" @click="addTimeline">添加一段</el-button>
      </div>

      <p v-if="timeline.length === 0" class="py-6 text-center text-xs text-zinc-400">
        还没有经历，前台会显示为空
      </p>

      <div
        v-for="(item, index) in timeline"
        :key="index"
        class="mb-3 rounded-lg border border-zinc-200 p-3 dark:border-zinc-700"
      >
        <div class="mb-2 flex items-center gap-2">
          <span class="text-xs font-medium text-zinc-500">第 {{ index + 1 }} 段</span>
          <div class="ml-auto flex items-center gap-1">
            <el-button size="small" text :disabled="index === 0" @click="moveTimeline(index, -1)">上移</el-button>
            <el-button
              size="small"
              text
              :disabled="index === timeline.length - 1"
              @click="moveTimeline(index, 1)"
            >
              下移
            </el-button>
            <el-button size="small" text type="danger" @click="removeTimeline(index)">删除</el-button>
          </div>
        </div>

        <div class="grid gap-2 sm:grid-cols-3">
          <div class="space-y-1">
            <label class="text-[11px] text-zinc-400">时间</label>
            <el-input v-model="item.period" size="small" placeholder="2023.7 - 至今" />
          </div>
          <div class="space-y-1">
            <label class="text-[11px] text-zinc-400">职位 / 学位</label>
            <el-input v-model="item.role" size="small" placeholder="高级软件工程师" />
          </div>
          <div class="space-y-1">
            <label class="text-[11px] text-zinc-400">公司 / 学校</label>
            <el-input v-model="item.org" size="small" placeholder="BYD" />
          </div>
        </div>

        <div class="mt-2 grid gap-2 sm:grid-cols-2">
          <div class="space-y-1">
            <label class="text-[11px] text-zinc-400">要点（一行一条）</label>
            <textarea
              v-model="item.pointsText"
              rows="4"
              class="w-full resize-y rounded border border-zinc-200 bg-transparent p-2 text-xs leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
            />
          </div>
          <div class="space-y-1">
            <label class="text-[11px] text-zinc-400">标签（逗号分隔）</label>
            <textarea
              v-model="item.tagsText"
              rows="4"
              placeholder="C#/.NET, Java, Python"
              class="w-full resize-y rounded border border-zinc-200 bg-transparent p-2 text-xs leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
            />
          </div>
        </div>
      </div>
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <label class="text-xs text-zinc-500">
        简历（Markdown，暂时只存不用：关于页的结构化时间线已经能编辑，这一栏留给以后的长文本简历）
      </label>
      <textarea
        v-model="form.resumeMd"
        rows="6"
        class="mt-1 w-full resize-y rounded border border-zinc-200 bg-transparent p-2 font-mono text-[13px] leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
      />
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <div class="mb-2 flex items-center gap-2">
        <label class="text-xs text-zinc-500">联系方式（键显示成标签，值是链接或邮箱）</label>
        <el-button size="small" class="ml-auto" @click="addSocial">添加一行</el-button>
      </div>

      <div v-if="socialRows.length === 0" class="py-4 text-center text-xs text-zinc-400">
        还没有联系方式
      </div>

      <div v-for="(row, index) in socialRows" :key="index" class="mb-2 flex items-center gap-2">
        <el-input v-model="row.key" size="small" placeholder="GitHub" style="width: 160px" />
        <el-input v-model="row.value" size="small" placeholder="https://github.com/xxx" />
        <el-button size="small" type="danger" link @click="removeSocial(index)">删除</el-button>
      </div>
    </div>
  </div>
</template>
