import { get, post, put, remove } from '@/utils/request'
import type { CardPlanFilter, CardPlanRequest, OpenCardRequest, ReasonRequest, RenewCardRequest } from '@/types/requests'
import type { CardAlertVO, CardPlanVO, MemberCardVO } from '@/types/responses'

export const plansApi = {
  list: (query?: CardPlanFilter) => get<CardPlanVO[]>('/card-plans', query),
  get: (id: number) => get<CardPlanVO>(`/card-plans/${id}`),
  create: (body: CardPlanRequest) => post<CardPlanVO>('/card-plans', body),
  update: (id: number, body: CardPlanRequest) => put<CardPlanVO>(`/card-plans/${id}`, body),
  remove: (id: number) => remove(`/card-plans/${id}`),
}

export const cardsApi = {
  list: (memberId?: number) => get<MemberCardVO[]>('/member-cards', { memberId }),
  alerts: (memberId?: number) => get<CardAlertVO[]>('/member-cards/alerts', { memberId }),
  open: (body: OpenCardRequest) => post<MemberCardVO>('/member-cards/open', body),
  renew: (id: number, body: RenewCardRequest) => post<MemberCardVO>(`/member-cards/${id}/renew`, body),
  freeze: (id: number, body?: ReasonRequest) => post<MemberCardVO>(`/member-cards/${id}/freeze`, body),
  unfreeze: (id: number) => post<MemberCardVO>(`/member-cards/${id}/unfreeze`),
  reportLoss: (id: number, body?: ReasonRequest) => post<MemberCardVO>(`/member-cards/${id}/report-loss`, body),
}
