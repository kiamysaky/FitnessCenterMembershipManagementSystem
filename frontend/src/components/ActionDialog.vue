<script setup lang="ts">
import FieldEditor from './FieldEditor.vue'
import { activeForm, formBusy } from '@/utils/forms'

function close() {
  if (!formBusy.value) activeForm.value = undefined
}
</script>

<template>
  <el-dialog :model-value="Boolean(activeForm)" :title="activeForm?.title" width="min(620px, 94vw)"
    :close-on-click-modal="false" :close-on-press-escape="!formBusy" :show-close="!formBusy"
    destroy-on-close @update:model-value="!$event && close()">
    <el-form v-if="activeForm" label-position="top" @submit.prevent="activeForm.submit()">
      <FieldEditor :model="activeForm.model" :fields="activeForm.fields" :errors="activeForm.errors" />
      <div class="dialog-actions">
        <el-button :disabled="formBusy" @click="close">返回</el-button>
        <el-button type="primary" native-type="submit" :loading="formBusy">{{ activeForm.submitLabel }}</el-button>
      </div>
    </el-form>
  </el-dialog>
</template>
