import { useState } from 'react'
import { Link as RouterLink } from 'react-router-dom'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Alert,
  Box,
  Button,
  Checkbox,
  FormControlLabel,
  Link,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import MarkEmailReadRoundedIcon from '@mui/icons-material/MarkEmailReadRounded'
import AuthShell from '../../components/auth/AuthShell'
import PasswordField from '../../components/auth/PasswordField'
import PasswordStrength from '../../components/auth/PasswordStrength'
import { authService } from '../../services/authService'
import { apiMessage } from '../../services/api'
import { PASSWORD_MESSAGE, PASSWORD_PATTERN } from '../../utils/password'

// Administrator is deliberately absent: privileged accounts are created by an
// existing administrator, never through the public form.
const REQUESTABLE_ROLES = [
  { value: 'RECEPTION', label: 'Reception', hint: 'Front desk, bookings, check-in and billing' },
  { value: 'HOUSEKEEPING', label: 'Housekeeping', hint: 'Cleaning tasks and maintenance reports' },
  { value: 'PURCHASE', label: 'Purchase', hint: 'Amenities, vendors and purchase orders' },
]

const schema = z
  .object({
    fullName: z.string().min(2, 'Enter your full name').max(120),
    username: z
      .string()
      .min(4, 'Use at least 4 characters')
      .max(50, 'Use at most 50 characters')
      .regex(/^[A-Za-z0-9._-]+$/, 'Letters, digits, dots, dashes and underscores only'),
    email: z.string().email('Enter a valid email'),
    phone: z
      .string()
      .regex(/^[0-9+()\-\s]{7,20}$/, 'Enter a valid phone number'),
    password: z.string().regex(PASSWORD_PATTERN, PASSWORD_MESSAGE),
    confirmPassword: z.string().min(1, 'Confirm your password'),
    requestedRole: z.enum(['RECEPTION', 'HOUSEKEEPING', 'PURCHASE']),
    terms: z.literal(true, { errorMap: () => ({ message: 'Accept the staff terms to continue' }) }),
  })
  .refine((values) => values.password === values.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })

export default function SignupPage() {
  const [error, setError] = useState('')
  const [created, setCreated] = useState(null)

  const {
    control,
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    watch,
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      fullName: '',
      username: '',
      email: '',
      phone: '',
      password: '',
      confirmPassword: '',
      requestedRole: 'RECEPTION',
      terms: false,
    },
  })

  const password = watch('password')

  const onSubmit = async (values) => {
    setError('')
    try {
      const user = await authService.signup({
        fullName: values.fullName.trim(),
        username: values.username.trim(),
        email: values.email.trim(),
        phone: values.phone.trim(),
        password: values.password,
        confirmPassword: values.confirmPassword,
        requestedRole: values.requestedRole,
      })
      setCreated(user)
    } catch (err) {
      setError(apiMessage(err, 'Could not create the account. Please try again.'))
    }
  }

  if (created) {
    return (
      <AuthShell
        title="Registration submitted"
        subtitle="Your account is waiting for administrator approval."
        footer={
          <Link component={RouterLink} to="/login" variant="body2" sx={{ fontWeight: 700 }}>
            Back to sign in
          </Link>
        }
      >
        <Alert severity="success" icon={<MarkEmailReadRoundedIcon />} sx={{ borderRadius: 2 }}>
          Thanks, {created.fullName}. Your request for the{' '}
          <strong>{REQUESTABLE_ROLES.find((role) => role.value === created.roles?.[0])?.label || 'staff'}</strong>{' '}
          role was sent to the hotel administrator.
        </Alert>
        <Stack spacing={1} sx={{ mt: 3 }}>
          <Typography variant="body2" color="text.secondary">
            You can sign in as soon as an administrator approves <strong>{created.username}</strong>.
            Until then, sign-in attempts will be refused.
          </Typography>
          <Typography variant="caption" color="text.secondary">
            Account status: {created.accountStatus || 'PENDING'}
          </Typography>
        </Stack>
      </AuthShell>
    )
  }

  return (
    <AuthShell
      title="Create a staff account"
      subtitle="For hotel employees. An administrator approves every request before the first sign-in."
      maxWidth={470}
      footer={
        <Typography variant="body2" color="text.secondary">
          Already have an account?{' '}
          <Link component={RouterLink} to="/login" sx={{ fontWeight: 700 }}>
            Sign in
          </Link>
        </Typography>
      }
    >
      {error ? (
        <Alert severity="error" sx={{ mb: 2.5, borderRadius: 2 }}>
          {error}
        </Alert>
      ) : null}

      <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Stack spacing={2}>
          <TextField
            label="Full name"
            {...register('fullName')}
            error={Boolean(errors.fullName)}
            helperText={errors.fullName?.message}
            autoComplete="name"
          />
          <TextField
            label="Username"
            {...register('username')}
            error={Boolean(errors.username)}
            helperText={errors.username?.message}
            autoComplete="username"
          />
          <TextField
            label="Email"
            type="email"
            {...register('email')}
            error={Boolean(errors.email)}
            helperText={errors.email?.message}
            autoComplete="email"
          />
          <TextField
            label="Phone number"
            {...register('phone')}
            error={Boolean(errors.phone)}
            helperText={errors.phone?.message}
            autoComplete="tel"
          />
          <Controller
            name="password"
            control={control}
            render={({ field, fieldState }) => (
              <PasswordField
                {...field}
                label="Password"
                autoComplete="new-password"
                error={fieldState.error}
                helperText={fieldState.error ? PASSWORD_MESSAGE : undefined}
              />
            )}
          />
          <PasswordStrength password={password} />
          <Controller
            name="confirmPassword"
            control={control}
            render={({ field, fieldState }) => (
              <PasswordField
                {...field}
                label="Confirm password"
                autoComplete="new-password"
                error={fieldState.error}
                helperText={fieldState.error?.message}
              />
            )}
          />
          <Controller
            name="requestedRole"
            control={control}
            render={({ field }) => (
              <TextField {...field} select label="Requested role" error={Boolean(errors.requestedRole)}>
                {REQUESTABLE_ROLES.map((role) => (
                  <MenuItem key={role.value} value={role.value}>
                    {role.label} — {role.hint}
                  </MenuItem>
                ))}
              </TextField>
            )}
          />
          <Controller
            name="terms"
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
                label={
                  <Typography variant="body2" color={errors.terms ? 'error' : 'text.secondary'}>
                    I confirm I am a StaySphere employee and accept the staff system terms.
                  </Typography>
                }
              />
            )}
          />
          {errors.terms ? (
            <Typography variant="caption" color="error" sx={{ mt: -1.5 }}>
              {errors.terms.message}
            </Typography>
          ) : null}

          <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
            {isSubmitting ? 'Creating account…' : 'Create account'}
          </Button>
        </Stack>
      </Box>
    </AuthShell>
  )
}
