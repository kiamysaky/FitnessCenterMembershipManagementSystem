<script setup lang="ts">
import type { Field } from '@/utils/forms'
import M3ShapeBadge from './m3/M3ShapeBadge.vue'
import MemberPicker from './MemberPicker.vue'

const props = defineProps<{
  model: Record<string, unknown>
  fields: readonly Field[]
  errors?: Record<string, string>
}>()

function update(field: Field, value: unknown) {
  props.model[field.name] = value ?? undefined
  if (props.errors) delete props.errors[field.name]
}
</script>

<template>
  <div class="field-grid">
    <el-form-item v-for="field in fields" :key="field.name" :label="field.label"
      :required="field.required" :error="errors?.[field.name]" :prop="field.name"
      :class="{ 'field-wide': field.span || field.type === 'textarea' }">
      <MemberPicker v-if="field.type === 'member'" :model-value="model[field.name] as number | undefined"
        :active-only="field.activeOnly" :placeholder="field.placeholder" @update:model-value="update(field, $event)" />
      <el-select v-else-if="field.type === 'select'" :model-value="model[field.name] as string | number | undefined"
        :placeholder="field.placeholder || '请选择'" :clearable="field.clearable ?? !field.required"
        filterable @update:model-value="update(field, $event === '' ? undefined : $event)">
        <el-option v-for="option in field.options" :key="option.value" v-bind="option" />
      </el-select>
      <el-input-number v-else-if="field.type === 'number'" :model-value="model[field.name] as number | undefined"
        :min="field.min" :max="field.max" :precision="field.precision" :step="10 ** -(field.precision ?? 0)" :placeholder="field.placeholder"
        :controls="false" @update:model-value="update(field, $event)" />
      <el-switch v-else-if="field.type === 'switch'" :model-value="Boolean(model[field.name])"
        @update:model-value="update(field, $event)" />
      <div v-else-if="field.type === 'rating'" class="rating">
        <el-rate :model-value="Number(model[field.name] ?? 0)" :aria-label="field.label"
          @update:model-value="update(field, $event)" />
        <M3ShapeBadge v-if="model[field.name]" :shape="Number(model[field.name]) === 5 ? 'Sunny' : 'Cookie12Sided'"
          variant="warning" :size="40">{{ model[field.name] }}</M3ShapeBadge>
      </div>
      <input v-else-if="field.type === 'date' || field.type === 'time'" :type="field.type" class="native-date field-date"
        :aria-label="field.label" :value="model[field.name] ?? ''" :min="field.earliest" :max="field.latest"
        @input="update(field, ($event.target as HTMLInputElement).value || undefined)" />
      <el-input v-else :model-value="String(model[field.name] ?? '')" :type="field.type || 'text'"
        :maxlength="field.maxLength" :minlength="field.minLength" :show-password="field.type === 'password'"
        :show-word-limit="field.type === 'textarea' && !!field.maxLength" :rows="4" :min="field.earliest" :max="field.latest" :placeholder="field.placeholder"
        @update:model-value="update(field, $event)" />
    </el-form-item>
  </div>
</template>
<style scoped>
.field-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); column-gap: 16px }
.field-wide { grid-column: 1 / -1 }
.el-select, .el-input-number, .field-date { width: 100% }
.rating { display: flex; align-items: center; gap: 10px; flex-wrap: wrap }
@media (max-width: 640px) { .field-grid { grid-template-columns: minmax(0, 1fr) } }
</style>
