import type {
  Role,
  AccountStatus,
  AnnouncementStatus,
  BookingStatus,
  CardAlertType,
  CardStatus,
  CardType,
  CheckinStatus,
  CoachStatus,
  CourseDifficulty,
  CourseStatus,
  EquipmentStatus,
  FeedbackStatus,
  Gender,
  MemberStatus,
  PaymentMethod,
  PlanStatus,
  ScheduleStatus,
  StoreStatus,
  TrainingStatus,
  TransactionStatus,
  TransactionType,
} from './enums'

export interface ApiResult<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
}

export interface AccountVO {
  id: number
  username: string
  realName: string
  phone: string | null
  role: Role
  status: AccountStatus
  createdAt: string
  updatedAt: string
}

export interface AnnouncementVO {
  id: number
  title: string
  content: string
  pinned: boolean
  status: AnnouncementStatus
  authorId: number
  publishedAt: string | null
  updatedAt: string
}

export interface AuditLogVO {
  id: number
  operatorId: number | null
  operatorName: string | null
  module: string
  action: string
  detail: string | null
  createdAt: string
}

export interface BodyMetricVO {
  id: number
  memberId: number
  coachId: number | null
  recordDate: string
  heightCm: number
  weightKg: number
  bmi: number
  bodyFatRate: number | null
  muscleMassKg: number | null
  basalMetabolism: number | null
  remark: string | null
  createdAt: string
}

export interface CardAlertVO {
  cardId: number
  cardNo: string
  memberId: number
  cardType: CardType
  endDate: string | null
  remainingDays: number | null
  remainingTimes: number
  balance: number
  alertTypes: CardAlertType[]
}

export interface CardPlanVO {
  id: number
  planCode: string
  planName: string
  cardType: CardType
  price: number
  durationDays: number
  totalTimes: number
  initialBalance: number
  description: string | null
  status: PlanStatus
  createdAt: string
  updatedAt: string
}

export interface CardTypeShareVO {
  name: string
  value: number
  revenue: number
}

export interface CheckinPageVO {
  records: CheckinVO[]
  total: number
  pageNum: number
  pageSize: number
  activeInGymCount: number
}

export interface CheckinVO {
  id: number
  memberId: number
  cardId: number
  checkInTime: string
  checkOutTime: string | null
  durationMinutes: number | null
  status: CheckinStatus
  operatorId: number
  remark: string | null
  activeInGymCount: number | null
  remainingTimes: number | null
  remainingDays: number | null
}

export interface CoachRankVO {
  name: string
  value: number
  completedLessons: number
}

export interface CoachVO {
  id: number
  userId: number
  coachNo: string
  specialty: string
  certification: string | null
  hourlyRate: number
  bio: string | null
  avgRating: number
  status: CoachStatus
  createdAt: string
  updatedAt: string
  realName: string | null
}

export interface CourseBookingVO {
  id: number
  scheduleId: number
  memberId: number
  status: BookingStatus
  bookedAt: string
  checkedInAt: string | null
  cancelReason: string | null
  updatedAt: string
  bookedCount: number
}

export interface CourseScheduleVO {
  id: number
  courseId: number
  coachId: number
  roomName: string
  scheduleDate: string
  startTime: string
  endTime: string
  maxCapacity: number
  bookedCount: number
  status: ScheduleStatus
  createdAt: string
  updatedAt: string
  courseName: string
  coachName: string | null
  checkedInCount: number
  noShowCount: number
  attendanceRate: number
}

export interface CourseVO {
  id: number
  courseName: string
  category: string
  difficulty: CourseDifficulty
  durationMinutes: number
  defaultCapacity: number
  description: string | null
  status: CourseStatus
  createdAt: string
  updatedAt: string
}

export interface DashboardKpiVO {
  totalMembers: number
  newMembersThisMonth: number
  revenueThisMonth: number
  activeInGymCount: number
  expiringCards: number
}

export interface DashboardOverviewVO {
  kpi: DashboardKpiVO
  revenueTrend: DashboardTrendVO
  newMemberTrend: DashboardTrendVO
  dailyRevenueTrend: DashboardTrendVO
  dailyNewMemberTrend: DashboardTrendVO
  cardTypeDistribution: CardTypeShareVO[]
  popularCourses: DashboardPointVO[]
  coachRanking: CoachRankVO[]
}

export interface DashboardPointVO {
  name: string
  value: number
}

export interface DashboardTrendVO {
  labels: string[]
  data: number[]
}

export interface EquipmentVO {
  id: number
  storeId: number
  equipmentCode: string
  equipmentName: string
  zoneName: string
  status: EquipmentStatus
  remark: string | null
  updatedAt: string
}

export interface FeedbackVO {
  id: number
  memberId: number
  category: string
  title: string
  content: string
  status: FeedbackStatus
  replyContent: string | null
  repliedBy: number | null
  repliedAt: string | null
  createdAt: string
}

export interface LoginVO {
  token: string
  user: UserVO
}

export interface MemberCardVO {
  id: number
  cardNo: string
  memberId: number
  planId: number
  planName: string | null
  cardType: CardType
  startDate: string
  endDate: string | null
  totalTimes: number
  remainingTimes: number
  balance: number
  status: CardStatus
  frozenAt: string | null
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface MemberVO {
  id: number
  userId: number
  memberNo: string
  username: string
  realName: string
  phone: string
  email: string | null
  gender: Gender
  birthDate: string | null
  emergencyContact: string | null
  healthNote: string | null
  levelName: string
  points: number
  status: MemberStatus
  createdAt: string
  updatedAt: string
}

export interface NotificationPageVO {
  records: NotificationVO[]
  total: number
  pageNum: number
  pageSize: number
  unreadCount: number
}

export interface NotificationVO {
  id: number
  userId: number
  title: string
  content: string
  bizType: string
  isRead: boolean
  createdAt: string
}

export interface PrivateTrainingVO {
  id: number
  memberId: number
  coachId: number
  cardId: number
  trainingDate: string
  startTime: string
  endTime: string
  status: TrainingStatus
  trainingGoal: string | null
  coachRemark: string | null
  rating: number | null
  reviewComment: string | null
  createdAt: string
  updatedAt: string
}

export interface StoreVO {
  id: number
  storeCode: string
  storeName: string
  address: string
  businessHours: string
  phone: string | null
  maxCapacity: number
  description: string | null
  status: StoreStatus
  currentInGymCount: number
  totalEquipments: number
  availableEquipments: number
  inUseEquipments: number
  maintenanceEquipments: number
  occupancyRate: number
}

export interface StoreEquipmentOverviewVO {
  store: StoreVO
  equipments: EquipmentVO[]
}

export interface TransactionVO {
  id: number
  txNo: string
  memberId: number
  cardId: number | null
  txType: TransactionType
  amount: number
  paymentMethod: PaymentMethod
  status: TransactionStatus
  refTxId: number | null
  itemDesc: string | null
  operatorId: number | null
  createdAt: string
}

export interface UserVO {
  id: number
  username: string
  realName: string
  phone: string | null
  email: string | null
  avatar: string | null
  role: Role
  memberId: number | null
  coachId: number | null
  memberNo: string | null
}
