import { useState } from 'react'
import { Outlet } from 'react-router-dom'
import { Box, Typography } from '@mui/material'
import Sidebar, { DRAWER_WIDTH } from '../components/layout/Sidebar'
import Topbar from '../components/layout/Topbar'

export default function AppLayout() {
  const [mobileOpen, setMobileOpen] = useState(false)

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', backgroundColor: 'background.default' }}>
      <Sidebar open={mobileOpen} onClose={() => setMobileOpen(false)} />
      <Box
        sx={{
          flex: 1,
          minWidth: 0,
          display: 'flex',
          flexDirection: 'column',
          width: { md: `calc(100% - ${DRAWER_WIDTH}px)` },
        }}
      >
        <Topbar onMenuClick={() => setMobileOpen(true)} />
        <Box
          component="main"
          sx={{
            flex: 1,
            width: '100%',
            maxWidth: 1560,
            mx: 'auto',
            px: { xs: 2, sm: 2.5, md: 3.5 },
            py: { xs: 2.5, md: 3.5 },
          }}
        >
          <Outlet />
        </Box>
        <Box sx={{ px: 3.5, py: 2, borderTop: '1px solid', borderColor: 'divider' }}>
          <Typography variant="caption">
            StaySphere · Hotel Booking, Housekeeping &amp; Purchase Management · StaySphere Residency, Ooty
          </Typography>
        </Box>
      </Box>
    </Box>
  )
}
