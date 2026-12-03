import DashboardRoundedIcon from '@mui/icons-material/DashboardRounded'
import CalendarMonthRoundedIcon from '@mui/icons-material/CalendarMonthRounded'
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded'
import PeopleAltRoundedIcon from '@mui/icons-material/PeopleAltRounded'
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded'
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded'
import CleaningServicesRoundedIcon from '@mui/icons-material/CleaningServicesRounded'
import HandymanRoundedIcon from '@mui/icons-material/HandymanRounded'
import Inventory2RoundedIcon from '@mui/icons-material/Inventory2Rounded'
import SwapHorizRoundedIcon from '@mui/icons-material/SwapHorizRounded'
import StorefrontRoundedIcon from '@mui/icons-material/StorefrontRounded'
import ShoppingCartRoundedIcon from '@mui/icons-material/ShoppingCartRounded'
import BadgeRoundedIcon from '@mui/icons-material/BadgeRounded'
import ManageAccountsRoundedIcon from '@mui/icons-material/ManageAccountsRounded'
import HistoryRoundedIcon from '@mui/icons-material/HistoryRounded'
import BarChartRoundedIcon from '@mui/icons-material/BarChartRounded'
import PersonRoundedIcon from '@mui/icons-material/PersonRounded'

const icon = (Component) => <Component fontSize="small" />

export const NAV_SECTIONS = {
  ADMIN: [
    {
      title: 'Overview',
      items: [{ label: 'Dashboard', to: '/admin', icon: icon(DashboardRoundedIcon) }],
    },
    {
      title: 'Front desk',
      items: [
        { label: 'Bookings', to: '/admin/bookings', icon: icon(EventAvailableRoundedIcon) },
        { label: 'Booking calendar', to: '/admin/calendar', icon: icon(CalendarMonthRoundedIcon) },
        { label: 'Check-in / check-out', to: '/admin/front-desk', icon: icon(SwapHorizRoundedIcon) },
        { label: 'Guests', to: '/admin/guests', icon: icon(PeopleAltRoundedIcon) },
        { label: 'Billing', to: '/admin/billing', icon: icon(ReceiptLongRoundedIcon) },
        { label: 'Rooms', to: '/admin/rooms', icon: icon(MeetingRoomRoundedIcon) },
      ],
    },
    {
      title: 'Housekeeping',
      items: [
        { label: 'Cleaning tasks', to: '/admin/housekeeping', icon: icon(CleaningServicesRoundedIcon) },
        { label: 'Maintenance', to: '/admin/maintenance', icon: icon(HandymanRoundedIcon) },
      ],
    },
    {
      title: 'Procurement',
      items: [
        { label: 'Amenities', to: '/admin/amenities', icon: icon(Inventory2RoundedIcon) },
        { label: 'Stock ledger', to: '/admin/stock', icon: icon(SwapHorizRoundedIcon) },
        { label: 'Vendors', to: '/admin/vendors', icon: icon(StorefrontRoundedIcon) },
        { label: 'Purchase orders', to: '/admin/purchase-orders', icon: icon(ShoppingCartRoundedIcon) },
      ],
    },
    {
      title: 'Administration',
      items: [
        { label: 'Staff', to: '/admin/staff', icon: icon(BadgeRoundedIcon) },
        { label: 'User accounts', to: '/admin/users', icon: icon(ManageAccountsRoundedIcon) },
        { label: 'Audit trail', to: '/admin/audit-logs', icon: icon(HistoryRoundedIcon) },
        { label: 'Reports', to: '/admin/reports', icon: icon(BarChartRoundedIcon) },
      ],
    },
  ],
  RECEPTION: [
    {
      title: 'Overview',
      items: [{ label: 'Dashboard', to: '/reception', icon: icon(DashboardRoundedIcon) }],
    },
    {
      title: 'Front desk',
      items: [
        { label: 'Bookings', to: '/reception/bookings', icon: icon(EventAvailableRoundedIcon) },
        { label: 'Booking calendar', to: '/reception/calendar', icon: icon(CalendarMonthRoundedIcon) },
        { label: 'Check-in / check-out', to: '/reception/front-desk', icon: icon(SwapHorizRoundedIcon) },
        { label: 'Guests', to: '/reception/guests', icon: icon(PeopleAltRoundedIcon) },
        { label: 'Billing', to: '/reception/billing', icon: icon(ReceiptLongRoundedIcon) },
        { label: 'Rooms', to: '/reception/rooms', icon: icon(MeetingRoomRoundedIcon) },
      ],
    },
  ],
  HOUSEKEEPING: [
    {
      title: 'Overview',
      items: [{ label: 'Dashboard', to: '/housekeeping', icon: icon(DashboardRoundedIcon) }],
    },
    {
      title: 'My work',
      items: [
        { label: 'Cleaning tasks', to: '/housekeeping/tasks', icon: icon(CleaningServicesRoundedIcon) },
        { label: 'Room status', to: '/housekeeping/rooms', icon: icon(MeetingRoomRoundedIcon) },
        { label: 'Maintenance', to: '/housekeeping/maintenance', icon: icon(HandymanRoundedIcon) },
      ],
    },
  ],
  PURCHASE: [
    {
      title: 'Overview',
      items: [{ label: 'Dashboard', to: '/purchase', icon: icon(DashboardRoundedIcon) }],
    },
    {
      title: 'Procurement',
      items: [
        { label: 'Amenities', to: '/purchase/amenities', icon: icon(Inventory2RoundedIcon) },
        { label: 'Stock ledger', to: '/purchase/stock', icon: icon(SwapHorizRoundedIcon) },
        { label: 'Vendors', to: '/purchase/vendors', icon: icon(StorefrontRoundedIcon) },
        { label: 'Purchase orders', to: '/purchase/purchase-orders', icon: icon(ShoppingCartRoundedIcon) },
      ],
    },
  ],
}

export const PROFILE_ITEM = { label: 'My profile', to: '/profile', icon: icon(PersonRoundedIcon) }

export const sectionsForRole = (role) => NAV_SECTIONS[role] || []

/** Breadcrumb trail generated from the current path. */
export function breadcrumbsFor(pathname, role) {
  if (pathname === '/profile') return [{ label: 'My profile' }]
  const sections = sectionsForRole(role)
  for (const section of sections) {
    for (const item of section.items) {
      if (pathname === item.to) {
        return section.title === 'Overview'
          ? [{ label: item.label }]
          : [{ label: section.title }, { label: item.label }]
      }
    }
  }
  return [{ label: 'Dashboard' }]
}
