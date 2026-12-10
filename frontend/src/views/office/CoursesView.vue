<script setup lang="ts">
import { computed, ref } from 'vue'
import { coursesApi } from '@/api/courses'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { courseDifficulties, courseStatuses, type CourseStatus } from '@/types/enums'
import type { CourseRequest } from '@/types/requests'
import type { CourseVO } from '@/types/responses'
import { choices, openForm, runAction } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const category = ref('')
const status = ref<CourseStatus>()
const { data, loading, failed, reload } = useQuery(() => coursesApi.list({
  category: category.value.trim() || undefined, status: status.value || undefined,
}))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
const columns: Column<CourseVO>[] = [
  { key: 'courseName', label: '课程名称', width: 132 }, { key: 'category', label: '分类' },
  { key: 'difficulty', label: '难度', format: row => courseDifficulties[row.difficulty] },
  { key: 'durationMinutes', label: '时长（分钟）' }, { key: 'defaultCapacity', label: '默认容量' },
  { key: 'status', label: '状态', tags: courseStatuses }, { key: 'description', label: '课程简介', width: 140 },
]
function edit(row?: CourseVO) {
  openForm<CourseRequest>({
    title: row ? '编辑课程' : '新建团课',
    initial: row ? {
      courseName: row.courseName, category: row.category, difficulty: row.difficulty, durationMinutes: row.durationMinutes,
      defaultCapacity: row.defaultCapacity, description: row.description ?? '', status: row.status,
    } : { difficulty: 'BEGINNER', durationMinutes: 60, defaultCapacity: 15, status: 'ACTIVE' },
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
  void runAction(async () => { await coursesApi.remove(row.id); await reload() }, {
    confirm: '确认停用「' + row.courseName + '」？停用后不可新建排课。', success: '课程已停用',
  })
}
</script>
<template>
  <PageHeading title="团课库" description="维护团课分类、难度、时长与默认容量。">
    <template #actions><el-button type="primary" @click="edit()">新建团课</el-button></template>
  </PageHeading>
  <section class="section-card">
    <form class="toolbar" @submit.prevent="reload">
      <el-input v-model="category" placeholder="课程分类" aria-label="课程分类" maxlength="50" clearable />
      <el-select v-model="status" placeholder="全部状态" aria-label="课程状态" clearable>
        <el-option v-for="item in choices(courseStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="visible" :columns="columns" :loading="loading" :failed="failed">
      <template #actions="{ row }">
        <el-button text type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="row.status === 'ACTIVE'" text type="danger" @click="disable(row)">停用</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
</template>
