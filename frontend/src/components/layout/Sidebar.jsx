import { NavLink, useNavigate } from 'react-router-dom'
import {
  Box,
  Chip,
  Divider,
  Drawer,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Stack,
  Toolbar,
  Typography,
  Avatar,
} from '@mui/material'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import { useAuth } from '../../context/auth'
import { NAV_SECTIONS, PROFILE_ITEM } from '../../routes/navConfig'
import { ROLE_LABELS } from '../../constants'
import { initials } from '../../utils/format'

export const DRAWER_WIDTH = 264

function Brand() {
  return (
    <Stack direction="row" spacing={1.25} alignItems="center" sx={{ px: 3, py: 2.25 }}>
      <Box
        sx={{
          width: 38,
          height: 38,
          borderRadius: 2,
          background: 'linear-gradient(135deg, #C9A227 0%, #E4C55B 100%)',
          color: '#0B1F3A',
          display: 'grid',
          placeItems: 'center',
          fontWeight: 800,
          fontSize: 18,
        }}
      >
        S
      </Box>
      <Box>
        <Typography sx={{ color: '#fff', fontWeight: 800, fontSize: '1.02rem', letterSpacing: '-0.01em' }}>
          StaySphere
        </Typography>
        <Typography sx={{ color: 'rgba(255,255,255,0.55)', fontSize: '0.68rem', letterSpacing: '0.12em' }}>
          OOTY · 120 ROOMS
        </Typography>
      </Box>
    </Stack>
  )
}

function SidebarContent({ onNavigate }) {
  const { user, primaryRole, logout } = useAuth()
  const navigate = useNavigate()
  const sections = NAV_SECTIONS[primaryRole] || []

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', backgroundColor: '#0B1F3A' }}>
      <Brand />
      <Divider sx={{ borderColor: 'rgba(255,255,255,0.09)' }} />
      <Box sx={{ px: 3, py: 1.75 }}>
        <Chip
          size="small"
          label={ROLE_LABELS[primaryRole] || 'User'}
          sx={{
            backgroundColor: 'rgba(201,162,39,0.16)',
            color: '#E4C55B',
            border: '1px solid rgba(201,162,39,0.35)',
            fontSize: '0.7rem',
          }}
        />
      </Box>
      <Box sx={{ flex: 1, overflowY: 'auto', pb: 2 }}>
        {sections.map((section) => (
          <Box key={section.title} sx={{ mt: 1.5 }}>
            <Typography
              sx={{
                px: 3,
                mb: 0.75,
                color: 'rgba(255,255,255,0.42)',
                fontSize: '0.66rem',
                fontWeight: 700,
                letterSpacing: '0.14em',
                textTransform: 'uppercase',
              }}
            >
              {section.title}
            </Typography>
            <List disablePadding>
              {section.items.map((item) => (
                <ListItemButton
                  key={item.to}
                  component={NavLink}
                  to={item.to}
                  end={item.to.split('/').length === 2}
                  onClick={onNavigate}
                  sx={{
                    py: 0.85,
                    color: 'rgba(255,255,255,0.74)',
                    '&.active': {
                      backgroundColor: 'rgba(255,255,255,0.1)',
                      color: '#fff',
                      '& .MuiListItemIcon-root': { color: '#E4C55B' },
                    },
                    '&:hover': { backgroundColor: 'rgba(255,255,255,0.07)' },
                  }}
                >
                  <ListItemIcon sx={{ minWidth: 34, color: 'rgba(255,255,255,0.5)' }}>
                    {item.icon}
                  </ListItemIcon>
                  <ListItemText
                    primary={item.label}
                    primaryTypographyProps={{ fontSize: '0.83rem', fontWeight: 600 }}
                  />
                </ListItemButton>
              ))}
            </List>
          </Box>
        ))}
      </Box>
      <Divider sx={{ borderColor: 'rgba(255,255,255,0.09)' }} />
      <Box sx={{ p: 2 }}>
        <ListItemButton
          component={NavLink}
          to={PROFILE_ITEM.to}
          onClick={onNavigate}
          sx={{ color: 'rgba(255,255,255,0.74)', mb: 1, '&.active': { color: '#fff', backgroundColor: 'rgba(255,255,255,0.1)' } }}
        >
          <ListItemIcon sx={{ minWidth: 34, color: 'rgba(255,255,255,0.5)' }}>{PROFILE_ITEM.icon}</ListItemIcon>
          <ListItemText primary="My profile" primaryTypographyProps={{ fontSize: '0.83rem', fontWeight: 600 }} />
        </ListItemButton>
        <Stack direction="row" spacing={1.25} alignItems="center">
          <Avatar sx={{ width: 34, height: 34, bgcolor: 'rgba(201,162,39,0.24)', color: '#E4C55B', fontSize: 13 }}>
            {initials(user?.fullName)}
          </Avatar>
          <Box sx={{ minWidth: 0, flex: 1 }}>
            <Typography sx={{ color: '#fff', fontSize: '0.8rem', fontWeight: 600 }} noWrap>
              {user?.fullName || 'StaySphere user'}
            </Typography>
            <Typography sx={{ color: 'rgba(255,255,255,0.5)', fontSize: '0.7rem' }} noWrap>
              {user?.email}
            </Typography>
          </Box>
          <Box
            role="button"
            tabIndex={0}
            aria-label="Sign out"
            onClick={handleLogout}
            onKeyDown={(event) => {
              if (event.key === 'Enter' || event.key === ' ') handleLogout()
            }}
            sx={{
              color: 'rgba(255,255,255,0.6)',
              display: 'grid',
              placeItems: 'center',
              cursor: 'pointer',
              '&:hover': { color: '#fff' },
            }}
          >
            <LogoutRoundedIcon fontSize="small" />
          </Box>
        </Stack>
      </Box>
    </Box>
  )
}

export default function Sidebar({ open, onClose }) {
  return (
    <>
      <Drawer
        variant="permanent"
        className="ss-sidebar"
        sx={{
          display: { xs: 'none', md: 'block' },
          width: DRAWER_WIDTH,
          flexShrink: 0,
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, border: 'none', boxSizing: 'border-box' },
        }}
        open
      >
        <Toolbar disableGutters sx={{ minHeight: 0 }} />
        <SidebarContent />
      </Drawer>

      <Drawer
        variant="temporary"
        open={open}
        onClose={onClose}
        ModalProps={{ keepMounted: true }}
        sx={{
          display: { xs: 'block', md: 'none' },
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, border: 'none' },
        }}
      >
        <SidebarContent onNavigate={onClose} />
      </Drawer>
    </>
  )
}
