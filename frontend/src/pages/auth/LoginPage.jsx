import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Alert,
  Box,
  Button,
  Divider,
  IconButton,
  InputAdornment,
  Stack,
  TextField,
  Typography,
  Chip,
} from '@mui/material'
import VisibilityRoundedIcon from '@mui/icons-material/VisibilityRounded'
import VisibilityOffRoundedIcon from '@mui/icons-material/VisibilityOffRounded'
import HotelRoundedIcon from '@mui/icons-material/HotelRounded'
import CleaningServicesRoundedIcon from '@mui/icons-material/CleaningServicesRounded'
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded'
import ShoppingCartRoundedIcon from '@mui/icons-material/ShoppingCartRounded'
import { useAuth } from '../../context/auth'
import { ROLE_HOME } from '../../constants'
import { apiMessage } from '../../services/api'

const schema = z.object({
  username: z.string().min(1, 'Username is required'),
  password: z.string().min(1, 'Password is required'),
})

const FEATURES = [
  { icon: <HotelRoundedIcon fontSize="small" />, text: '120 rooms with live availability' },
  { icon: <ReceiptLongRoundedIcon fontSize="small" />, text: 'Check-in, billing and GST invoices' },
  { icon: <CleaningServicesRoundedIcon fontSize="small" />, text: 'Housekeeping boards and maintenance' },
  { icon: <ShoppingCartRoundedIcon fontSize="small" />, text: 'Amenity stock and purchase approvals' },
]

const DEMO_ACCOUNTS = [
  { username: 'admin', role: 'Administrator' },
  { username: 'reception', role: 'Reception' },
  { username: 'housekeeping', role: 'Housekeeping' },
  { username: 'purchase', role: 'Purchase' },
]

export default function LoginPage() {
  const { login, isAuthenticated, homePath, initialising } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [error, setError] = useState('')
  const [showPassword, setShowPassword] = useState(false)

  const {
    control,
    handleSubmit,
    formState: { isSubmitting },
    setValue,
  } = useForm({ resolver: zodResolver(schema), defaultValues: { username: '', password: '' } })

  useEffect(() => {
    if (!initialising && isAuthenticated) {
      navigate(homePath, { replace: true })
    }
  }, [initialising, isAuthenticated, homePath, navigate])

  const onSubmit = async (values) => {
    setError('')
    try {
      const user = await login(values.username.trim(), values.password)
      const role = user.roles?.[0]
      const from = location.state?.from
      navigate(from && from !== '/login' ? from : ROLE_HOME[role] || '/', { replace: true })
    } catch (err) {
      setError(apiMessage(err, 'Unable to sign in. Check your credentials and try again.'))
    }
  }

  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.05fr 1fr' } }}>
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
          <Box
            sx={{
              width: 44,
              height: 44,
              borderRadius: 2.5,
              background: 'linear-gradient(135deg, #C9A227 0%, #E4C55B 100%)',
              color: '#0B1F3A',
              display: 'grid',
              placeItems: 'center',
              fontWeight: 800,
              fontSize: 22,
            }}
          >
            S
          </Box>
          <Box>
            <Typography sx={{ fontWeight: 800, fontSize: '1.15rem' }}>StaySphere</Typography>
            <Typography sx={{ color: 'rgba(255,255,255,0.55)', fontSize: '0.7rem', letterSpacing: '0.16em' }}>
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
          <Typography sx={{ fontSize: { md: '2.3rem', lg: '2.7rem' }, fontWeight: 800, lineHeight: 1.15, letterSpacing: '-0.03em' }}>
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

      <Box sx={{ display: 'grid', placeItems: 'center', px: { xs: 2.5, sm: 5 }, py: 6, backgroundColor: '#F7F8FA' }}>
        <Box sx={{ width: '100%', maxWidth: 410 }}>
          <Stack direction="row" spacing={1.25} alignItems="center" sx={{ display: { md: 'none' }, mb: 4 }}>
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
              }}
            >
              S
            </Box>
            <Typography sx={{ fontWeight: 800, fontSize: '1.05rem' }}>StaySphere</Typography>
          </Stack>

          <Typography variant="h1" sx={{ fontSize: '1.75rem' }}>
            Sign in
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.75, mb: 3 }}>
            Use your hotel staff account to continue.
          </Typography>

          {error ? (
            <Alert severity="error" sx={{ mb: 2.5, borderRadius: 2 }}>
              {error}
            </Alert>
          ) : null}

          <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
            <Stack spacing={2}>
              {/*
                Both fields are controlled through react-hook-form's Controller.
                MUI derives the floating label from FormControl's `filled` state,
                which is only kept in sync when the input is controlled: an
                uncontrolled field (register) or a programmatic setValue() leaves
                `filled` false, so the label drops back onto the entered value.
              */}
              <Controller
                name="username"
                control={control}
                render={({ field: { ref, ...field }, fieldState }) => (
                  <TextField
                    {...field}
                    inputRef={ref}
                    label="Username"
                    fullWidth
                    autoComplete="username"
                    autoFocus
                    error={Boolean(fieldState.error)}
                    helperText={fieldState.error?.message}
                  />
                )}
              />
              <Controller
                name="password"
                control={control}
                render={({ field: { ref, ...field }, fieldState }) => (
                  <TextField
                    {...field}
                    inputRef={ref}
                    label="Password"
                    type={showPassword ? 'text' : 'password'}
                    fullWidth
                    autoComplete="current-password"
                    error={Boolean(fieldState.error)}
                    helperText={fieldState.error?.message}
                    slotProps={{
                      input: {
                        endAdornment: (
                          <InputAdornment position="end">
                            <IconButton
                              size="small"
                              onClick={() => setShowPassword((current) => !current)}
                              aria-label={showPassword ? 'Hide password' : 'Show password'}
                            >
                              {showPassword ? (
                                <VisibilityOffRoundedIcon fontSize="small" />
                              ) : (
                                <VisibilityRoundedIcon fontSize="small" />
                              )}
                            </IconButton>
                          </InputAdornment>
                        ),
                      },
                    }}
                  />
                )}
              />
              <Button type="submit" variant="contained" size="large" disabled={isSubmitting} sx={{ mt: 0.5 }}>
                {isSubmitting ? 'Signing in…' : 'Sign in'}
              </Button>
            </Stack>
          </Box>

          {(import.meta.env.DEV || import.meta.env.VITE_DEMO_MODE === 'true') ? (
            <Box sx={{ mt: 4 }}>
              <Divider sx={{ mb: 2 }}>
                <Typography variant="caption">Demo accounts · password StaySphere@123</Typography>
              </Divider>
              {/*
                Grid instead of a wrapping Stack: `flexWrap` is not a Stack prop
                (it leaks to the DOM and is ignored), which left all four chips on
                one non-wrapping row that overflowed the panel. auto-fit keeps a
                two-column layout while there is room and falls back to one column
                without ever overflowing the panel.
              */}
              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: 'repeat(auto-fit, minmax(186px, 1fr))',
                  gap: 1,
                }}
              >
                {DEMO_ACCOUNTS.map((account) => (
                  <Chip
                    key={account.username}
                    label={`${account.role}: ${account.username}`}
                    size="small"
                    variant="outlined"
                    onClick={() => {
                      setValue('username', account.username, { shouldValidate: true })
                      setValue('password', 'StaySphere@123', { shouldValidate: true })
                    }}
                    sx={{
                      width: '100%',
                      minWidth: 0,
                      justifyContent: 'flex-start',
                      cursor: 'pointer',
                    }}
                  />
                ))}
              </Box>
            </Box>
          ) : null}

          <Typography variant="caption" sx={{ display: 'block', mt: 4, color: 'text.secondary' }}>
            StaySphere Residency, Ooty · Front office access
          </Typography>
        </Box>
      </Box>
    </Box>
  )
}
