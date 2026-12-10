import { ref, shallowRef, watch, type Ref } from 'vue'
import type { PageRequest } from '@/types/requests'
import type { PageResult } from '@/types/responses'

export function useQuery<T>(load: () => Promise<T>, immediate = true) {
  const data = shallowRef<T>()
  const loading = ref(false)
  const failed = ref(false)
  let requestNumber = 0

  async function reload() {
    const request = ++requestNumber
    loading.value = true
    failed.value = false
    try {
      const result = await load()
      if (request === requestNumber) data.value = result
    } catch {
      if (request === requestNumber) failed.value = true
    } finally {
      if (request === requestNumber) loading.value = false
    }
  }

  if (immediate) void reload()
  return { data, loading, failed, reload }
}

export function usePage<P extends PageResult<unknown>>(load: (page: Required<PageRequest>) => Promise<P>, pageSize = 10, immediate = true) {
  const page = ref(1)
  const query = useQuery(() => load({ pageNum: page.value, pageSize }), immediate)
  function search() {
    if (page.value === 1) return query.reload()
    page.value = 1
  }
  watch(page, query.reload)
  watch(query.data, (data) => {
    if (!data) return
    const lastPage = Math.max(1, Math.ceil(data.total / pageSize))
    if (page.value > lastPage) page.value = lastPage
  })
  return { ...query, page, pageSize, search }
}

export function useLocalPage<T>(rows: Ref<readonly T[]>, pageSize = 10) {
  const page = ref(1)
  const visible = shallowRef<readonly T[]>([])
  watch([rows, page], () => {
    const lastPage = Math.max(1, Math.ceil(rows.value.length / pageSize))
    if (page.value > lastPage) page.value = lastPage
    visible.value = rows.value.slice((page.value - 1) * pageSize, page.value * pageSize)
  }, { immediate: true })
  return { page, pageSize, visible }
}
