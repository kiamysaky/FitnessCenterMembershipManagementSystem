/** 让连接按钮组的“全部”保持空值，提交时由各查询转换为可选参数。 */
export function statusOptions<T extends string>(labels: Record<T, string>, all = '全部') {
  return [
    { value: '' as const, label: all },
    ...Object.keys(labels).map(key => ({ value: key as T, label: labels[key as T] })),
  ]
}

export const views = [{ value: 'grid', label: '卡片' }, { value: 'table', label: '列表' }] as const
