import { get, post, put } from '@/utils/request'
import type { CoachStatus } from '@/types/enums'
import type { CoachRequest, PrivateTrainingFilter, PrivateTrainingRequest, TrainingCompleteRequest } from '@/types/requests'
import type { CoachVO, PageResult, PrivateTrainingVO } from '@/types/responses'

export const coachesApi = {
  list: (status?: CoachStatus) => get<CoachVO[]>('/coaches', { status }),
  create: (body: CoachRequest) => post<CoachVO>('/coaches', body),
  update: (id: number, body: CoachRequest) => put<CoachVO>(`/coaches/${id}`, body),
}
export const trainingsApi = {
  list: (query?: PrivateTrainingFilter) => get<PageResult<PrivateTrainingVO>>('/private-trainings', query),
  create: (body: PrivateTrainingRequest) => post<PrivateTrainingVO>('/private-trainings', body),
  confirm: (id: number) => post<PrivateTrainingVO>(`/private-trainings/${id}/confirm`),
  complete: (id: number, body: TrainingCompleteRequest) => post<PrivateTrainingVO>(`/private-trainings/${id}/complete`, body),
  cancel: (id: number) => post<PrivateTrainingVO>(`/private-trainings/${id}/cancel`),
}
