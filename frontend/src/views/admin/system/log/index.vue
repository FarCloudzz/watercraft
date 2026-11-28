<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getLoginLogs, getOperLogs, type LoginLogRow, type OperLogRow } from '@/api/system'
import { BizError } from '@/api/http'

/**
 * 日志。
 *
 * 两个页签：登录日志（有写入方，能看到真实记录）与操作日志
 * （表结构在，但还没接 AOP 记录，所以暂时是空的——不编造数据）。
 */
const tab = ref<'login' | 'oper'>('login')

const loginRows = ref<LoginLogRow[]>([])
const loginTotal = ref(0)
const loginLoading = ref(false)
const loginQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  username: '',
  success: undefined as boolean | undefined,
})

const operRows = ref<OperLogRow[]>([])
const operTotal = ref(0)
const operLoading = ref(false)
const operQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  username: '',
  module: '',
})

async function loadLogin() {
  loginLoading.value = true
  try {
    const result = await getLoginLogs({
      pageNum: loginQuery.pageNum,
      pageSize: loginQuery.pageSize,
      username: loginQuery.username.trim() || undefined,
      success: loginQuery.success,
    })
    loginRows.value = result.list
    loginTotal.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loginLoading.value = false
  }
}

async function loadOper() {
  operLoading.value = true
  try {
    const result = await getOperLogs({
      pageNum: operQuery.pageNum,
      pageSize: operQuery.pageSize,
      username: operQuery.username.trim() || undefined,
      module: operQuery.module.trim() || undefined,
    })
    operRows.value = result.list
    operTotal.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    operLoading.value = false
  }
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-'
}

onMounted(loadLogin)
</script>

<template>
  <div class="space-y-3">
    <el-tabs v-model="tab" @tab-change="tab === 'login' ? loadLogin() : loadOper()">
      <!-- 登录日志 -->
      <el-tab-pane label="登录日志" name="login">
        <div class="mb-3 flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
          <el-input
            v-model="loginQuery.username"
            placeholder="用户名"
            clearable
            size="small"
            style="width: 160px"
            @keyup.enter="loginQuery.pageNum = 1; loadLogin()"
            @clear="loginQuery.pageNum = 1; loadLogin()"
          />
          <el-select
            v-model="loginQuery.success"
            placeholder="全部结果"
            clearable
            size="small"
            style="width: 130px"
            @change="loginQuery.pageNum = 1; loadLogin()"
          >
            <el-option label="成功" :value="true" />
            <el-option label="失败" :value="false" />
          </el-select>
          <el-button size="small" type="primary" @click="loginQuery.pageNum = 1; loadLogin()">搜索</el-button>
          <span class="ml-auto text-xs text-zinc-400">共 {{ loginTotal }} 条</span>
        </div>

        <el-table v-loading="loginLoading" :data="loginRows" border stripe size="small" class="w-full">
          <el-table-column prop="username" label="用户" width="140" />
          <el-table-column label="结果" width="90" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.success ? 'success' : 'danger'" effect="light">
                {{ row.success ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="ip" label="IP" width="140" />
          <el-table-column label="说明" min-width="180">
            <template #default="{ row }">
              <span class="text-xs text-zinc-500">{{ row.message ?? '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="170" align="center">
            <template #default="{ row }">
              <span class="text-xs text-zinc-500">{{ formatTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
        </el-table>

        <div class="mt-3 flex justify-end">
          <el-pagination
            v-model:current-page="loginQuery.pageNum"
            v-model:page-size="loginQuery.pageSize"
            :total="loginTotal"
            :page-sizes="[20, 50, 100]"
            layout="total, sizes, prev, pager, next"
            background
            size="small"
            @current-change="loadLogin"
            @size-change="loadLogin"
          />
        </div>
      </el-tab-pane>

      <!-- 操作日志 -->
      <el-tab-pane label="操作日志" name="oper">
        <div class="mb-3 flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
          <el-input
            v-model="operQuery.username"
            placeholder="用户名"
            clearable
            size="small"
            style="width: 160px"
            @keyup.enter="operQuery.pageNum = 1; loadOper()"
          />
          <el-input
            v-model="operQuery.module"
            placeholder="模块"
            clearable
            size="small"
            style="width: 160px"
            @keyup.enter="operQuery.pageNum = 1; loadOper()"
          />
          <el-button size="small" type="primary" @click="operQuery.pageNum = 1; loadOper()">搜索</el-button>
          <span class="ml-auto text-xs text-zinc-400">共 {{ operTotal }} 条</span>
        </div>

        <el-table v-loading="operLoading" :data="operRows" border stripe size="small" class="w-full">
          <el-table-column prop="username" label="用户" width="120" />
          <el-table-column prop="module" label="模块" width="120" />
          <el-table-column prop="action" label="动作" width="120" />
          <el-table-column prop="method" label="方法" width="90" align="center" />
          <el-table-column prop="uri" label="接口" min-width="220" />
          <el-table-column prop="costMs" label="耗时(ms)" width="100" align="center" />
          <el-table-column label="结果" width="80" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.success ? 'success' : 'danger'" effect="light">
                {{ row.success ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="170" align="center">
            <template #default="{ row }">
              <span class="text-xs text-zinc-500">{{ formatTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
        </el-table>

        <el-empty
          v-if="!operLoading && operRows.length === 0"
          description="还没有操作日志：表结构已就绪，写入端（AOP 记录）尚未接上"
          :image-size="80"
        />

        <div v-if="operRows.length > 0" class="mt-3 flex justify-end">
          <el-pagination
            v-model:current-page="operQuery.pageNum"
            v-model:page-size="operQuery.pageSize"
            :total="operTotal"
            :page-sizes="[20, 50, 100]"
            layout="total, sizes, prev, pager, next"
            background
            size="small"
            @current-change="loadOper"
            @size-change="loadOper"
          />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>
