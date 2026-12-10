import { download, get, patch, post, put } from '@/utils/request'
import type { BodyMetricRequest, CreateMemberRequest, MemberSearchRequest, MemberStatusRequest, UpdateMemberRequest } from '@/types/requests'
import type { BodyMetricVO, MemberVO, PageResult } from '@/types/responses'

export const membersApi = {
  list: (query?: MemberSearchRequest) => get<PageResult<MemberVO>>('/members', query),
  get: (id: number) => get<MemberVO>(`/members/${id}`),
  create: (body: CreateMemberRequest) => post<MemberVO>('/members', body),
  update: (id: number, body: UpdateMemberRequest) => put<MemberVO>(`/members/${id}`, body),
  status: (id: number, body: MemberStatusRequest) => patch<MemberVO>(`/members/${id}/status`, body),
  metrics: (id: number) => get<BodyMetricVO[]>(`/members/${id}/body-metrics`),
  addMetric: (id: number, body: BodyMetricRequest) => post<BodyMetricVO>(`/members/${id}/body-metrics`, body),
  exportCsv: (query: MemberSearchRequest) => download('/exports/members.csv', 'members.csv', query),
}
