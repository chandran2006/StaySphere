import { useEffect, useState } from 'react'
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Alert,
  Box,
  Button,
  Checkbox,
  Divider,
  FormControlLabel,
  Link,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import AuthShell from '../../components/auth/AuthShell'
import PasswordField from '../../components/auth/PasswordField'
import { useAuth } from '../../context/auth'
import { ROLE_HOME } from '../../constants'
import { apiMessage } from '../../services/api'

const schema = z.object({
  username: z.string().min(1, 'Username or email is required'),
  password: z.string().min(1, 'Password is required'),
  remember: z.boolean(),
})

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

  const {
    control,
    handleSubmit,
    formState: { isSubmitting },
    setValue,
    watch,
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      username: localStorage.getItem('ss_last_username') || '',
      password: '',
      remember: true,
    },
  })

  const username = watch('username')

  useEffect(() => {
    if (!initialising && isAuthenticated) {
      navigate(homePath, { replace: true })
    }
  }, [initialising, isAuthenticated, homePath, navigate])

  const onSubmit = async (values) => {
    setError('')
    try {
      localStorage.setItem('ss_last_username', values.username.trim())
      const user = await login(values.username.trim(), values.password, values.remember)
      const role = user.roles?.[0]
      const from = location.state?.from
      navigate(from && from !== '/login' ? from : ROLE_HOME[role] || '/', { replace: true })
    } catch (err) {
      setError(apiMessage(err, 'Unable to sign in. Check your credentials and try again.'))
    }
  }

  return (
    <AuthShell
      title="Sign in"
      subtitle="Use your hotel staff account to continue."
      footer={
        <Stack spacing={2}>
          {(import.meta.env.DEV || import.meta.env.VITE_DEMO_MODE === 'true') ? (
            <Box>
              <Divider sx={{ mb: 2 }}>
                <Typography variant="caption">Demo accounts · password StaySphere@123</Typography>
              </Divider>
              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
                  gap: 1,
                }}
              >
                {DEMO_ACCOUNTS.map((account) => (
                  <Button
                    key={account.username}
                    size="small"
                    variant="outlined"
                    onClick={() => {
                      setValue('username', account.username, { shouldValidate: true })
                      setValue('password', 'StaySphere@123', { shouldValidate: true })
                    }}
                    sx={{ justifyContent: 'flex-start', textTransform: 'none' }}
                  >
                    {account.role}: {account.username}
                  </Button>
                ))}
              </Box>
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>
                Demo buttons fill the form only — the API still authenticates the credentials.
              </Typography>
            </Box>
          ) : null}

          <Typography variant="body2" color="text.secondary">
            New staff member?{' '}
            <Link component={RouterLink} to="/signup" sx={{ fontWeight: 700 }}>
              Create an account
            </Link>{' '}
            — administrator approval is required.
          </Typography>
        </Stack>
      }
    >
      {error ? (
        <Alert severity="error" sx={{ mb: 2.5, borderRadius: 2 }}>
          {error}
        </Alert>
      ) : null}

      <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Stack spacing={2}>
          {/* Controlled through Controller: MUI only floats the label when the
              input is controlled and FormControl reports `filled`. */}
          <Controller
            name="username"
            control={control}
            render={({ field: { ref, ...field }, fieldState }) => (
              <TextField
                {...field}
                inputRef={ref}
                label="Username or email"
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
            render={({ field, fieldState }) => (
              <PasswordField
                {...field}
                label="Password"
                autoComplete="current-password"
                error={fieldState.error}
                helperText={fieldState.error?.message}
              />
            )}
          />

          <Stack direction="row" alignItems="center" justifyContent="space-between" sx={{ mt: -0.5 }}>
            <Controller
              name="remember"
              control={control}
              render={({ field }) => (
                <FormControlLabel
                  control={
                    <Checkbox
                      size="small"
                      checked={field.value}
                      onChange={(event) => field.onChange(event.target.checked)}
                    />
                  }
                  label={<Typography variant="body2">Remember me</Typography>}
                />
              )}
            />
            <Link component={RouterLink} to="/forgot-password" variant="body2" sx={{ fontWeight: 600 }}>
              Forgot password?
            </Link>
          </Stack>

          <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
            {isSubmitting ? 'Signing in…' : 'Sign in'}
          </Button>
          {username ? null : (
            <Typography variant="caption" color="text.secondary">
              Your username and email address both work.
            </Typography>
          )}
        </Stack>
      </Box>
    </AuthShell>
  )
}
