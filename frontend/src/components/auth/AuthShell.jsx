import { Box, Chip, Stack, Typography } from '@mui/material'
import HotelRoundedIcon from '@mui/icons-material/HotelRounded'
import CleaningServicesRoundedIcon from '@mui/icons-material/CleaningServicesRounded'
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded'
import ShoppingCartRoundedIcon from '@mui/icons-material/ShoppingCartRounded'

const FEATURES = [
  { icon: <HotelRoundedIcon fontSize="small" />, text: '120 rooms with live availability' },
  { icon: <ReceiptLongRoundedIcon fontSize="small" />, text: 'Check-in, billing and GST invoices' },
  { icon: <CleaningServicesRoundedIcon fontSize="small" />, text: 'Housekeeping boards and maintenance' },
  { icon: <ShoppingCartRoundedIcon fontSize="small" />, text: 'Amenity stock and purchase approvals' },
]

export function BrandMark({ size = 44 }) {
  return (
    <Box
      sx={{
        width: size,
        height: size,
        borderRadius: 2.5,
        background: 'linear-gradient(135deg, #C9A227 0%, #E4C55B 100%)',
        color: '#0B1F3A',
        display: 'grid',
        placeItems: 'center',
        fontWeight: 800,
        fontSize: size * 0.5,
        flexShrink: 0,
      }}
    >
      S
    </Box>
  )
}

/**
 * Two-panel authentication layout shared by login, signup, forgot and reset.
 * The navy/gold welcome panel is desktop-only; on small screens the mark moves
 * above the form so the form keeps the full width without horizontal overflow.
 */
export default function AuthShell({ title, subtitle, children, footer, maxWidth = 440 }) {
  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', md: '1.05fr 1fr' },
      }}
    >
      <Box
        sx={{
          display: { xs: 'none', md: 'flex' },
          flexDirection: 'column',
          justifyContent: 'space-between',
          p: { md: 6, lg: 8 },
          color: '#fff',
          background:
            'radial-gradient(1200px 500px at 10% 10%, #16324f 0%, rgba(11,31,58,0) 60%), linear-gradient(160deg, #0B1F3A 0%, #081527 100%)',
        }}
      >
        <Stack direction="row" spacing={1.5} alignItems="center">
          <BrandMark />
          <Box>
            <Typography sx={{ fontWeight: 800, fontSize: '1.15rem' }}>StaySphere</Typography>
            <Typography
              sx={{ color: 'rgba(255,255,255,0.55)', fontSize: '0.7rem', letterSpacing: '0.16em' }}
            >
              HOTEL OPERATIONS PLATFORM
            </Typography>
          </Box>
        </Stack>

        <Box sx={{ maxWidth: 520 }}>
          <Chip
            label="StaySphere Residency · Ooty"
            size="small"
            sx={{ backgroundColor: 'rgba(201,162,39,0.18)', color: '#E4C55B', mb: 3 }}
          />
          <Typography
            sx={{
              fontSize: { md: '2.3rem', lg: '2.7rem' },
              fontWeight: 800,
              lineHeight: 1.15,
              letterSpacing: '-0.03em',
            }}
          >
            Every room, guest and
            <Box component="span" sx={{ color: '#E4C55B' }}>
              {' '}
              purchase order
            </Box>
            , in one place.
          </Typography>
          <Typography sx={{ color: 'rgba(255,255,255,0.68)', mt: 2, fontSize: '0.95rem', lineHeight: 1.7 }}>
            A single front desk for reservations, check-in and out, billing, housekeeping and
            procurement — built for a 120-room hill-station property.
          </Typography>

          <Stack spacing={1.6} sx={{ mt: 4 }}>
            {FEATURES.map((feature) => (
              <Stack key={feature.text} direction="row" spacing={1.5} alignItems="center">
                <Box
                  sx={{
                    width: 32,
                    height: 32,
                    borderRadius: 1.5,
                    display: 'grid',
                    placeItems: 'center',
                    backgroundColor: 'rgba(255,255,255,0.08)',
                    color: '#E4C55B',
                  }}
                >
                  {feature.icon}
                </Box>
                <Typography sx={{ color: 'rgba(255,255,255,0.82)', fontSize: '0.88rem' }}>
                  {feature.text}
                </Typography>
              </Stack>
            ))}
          </Stack>
        </Box>

        <Typography sx={{ color: 'rgba(255,255,255,0.4)', fontSize: '0.72rem' }}>
          Role-based access · JWT sessions · Audit trail
        </Typography>
      </Box>

      <Box
        sx={{
          display: 'grid',
          placeItems: 'center',
          px: { xs: 2.5, sm: 5 },
          py: { xs: 5, sm: 6 },
          backgroundColor: '#F7F8FA',
        }}
      >
        <Box sx={{ width: '100%', maxWidth }}>
          <Stack direction="row" spacing={1.25} alignItems="center" sx={{ display: { md: 'none' }, mb: 4 }}>
            <BrandMark size={38} />
            <Typography sx={{ fontWeight: 800, fontSize: '1.05rem' }}>StaySphere</Typography>
          </Stack>

          <Typography variant="h1" sx={{ fontSize: '1.75rem' }}>
            {title}
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.75, mb: 3 }}>
            {subtitle}
          </Typography>

          {children}

          {footer ? <Box sx={{ mt: 3 }}>{footer}</Box> : null}

          <Typography variant="caption" sx={{ display: 'block', mt: 4, color: 'text.secondary' }}>
            StaySphere Residency, Ooty · Front office access
          </Typography>
        </Box>
      </Box>
    </Box>
  )
}
