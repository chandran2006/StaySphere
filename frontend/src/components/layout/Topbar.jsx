import { useEffect, useMemo, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import {
  AppBar,
  Avatar,
  Badge,
  Box,
  Breadcrumbs,
  Divider,
  IconButton,
  ListItemIcon,
  Menu,
  MenuItem,
  Stack,
  Toolbar,
  Tooltip,
  Typography,
} from '@mui/material'
import MenuRoundedIcon from '@mui/icons-material/MenuRounded'
import NotificationsNoneRoundedIcon from '@mui/icons-material/NotificationsNoneRounded'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import PersonRoundedIcon from '@mui/icons-material/PersonRounded'
import KeyboardArrowDownRoundedIcon from '@mui/icons-material/KeyboardArrowDownRounded'
import WarningAmberRoundedIcon from '@mui/icons-material/WarningAmberRounded'
import { useAuth } from '../../context/auth'
import { breadcrumbsFor } from '../../routes/navConfig'
import { ROLE_LABELS, humanize } from '../../constants'
import { initials, formatTime } from '../../utils/format'
import { inventoryService } from '../../services/inventoryService'
import { dashboardService } from '../../services/dashboardService'
import { housekeepingService } from '../../services/housekeepingService'

export default function Topbar({ onMenuClick }) {
  const { user, primaryRole, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [profileAnchor, setProfileAnchor] = useState(null)
  const [notificationAnchor, setNotificationAnchor] = useState(null)
  const [notifications, setNotifications] = useState([])
  const [notificationLoading, setNotificationLoading] = useState(false)

  const crumbs = useMemo(() => breadcrumbsFor(location.pathname, primaryRole), [location.pathname, primaryRole])

  useEffect(() => {
    if (!notificationAnchor) return
    let active = true
    const load = async () => {
      const items = []
      try {
        if (primaryRole === 'ADMIN' || primaryRole === 'PURCHASE') {
          const lowStock = await inventoryService.lowStock()
          lowStock.slice(0, 5).forEach((item) =>
            items.push({
              id: `stock-${item.id}`,
              title: `${item.amenityName} is low (${item.stockQuantity} ${item.unit})`,
              detail: `Reorder level ${item.reorderLevel} · ${humanize(item.unit)}`,
              icon: <WarningAmberRoundedIcon fontSize="small" color="warning" />,
              to: primaryRole === 'ADMIN' ? '/admin/amenities' : '/purchase/amenities',
            }),
          )
        }
        if (primaryRole === 'RECEPTION') {
          const dashboard = await dashboardService.reception()
          dashboard.arrivals.slice(0, 5).forEach((booking) =>
            items.push({
              id: `arrival-${booking.id}`,
              title: `Arrival: ${booking.guestName}`,
              detail: `Room ${booking.roomNumber} · ${booking.bookingRef}`,
              icon: <NotificationsNoneRoundedIcon fontSize="small" color="primary" />,
              to: '/reception/front-desk',
            }),
          )
        }
        if (primaryRole === 'HOUSEKEEPING') {
          const tasks = await housekeepingService.tasks({ status: 'PENDING', size: 5 })
          tasks.content.slice(0, 5).forEach((task) =>
            items.push({
              id: `task-${task.id}`,
              title: `Room ${task.roomNumber} needs cleaning`,
              detail: `${task.priority} priority · ${task.taskDescription}`,
              icon: <NotificationsNoneRoundedIcon fontSize="small" color="primary" />,
              to: '/housekeeping/tasks',
            }),
          )
        }
        if (primaryRole === 'ADMIN') {
          const dashboard = await dashboardService.admin()
          if (dashboard.pendingHousekeepingTasks > 0) {
            items.push({
              id: 'hk-pending',
              title: `${dashboard.pendingHousekeepingTasks} housekeeping task(s) open`,
              detail: 'Review the cleaning board',
              icon: <NotificationsNoneRoundedIcon fontSize="small" color="primary" />,
              to: '/admin/housekeeping',
            })
          }
        }
      } catch {
        // Notifications are best-effort; the bell simply shows nothing.
      }
      if (!active) return
      setNotifications(items)
      setNotificationLoading(false)
    }
    load()
    return () => {
      active = false
    }
  }, [notificationAnchor, primaryRole])

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <AppBar
      position="sticky"
      elevation={0}
      className="ss-topbar"
      sx={{
        bgcolor: 'rgba(255,255,255,0.94)',
        backdropFilter: 'blur(10px)',
        color: 'text.primary',
        borderBottom: '1px solid',
        borderColor: 'divider',
      }}
    >
      <Toolbar sx={{ minHeight: { xs: 58, md: 66 }, gap: 1.5, px: { xs: 2, md: 3 } }}>
        <IconButton onClick={onMenuClick} sx={{ display: { md: 'none' } }} aria-label="Open navigation">
          <MenuRoundedIcon />
        </IconButton>

        <Box sx={{ flex: 1, minWidth: 0 }}>
          <Breadcrumbs separator="/" sx={{ fontSize: '0.75rem', color: 'text.secondary' }}>
            <Typography variant="caption" sx={{ fontWeight: 700, letterSpacing: '0.08em', textTransform: 'uppercase' }}>
              StaySphere
            </Typography>
            {crumbs.map((crumb) => (
              <Typography key={crumb.label} variant="caption" sx={{ color: 'text.primary', fontWeight: 600 }}>
                {crumb.label}
              </Typography>
            ))}
          </Breadcrumbs>
        </Box>

        <Stack direction="row" spacing={0.5} alignItems="center">
          <Tooltip title="Notifications">
            <IconButton
              onClick={(event) => {
                setNotificationLoading(true)
                setNotificationAnchor(event.currentTarget)
              }}
              aria-label="Notifications"
            >
              <Badge badgeContent={notifications.length} color="secondary" max={9}>
                <NotificationsNoneRoundedIcon fontSize="small" />
              </Badge>
            </IconButton>
          </Tooltip>

          <Box
            onClick={(event) => setProfileAnchor(event.currentTarget)}
            sx={{
              display: 'flex',
              alignItems: 'center',
              gap: 1,
              pl: 1,
              pr: 0.5,
              py: 0.5,
              borderRadius: 2,
              cursor: 'pointer',
              '&:hover': { backgroundColor: 'rgba(11,31,58,0.05)' },
            }}
          >
            <Avatar sx={{ width: 32, height: 32, bgcolor: 'primary.main', fontSize: 12.5 }}>
              {initials(user?.fullName)}
            </Avatar>
            <Box sx={{ display: { xs: 'none', sm: 'block' }, minWidth: 0 }}>
              <Typography sx={{ fontSize: '0.78rem', fontWeight: 700, lineHeight: 1.2 }} noWrap>
                {user?.fullName}
              </Typography>
              <Typography sx={{ fontSize: '0.68rem', color: 'text.secondary' }} noWrap>
                {ROLE_LABELS[primaryRole] || ''}
              </Typography>
            </Box>
            <KeyboardArrowDownRoundedIcon fontSize="small" sx={{ color: 'text.secondary' }} />
          </Box>
        </Stack>
      </Toolbar>

      <Menu
        anchorEl={notificationAnchor}
        open={Boolean(notificationAnchor)}
        onClose={() => setNotificationAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        slotProps={{ paper: { sx: { width: 340, borderRadius: 2.5, mt: 1 } } }}
      >
        <Box sx={{ px: 2, py: 1.25 }}>
          <Typography variant="h5">Notifications</Typography>
          <Typography variant="caption">{notificationLoading ? 'Refreshing…' : 'Live operational alerts'}</Typography>
        </Box>
        <Divider />
        {notifications.length === 0 ? (
          <Box sx={{ px: 2, py: 3, textAlign: 'center' }}>
            <Typography variant="body2" color="text.secondary">
              You are all caught up.
            </Typography>
          </Box>
        ) : (
          notifications.map((item) => (
            <MenuItem
              key={item.id}
              onClick={() => {
                setNotificationAnchor(null)
                navigate(item.to)
              }}
              sx={{ alignItems: 'flex-start', py: 1.1, gap: 1 }}
            >
              <ListItemIcon sx={{ minWidth: 28, mt: 0.25 }}>{item.icon}</ListItemIcon>
              <Box sx={{ whiteSpace: 'normal' }}>
                <Typography sx={{ fontSize: '0.8rem', fontWeight: 600 }}>{item.title}</Typography>
                <Typography sx={{ fontSize: '0.72rem', color: 'text.secondary' }}>{item.detail}</Typography>
              </Box>
            </MenuItem>
          ))
        )}
      </Menu>

      <Menu
        anchorEl={profileAnchor}
        open={Boolean(profileAnchor)}
        onClose={() => setProfileAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        slotProps={{ paper: { sx: { width: 240, borderRadius: 2.5, mt: 1 } } }}
      >
        <Box sx={{ px: 2, py: 1.5 }}>
          <Typography sx={{ fontSize: '0.84rem', fontWeight: 700 }}>{user?.fullName}</Typography>
          <Typography sx={{ fontSize: '0.74rem', color: 'text.secondary' }} noWrap>
            {user?.email}
          </Typography>
          <Typography sx={{ fontSize: '0.7rem', color: 'text.secondary', mt: 0.5 }}>
            Last sign-in {formatTime(user?.lastLoginAt)}
          </Typography>
        </Box>
        <Divider />
        <MenuItem
          onClick={() => {
            setProfileAnchor(null)
            navigate('/profile')
          }}
        >
          <ListItemIcon>
            <PersonRoundedIcon fontSize="small" />
          </ListItemIcon>
          My profile
        </MenuItem>
        <MenuItem onClick={handleLogout}>
          <ListItemIcon>
            <LogoutRoundedIcon fontSize="small" />
          </ListItemIcon>
          Sign out
        </MenuItem>
      </Menu>
    </AppBar>
  )
}
