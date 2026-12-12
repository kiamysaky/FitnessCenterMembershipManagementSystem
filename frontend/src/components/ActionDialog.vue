<script setup lang="ts">
import { EditPen } from '@element-plus/icons-vue'
import M3ShapeBadge from './m3/M3ShapeBadge.vue'
import FieldEditor from './FieldEditor.vue'
import { activeForm, formBusy } from '@/utils/forms'

function close() {
  if (!formBusy.value) activeForm.value = undefined
}
</script>

<template>
  <el-dialog class="action-dialog" align-center :model-value="Boolean(activeForm)" :title="activeForm?.title" width="min(620px, 94vw)"
    :close-on-click-modal="false" :close-on-press-escape="!formBusy" :show-close="!formBusy"
    destroy-on-close @update:model-value="!$event && close()">
    <template #header="{ titleId }">
      <header>
        <M3ShapeBadge shape="Cookie6Sided" :size="44" aria-hidden="true"><EditPen /></M3ShapeBadge>
        <h2 :id="titleId">{{ activeForm?.title }}</h2>
      </header>
    </template>
    <el-form v-if="activeForm" :model="activeForm.model" label-position="top" @submit.prevent="activeForm.submit()">
      <FieldEditor :model="activeForm.model" :fields="activeForm.fields" :errors="activeForm.errors" />
      <div class="dialog-actions">
        <el-button :disabled="formBusy" @click="close">返回</el-button>
        <el-button type="primary" native-type="submit" :loading="formBusy">{{ activeForm.submitLabel }}</el-button>
      </div>
    </el-form>
  </el-dialog>
</template>
<style scoped>
header { display: flex; align-items: center; gap: 12px }
h2 { font: var(--md-sys-typescale-title-large-emphasized) }
</style>
