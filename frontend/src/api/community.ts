import { get, patch, post, put, remove } from '@/utils/request'
import type { AnnouncementStatus } from '@/types/enums'
import type { AnnouncementRequest, FeedbackFilter, FeedbackReplyRequest, FeedbackRequest, NotificationFilter, PageRequest } from '@/types/requests'
import type { AnnouncementVO, FeedbackVO, NotificationPageVO, PageResult } from '@/types/responses'

export const announcementsApi = {
  list: (query?: PageRequest & { status?: AnnouncementStatus }) => get<PageResult<AnnouncementVO>>('/announcements', query),
  create: (body: AnnouncementRequest) => post<AnnouncementVO>('/announcements', body),
  update: (id: number, body: AnnouncementRequest) => put<AnnouncementVO>(`/announcements/${id}`, body),
  remove: (id: number) => remove(`/announcements/${id}`),
}
export const feedbackApi = {
  list: (query?: FeedbackFilter) => get<PageResult<FeedbackVO>>('/feedbacks', query),
  create: (body: FeedbackRequest) => post<FeedbackVO>('/feedbacks', body),
  reply: (id: number, body: FeedbackReplyRequest) => post<FeedbackVO>(`/feedbacks/${id}/reply`, body),
}
export const notificationsApi = {
  list: (query?: NotificationFilter) => get<NotificationPageVO>('/notifications', query),
  read: (id: number) => patch<null>(`/notifications/${id}/read`),
  readAll: () => patch<null>('/notifications/read-all'),
}
