export const APP_NAME = 'StaySphere'
export const HOTEL_NAME = 'StaySphere Residency, Ooty'
export const HOTEL_ADDRESS = 'Charing Cross, Ooty, The Nilgiris, Tamil Nadu 643001'
export const HOTEL_GSTIN = '33STAYS1234F1Z5'
export const TAX_RATE_LABEL = '12% GST'
export const CURRENCY = 'INR'

export const ROLE_LABELS = {
  ADMIN: 'Administrator',
  RECEPTION: 'Reception',
  HOUSEKEEPING: 'Housekeeping',
  PURCHASE: 'Purchase',
}

export const REQUESTABLE_ROLES = ['RECEPTION', 'HOUSEKEEPING', 'PURCHASE']

export const ACCOUNT_STATUSES = ['PENDING', 'ACTIVE', 'REJECTED', 'DISABLED']

export const ROLE_HOME = {
  ADMIN: '/admin',
  RECEPTION: '/reception',
  HOUSEKEEPING: '/housekeeping',
  PURCHASE: '/purchase',
}

export const ROOM_STATUSES = [
  'AVAILABLE',
  'OCCUPIED',
  'RESERVED',
  'CLEANING',
  'MAINTENANCE',
  'OUT_OF_SERVICE',
]

export const BOOKING_STATUSES = [
  'PENDING',
  'CONFIRMED',
  'CHECKED_IN',
  'CHECKED_OUT',
  'CANCELLED',
  'NO_SHOW',
]

export const TASK_STATUSES = ['PENDING', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED']
export const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT']
export const PAYMENT_STATUSES = ['PENDING', 'PARTIALLY_PAID', 'PAID', 'REFUNDED']
export const PAYMENT_METHODS = ['CASH', 'CARD', 'UPI', 'BANK_TRANSFER']
export const PO_STATUSES = [
  'DRAFT',
  'PENDING_APPROVAL',
  'APPROVED',
  'ORDERED',
  'PARTIALLY_RECEIVED',
  'RECEIVED',
  'CANCELLED',
]
export const MAINTENANCE_STATUSES = ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CANCELLED']
export const ID_PROOF_TYPES = ['AADHAAR', 'PASSPORT', 'DRIVING_LICENSE', 'VOTER_ID']

const GREEN = { bg: '#ECFDF3', fg: '#067647', border: '#ABEFC6' }
const BLUE = { bg: '#EFF8FF', fg: '#175CD3', border: '#B2DDFF' }
const GOLD = { bg: '#FFFAEB', fg: '#B54708', border: '#FEDF89' }
const RED = { bg: '#FEF3F2', fg: '#B42318', border: '#FECDCA' }
const GREY = { bg: '#F2F4F7', fg: '#475467', border: '#E4E7EC' }
const PURPLE = { bg: '#F4F3FF', fg: '#5925DC', border: '#D9D6FE' }

export const STATUS_COLORS = {
  AVAILABLE: GREEN,
  OCCUPIED: BLUE,
  RESERVED: GOLD,
  CLEANING: PURPLE,
  MAINTENANCE: RED,
  OUT_OF_SERVICE: GREY,
  CONFIRMED: BLUE,
  CHECKED_IN: GREEN,
  CHECKED_OUT: GREY,
  PENDING: GOLD,
  CANCELLED: RED,
  NO_SHOW: GREY,
  PENDING_APPROVAL: GOLD,
  APPROVED: BLUE,
  ORDERED: PURPLE,
  PARTIALLY_RECEIVED: GOLD,
  RECEIVED: GREEN,
  DRAFT: GREY,
  ASSIGNED: BLUE,
  IN_PROGRESS: GOLD,
  COMPLETED: GREEN,
  PAID: GREEN,
  PARTIALLY_PAID: GOLD,
  REFUNDED: PURPLE,
  LOW: GREY,
  MEDIUM: BLUE,
  HIGH: GOLD,
  URGENT: RED,
  OPEN: RED,
  RESOLVED: GREEN,
  ACTIVE: GREEN,
  INACTIVE: GREY,
  REJECTED: RED,
  DISABLED: GREY,
}

export const statusColor = (status) => STATUS_COLORS[status] || GREY

export const CHART_COLORS = ['#0B1F3A', '#C9A227', '#2E7D6B', '#5B7DB1', '#B54708', '#7A5AF8']

export const humanize = (value) =>
  String(value ?? '')
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
