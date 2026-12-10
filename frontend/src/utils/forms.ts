import { computed, reactive, shallowRef, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

export interface Option { label: string; value: string | number }
export interface Field {
  name: string
  label: string
  type?: 'text' | 'textarea' | 'password' | 'number' | 'select' | 'date' | 'time' | 'switch' | 'rating' | 'member'
  activeOnly?: boolean
  required?: boolean
  options?: readonly Option[]
  placeholder?: string
  min?: number
  max?: number
  precision?: number
  pattern?: RegExp
  patternMessage?: string
  minLength?: number
  maxLength?: number
  earliest?: string
  latest?: string
  span?: boolean
  clearable?: boolean
}

export type Fields<T> = (Field & { name: Extract<keyof T, string> })[]

export const choices = (labels: Record<string, string>): Option[] =>
  Object.entries(labels).map(([value, label]) => ({ value, label }))

export const phoneRule = { pattern: /^\d{11}$/, patternMessage: '请输入 11 位手机号' }
export const usernameRule = { pattern: /^(?!\d{11}$)[A-Za-z0-9_]{3,32}$/, patternMessage: '请输入 3 至 32 位字母、数字或下划线，避免使用手机号' }
export const passwordRule = { minLength: 6, maxLength: 72 }
export const amountRule = { min: 0.01, max: 99999999.99, precision: 2 }
export const idRule = { type: 'number', min: 1, precision: 0 } as const

export function fieldErrors(model: object, fields: readonly Field[]): Record<string, string> {
  const values = model as Record<string, unknown>
  const errors: Record<string, string> = {}
  for (const field of fields) {
    const raw = values[field.name]
    const value = typeof raw === 'string' && field.type !== 'password' ? raw.trim() : raw
    if (value == null || value === '' || (field.type === 'rating' && value === 0)) {
      if (field.required) errors[field.name] = '请填写' + field.label
      continue
    }
    if (typeof value === 'string') {
      if (field.pattern && !field.pattern.test(value)) errors[field.name] = field.patternMessage || '格式不正确'
      else if (field.minLength && value.length < field.minLength) errors[field.name] = '至少输入 ' + field.minLength + ' 个字符'
      else if (field.earliest && value < field.earliest) errors[field.name] = '日期不得早于 ' + field.earliest
      else if (field.latest && value > field.latest) errors[field.name] = '日期不得晚于 ' + field.latest
    }
    if (typeof value === 'number' && ((field.min != null && value < field.min) || (field.max != null && value > field.max))) {
      errors[field.name] = '请输入允许范围内的数值'
    }
  }
  return errors
}

interface FormOptions<T extends object> {
  title: string
  initial: Partial<T>
  fields: Fields<T> | ((values: Partial<T>) => Fields<T>)
  submit: (body: T) => Promise<unknown>
  validate?: (body: T) => string | undefined
  confirm?: string | ((body: T) => string)
  success?: string
  submitLabel?: string
}

interface ActiveForm {
  title: string
  model: Record<string, unknown>
  fields: readonly Field[]
  submit: () => Promise<void>
  errors: Record<string, string>
  submitLabel: string
}

export const activeForm = shallowRef<ActiveForm>()
export const formBusy = ref(false)

export async function confirmAction(message: string, title = '请确认操作') {
  try {
    await ElMessageBox.confirm(message, title, {
      type: 'warning', confirmButtonText: '确认', cancelButtonText: '返回',
      closeOnClickModal: false,
    })
    return true
  } catch {
    return false
  }
}

export function openForm<T extends object>(options: FormOptions<T>) {
  if (formBusy.value) return
  const model = reactive({ ...options.initial }) as Partial<T>
  const fields = computed(() => typeof options.fields === 'function' ? options.fields(model) : options.fields)
  const errors = ref<Record<string, string>>({})
  activeForm.value = {
    title: options.title,
    model: model as Record<string, unknown>,
    get fields() { return fields.value },
    get errors() { return errors.value },
    submitLabel: options.submitLabel || '保存',
    async submit() {
      if (formBusy.value) return
      errors.value = fieldErrors(model, fields.value)
      if (Object.keys(errors.value).length) return
      const body = { ...model } as T
      const payload = body as Record<string, unknown>
      for (const field of fields.value) {
        const value = payload[field.name]
        if (typeof value === 'string' && field.type !== 'password') payload[field.name] = value.trim()
      }
      const message = options.validate?.(body)
      if (message) {
        ElMessage.warning(message)
        return
      }
      formBusy.value = true
      try {
        const confirmation = typeof options.confirm === 'function' ? options.confirm(body) : options.confirm
        if (confirmation && !(await confirmAction(confirmation))) return
        await options.submit(body)
        activeForm.value = undefined
        ElMessage.success(options.success || '操作成功')
      } catch {
        // 请求拦截器已展示业务错误，保留用户输入。
      } finally {
        formBusy.value = false
      }
    },
  }
}

let actionPending = false

export async function runAction(task: () => Promise<unknown>, options: { confirm?: string; success?: string } = {}) {
  if (actionPending) return
  actionPending = true
  try {
    if (options.confirm && !(await confirmAction(options.confirm))) return
    await task()
    if (options.success) ElMessage.success(options.success)
  } catch {
    // 请求拦截器已展示业务错误。
  } finally {
    actionPending = false
  }
}

export const registerFields: Fields<import('@/types/requests').RegisterRequest> = [
  { name: 'username', label: '用户名', required: true, maxLength: 32, ...usernameRule },
  { name: 'password', label: '密码', type: 'password', required: true, ...passwordRule },
  { name: 'realName', label: '姓名', required: true, maxLength: 50 },
  { name: 'phone', label: '手机号', required: true, maxLength: 11, ...phoneRule },
]
