import { Navigate, Route, Routes } from 'react-router-dom'
import { Box, CircularProgress } from '@mui/material'
import AppLayout from '../layouts/AppLayout'
import ProtectedRoute from './ProtectedRoute'
import { useAuth } from '../context/auth'
import LoginPage from '../pages/auth/LoginPage'
import SignupPage from '../pages/auth/SignupPage'
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage'
import ResetPasswordPage from '../pages/auth/ResetPasswordPage'
import AdminDashboard from '../pages/admin/AdminDashboard'
import UsersPage from '../pages/admin/UsersPage'
import AuditLogsPage from '../pages/admin/AuditLogsPage'
import ReceptionDashboard from '../pages/reception/ReceptionDashboard'
import FrontDeskPage from '../pages/reception/FrontDeskPage'
import HousekeepingDashboard from '../pages/housekeeping/HousekeepingDashboard'
import TasksPage from '../pages/housekeeping/TasksPage'
import MaintenancePage from '../pages/housekeeping/MaintenancePage'
import InventoryDashboard from '../pages/inventory/InventoryDashboard'
import AmenitiesPage from '../pages/inventory/AmenitiesPage'
import StockTransactionsPage from '../pages/inventory/StockTransactionsPage'
import BookingsPage from '../pages/bookings/BookingsPage'
import BookingCalendarPage from '../pages/bookings/BookingCalendarPage'
import GuestsPage from '../pages/guests/GuestsPage'
import RoomsPage from '../pages/rooms/RoomsPage'
import BillingPage from '../pages/billing/BillingPage'
import VendorsPage from '../pages/vendors/VendorsPage'
import PurchaseOrdersPage from '../pages/purchase/PurchaseOrdersPage'
import StaffPage from '../pages/staff/StaffPage'
import ReportsPage from '../pages/reports/ReportsPage'
import ProfilePage from '../pages/profile/ProfilePage'

function HomeRedirect() {
  const { initialising, isAuthenticated, homePath } = useAuth()
  if (initialising) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
        <CircularProgress size={28} />
      </Box>
    )
  }
  return <Navigate to={isAuthenticated ? homePath : '/login'} replace />
}

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/signup" element={<SignupPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/reset-password" element={<ResetPasswordPage />} />

      <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
        <Route element={<AppLayout />}>
          <Route path="/admin" element={<AdminDashboard />} />
          <Route path="/admin/bookings" element={<BookingsPage />} />
          <Route path="/admin/calendar" element={<BookingCalendarPage />} />
          <Route path="/admin/front-desk" element={<FrontDeskPage />} />
          <Route path="/admin/guests" element={<GuestsPage />} />
          <Route path="/admin/billing" element={<BillingPage />} />
          <Route path="/admin/rooms" element={<RoomsPage />} />
          <Route path="/admin/housekeeping" element={<TasksPage />} />
          <Route path="/admin/maintenance" element={<MaintenancePage />} />
          <Route path="/admin/amenities" element={<AmenitiesPage />} />
          <Route path="/admin/stock" element={<StockTransactionsPage />} />
          <Route path="/admin/vendors" element={<VendorsPage />} />
          <Route path="/admin/purchase-orders" element={<PurchaseOrdersPage />} />
          <Route path="/admin/staff" element={<StaffPage />} />
          <Route path="/admin/users" element={<UsersPage />} />
          <Route path="/admin/audit-logs" element={<AuditLogsPage />} />
          <Route path="/admin/reports" element={<ReportsPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['RECEPTION']} />}>
        <Route element={<AppLayout />}>
          <Route path="/reception" element={<ReceptionDashboard />} />
          <Route path="/reception/bookings" element={<BookingsPage />} />
          <Route path="/reception/calendar" element={<BookingCalendarPage />} />
          <Route path="/reception/front-desk" element={<FrontDeskPage />} />
          <Route path="/reception/guests" element={<GuestsPage />} />
          <Route path="/reception/billing" element={<BillingPage />} />
          <Route path="/reception/rooms" element={<RoomsPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['HOUSEKEEPING']} />}>
        <Route element={<AppLayout />}>
          <Route path="/housekeeping" element={<HousekeepingDashboard />} />
          <Route path="/housekeeping/tasks" element={<TasksPage />} />
          <Route path="/housekeeping/rooms" element={<RoomsPage />} />
          <Route path="/housekeeping/maintenance" element={<MaintenancePage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['PURCHASE']} />}>
        <Route element={<AppLayout />}>
          <Route path="/purchase" element={<InventoryDashboard />} />
          <Route path="/purchase/amenities" element={<AmenitiesPage />} />
          <Route path="/purchase/stock" element={<StockTransactionsPage />} />
          <Route path="/purchase/vendors" element={<VendorsPage />} />
          <Route path="/purchase/purchase-orders" element={<PurchaseOrdersPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/profile" element={<ProfilePage />} />
        </Route>
      </Route>

      <Route path="/" element={<HomeRedirect />} />
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  )
}
