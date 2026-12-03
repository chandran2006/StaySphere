import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { Box, CircularProgress } from '@mui/material'
import { useAuth } from '../context/auth'

export default function ProtectedRoute({ allowedRoles }) {
  const { isAuthenticated, initialising, roles, homePath } = useAuth()
  const location = useLocation()

  if (initialising) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
        <CircularProgress size={28} />
      </Box>
    )
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }

  if (allowedRoles?.length && !roles.some((role) => allowedRoles.includes(role))) {
    return <Navigate to={homePath} replace />
  }

  return <Outlet />
}
