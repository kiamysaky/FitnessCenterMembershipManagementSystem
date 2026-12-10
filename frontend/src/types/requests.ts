import type {
  AccountStatus, AnnouncementStatus, BookingStatus, CardType, CheckinStatus, CoachStatus,
  CourseDifficulty, CourseStatus, FeedbackStatus, Gender, MemberStatus, PaymentMethod,
  PlanStatus, Role, ScheduleStatus, TrainingStatus, TransactionStatus, TransactionType,
} from './enums'

export interface PageRequest { pageNum?: number; pageSize?: number }
export interface DateRange { startDate?: string; endDate?: string }
export interface LoginRequest { account: string; password: string }
export interface RegisterRequest { username: string; password: string; realName: string; phone: string }
export interface UpdateProfileRequest { realName: string; phone: string; email?: string; avatar?: string }
export interface ChangePasswordRequest { oldPassword: string; newPassword: string }

interface MemberDetails { gender?: Gender; birthDate?: string; emergencyContact?: string; healthNote?: string }
export interface CreateMemberRequest extends RegisterRequest, MemberDetails {}
export interface UpdateMemberRequest extends MemberDetails { realName: string; phone: string; points?: number }
export interface MemberSearchRequest extends PageRequest {
  keyword?: string; realName?: string; phone?: string; memberNo?: string; status?: MemberStatus
}
export interface MemberStatusRequest { status: MemberStatus }
export interface BodyMetricRequest {
  coachId?: number; recordDate: string; heightCm: number; weightKg: number
  bodyFatRate?: number; muscleMassKg?: number; basalMetabolism?: number; remark?: string
}

export interface CardPlanFilter { cardType?: CardType; status?: PlanStatus }
export interface CardPlanRequest {
  planCode: string; planName: string; cardType: CardType; price: number; durationDays: number
  totalTimes: number; initialBalance: number; description?: string; status?: PlanStatus
}
export interface OpenCardRequest { memberId: number; planId: number; paymentMethod: PaymentMethod }
export interface RenewCardRequest { planId?: number; amount?: number; paymentMethod: PaymentMethod }
export interface ReasonRequest { reason?: string }

export interface CourseFilter { category?: string; status?: CourseStatus }
export interface CourseRequest {
  courseName: string; category: string; difficulty: CourseDifficulty; durationMinutes: number
  defaultCapacity: number; description?: string; status?: CourseStatus
}
export interface ScheduleFilter extends DateRange { courseId?: number; coachId?: number; status?: ScheduleStatus }
export interface ScheduleRequest {
  courseId: number; coachId: number; roomName: string; scheduleDate: string
  startTime: string; endTime: string; maxCapacity?: number; status?: ScheduleStatus
}
export interface BookingFilter extends PageRequest { scheduleId?: number; memberId?: number; status?: BookingStatus }
export interface BookCourseRequest { scheduleId: number; memberId?: number; allowWaitlist: boolean }
export interface BookingActionRequest { status?: BookingStatus }

export interface CoachRequest {
  userId?: number; coachNo?: string; specialty: string; certification?: string
  hourlyRate?: number; bio?: string; status?: CoachStatus; account?: RegisterRequest
}
export interface CoachWorkbenchFilter { coachId?: number; weekStart?: string; month?: string }
export interface PrivateTrainingFilter extends PageRequest, DateRange {
  memberId?: number; coachId?: number; status?: TrainingStatus
}
export interface PrivateTrainingRequest {
  memberId?: number; coachId: number; cardId?: number; trainingDate: string
  startTime: string; endTime: string; trainingGoal?: string
}
export interface TrainingCompleteRequest { coachRemark: string }
export interface TrainingRateRequest { rating: number; reviewComment?: string }

export interface CheckinFilter extends PageRequest, DateRange { memberId?: number; status?: CheckinStatus }
export interface CheckinRequest { memberId?: number; cardId?: number; keyword?: string; remark?: string }
export interface TransactionSearchRequest extends PageRequest, DateRange {
  memberId?: number; txType?: TransactionType; paymentMethod?: PaymentMethod; status?: TransactionStatus
}
export interface ConsumeRequest {
  memberId: number; cardId?: number; paymentMethod: PaymentMethod; txType?: TransactionType
  amount: number; itemDesc: string
}

export interface AnnouncementRequest { title: string; content: string; pinned: boolean; status?: AnnouncementStatus }
export interface FeedbackFilter extends PageRequest { memberId?: number; status?: FeedbackStatus }
export interface FeedbackRequest { category: string; title: string; content: string }
export interface FeedbackReplyRequest { replyContent?: string; status?: FeedbackStatus }
export interface NotificationFilter extends PageRequest { unreadOnly?: boolean }
export interface AuditLogFilter extends PageRequest, DateRange { operatorId?: number; module?: string; action?: string }
export interface AccountFilter extends PageRequest { keyword?: string; role?: Role; status?: AccountStatus }
export interface AccountStatusRequest { userId?: number; status: AccountStatus }
