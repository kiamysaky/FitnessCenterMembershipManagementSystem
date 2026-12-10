import { download, get, patch } from '@/utils/request'
import type { AccountFilter, AccountStatusRequest, AuditLogFilter } from '@/types/requests'
import type { AccountVO, AuditLogVO, PageResult } from '@/types/responses'

export const systemApi = {
  accounts: (query?: AccountFilter) => get<PageResult<AccountVO>>('/system/users', query),
  status: (id: number, body: AccountStatusRequest) => patch<AccountVO>(`/system/users/${id}`, body),
  audits: (query?: AuditLogFilter) => get<PageResult<AuditLogVO>>('/system/audit-logs', query),
  backup: () => download('/system/backup/sql', 'fitness_center_backup.sql'),
}
