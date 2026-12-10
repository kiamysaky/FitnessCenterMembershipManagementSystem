import { get, post, put, remove } from '@/utils/request'
import type { BookingActionRequest, BookingFilter, BookCourseRequest, CourseFilter, CourseRequest, ReasonRequest, ScheduleFilter, ScheduleRequest } from '@/types/requests'
import type { CourseBookingVO, CourseScheduleVO, CourseVO, PageResult } from '@/types/responses'

export const coursesApi = {
  list: (query?: CourseFilter) => get<CourseVO[]>('/courses', query),
  create: (body: CourseRequest) => post<CourseVO>('/courses', body),
  update: (id: number, body: CourseRequest) => put<CourseVO>(`/courses/${id}`, body),
  remove: (id: number) => remove(`/courses/${id}`),
}
export const schedulesApi = {
  list: (query?: ScheduleFilter) => get<CourseScheduleVO[]>('/schedules', query),
  create: (body: ScheduleRequest) => post<CourseScheduleVO>('/schedules', body),
  update: (id: number, body: ScheduleRequest) => put<CourseScheduleVO>(`/schedules/${id}`, body),
  cancel: (id: number) => remove(`/schedules/${id}`),
}
export const bookingsApi = {
  list: (query?: BookingFilter) => get<PageResult<CourseBookingVO>>('/course-bookings', query),
  book: (body: BookCourseRequest) => post<CourseBookingVO>('/course-bookings', body),
  cancel: (id: number, body?: ReasonRequest) => post<CourseBookingVO>(`/course-bookings/${id}/cancel`, body),
  checkin: (id: number, body?: BookingActionRequest) => post<CourseBookingVO>(`/course-bookings/${id}/checkin`, body),
}
