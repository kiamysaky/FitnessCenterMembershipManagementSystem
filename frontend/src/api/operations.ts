import { download, get, post } from '@/utils/request'
import type { CheckinFilter, CheckinRequest, ConsumeRequest, ReasonRequest, TransactionSearchRequest } from '@/types/requests'
import type { CheckinPageVO, CheckinVO, DashboardOverviewVO, PageResult, TransactionVO } from '@/types/responses'

export const dashboardApi = { overview: () => get<DashboardOverviewVO>('/dashboard/overview') }
export const checkinsApi = {
  list: (query?: CheckinFilter) => get<CheckinPageVO>('/checkins', query),
  enter: (body: CheckinRequest) => post<CheckinVO>('/checkins/in', body),
  exit: (id: number) => post<CheckinVO>(`/checkins/${id}/out`),
}
export const financeApi = {
  list: (query?: TransactionSearchRequest) => get<PageResult<TransactionVO>>('/transactions', query),
  consume: (body: ConsumeRequest) => post<TransactionVO>('/transactions/consume', body),
  refund: (id: number, body?: ReasonRequest) => post<TransactionVO>(`/transactions/${id}/refund`, body),
  exportCsv: (query: TransactionSearchRequest) => download('/exports/transactions.csv', 'transactions.csv', query),
}
