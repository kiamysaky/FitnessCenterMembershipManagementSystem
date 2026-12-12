<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coursesApi } from '@/api/courses'
import { Plus, Search, Timer, User } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import OfficeRecords from './OfficeRecords.vue'
import { statusOptions } from './filters'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { courseDifficulties, courseStatuses, type CourseStatus } from '@/types/enums'
import type { CourseRequest } from '@/types/requests'
import type { CourseVO } from '@/types/responses'
import { choices, openForm, runAction } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const category = ref('')
const status = ref<CourseStatus | ''>('')
const statuses = statusOptions(courseStatuses)
const difficulties = {
  BEGINNER: { shape: 'Circle', variant: 'tonal', level: 'Ⅰ' },
  INTERMEDIATE: { shape: 'Gem', variant: 'tertiary', level: 'Ⅱ' },
  ADVANCED: { shape: 'SoftBurst', variant: 'primary', level: 'Ⅲ' },
} as const
const { data, loading, failed, reload } = useQuery(() => coursesApi.list({
  category: category.value.trim() || undefined, status: status.value || undefined,
}))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
function search() {
  page.value = 1
  void reload()
}
watch(status, search)

function courseFields(row: CourseVO): CourseRequest {
  const { courseName, category, difficulty, durationMinutes, defaultCapacity, description, status } = row
  return { courseName, category, difficulty, durationMinutes, defaultCapacity, description: description ?? '', status }
}
function edit(row?: CourseVO) {
  openForm<CourseRequest>({
    title: row ? '编辑课程' : '新建团课',
    initial: row ? courseFields(row) : { difficulty: 'BEGINNER', durationMinutes: 60, defaultCapacity: 15, status: 'ACTIVE' },
    fields: [
      { name: 'courseName', label: '课程名称', required: true, maxLength: 80 },
      { name: 'category', label: '课程分类', required: true, maxLength: 50 },
      { name: 'difficulty', label: '难度', type: 'select', required: true, options: choices(courseDifficulties) },
      { name: 'durationMinutes', label: '时长（分钟）', type: 'number', min: 1, precision: 0, required: true },
      { name: 'defaultCapacity', label: '默认容量', type: 'number', min: 1, precision: 0, required: true },
      { name: 'status', label: '状态', type: 'select', required: true, options: choices(courseStatuses) },
      { name: 'description', label: '课程简介', type: 'textarea', maxLength: 500 },
    ],
    confirm: body => row?.status === 'ACTIVE' && body.status === 'INACTIVE'
      ? '确认停用「' + row.courseName + '」？停用后不可新建排课。' : '',
    async submit(body) {
      if (row) await coursesApi.update(row.id, body)
      else await coursesApi.create(body)
      await reload()
    },
  })
}
function disable(row: CourseVO) {
  void runAction(async () => {
    await coursesApi.update(row.id, { ...courseFields(row), status: 'INACTIVE' })
    await reload()
  }, { confirm: '确认停用「' + row.courseName + '」？停用后不可新建排课。', success: '课程已停用' })
}
function remove(row: CourseVO) {
  void runAction(async () => { await coursesApi.remove(row.id); await reload() }, {
    confirm: '确认删除「' + row.courseName + '」？无排课记录的课程将永久删除，有排课记录的课程仅停用。',
    success: '已处理删除请求，有排课记录的课程保留为停用状态',
  })
}
</script>
<template>
  <PageHeading title="团课库" eyebrow="Group classes" description="设置课程难度、时长和每场默认人数。">
    <template #actions><el-button :icon="Plus" type="primary" @click="edit()">新建团课</el-button></template>
  </PageHeading>
  <section class="section-card office-panel">
    <form class="toolbar" @submit.prevent="search">
      <M3ConnectedGroup v-model="status" aria-label="课程状态" :options="statuses" />
      <el-input v-model="category" placeholder="输入课程分类" aria-label="课程分类" maxlength="50" clearable @clear="search" />
      <el-button native-type="submit" :icon="Search" :loading="loading">查询</el-button>
    </form>
    <OfficeRecords :loading="loading" :failed="failed" :empty="!rows.length" empty-text="暂无匹配课程" @retry="reload">
      <div class="office-grid">
        <article v-for="row in visible" :key="row.id" class="office-tile">
          <header class="split">
            <div class="office-label">
              <M3ShapeBadge :shape="difficulties[row.difficulty].shape" :variant="difficulties[row.difficulty].variant" :size="46" aria-hidden="true">
                {{ difficulties[row.difficulty].level }}
              </M3ShapeBadge>
              <strong>{{ courseDifficulties[row.difficulty] }}</strong>
            </div>
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ courseStatuses[row.status] }}</el-tag>
          </header>
          <div>
            <button type="button" class="category" :aria-label="'筛选分类 ' + row.category" @click="category = row.category; search()">{{ row.category }}</button>
            <h2>{{ row.courseName }}</h2>
          </div>
          <div class="office-chips">
            <span class="office-label"><Timer />{{ row.durationMinutes }} 分钟</span>
            <span class="office-label"><User />默认 {{ row.defaultCapacity }} 人</span>
          </div>
          <p v-if="row.description">{{ row.description }}</p>
          <footer class="page-actions">
            <el-button text type="primary" @click="edit(row)">编辑</el-button>
            <el-button v-if="row.status === 'ACTIVE'" text type="warning" @click="disable(row)">停用</el-button>
            <el-button text type="danger" @click="remove(row)">删除</el-button>
          </footer>
        </article>
      </div>
    </OfficeRecords>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
</template>
<style scoped>
.category {
  padding: 0 8px;
  max-width: 100%;
  margin-inline-start: -8px;
  min-height: var(--control-height);
  text-align: left;
  overflow-wrap: anywhere;
  cursor: pointer;
  background: transparent;
  color: var(--md-sys-color-primary);
  border: 0;
  border-radius: 14px;
  font: var(--md-sys-typescale-label-large-emphasized);
  transition: background-color var(--effects-fast), transform var(--spatial-fast);
}
.category:hover { background: var(--md-sys-color-primary-container); color: var(--md-sys-color-on-primary-container) }
.category:active { transform: scale(.96) }
.office-chips svg { width: 16px; height: 16px }
</style>
