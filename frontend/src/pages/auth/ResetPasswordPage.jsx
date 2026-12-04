import { useEffect, useState } from 'react'
import { Link as RouterLink, useSearchParams } from 'react-router-dom'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, Box, Button, CircularProgress, Link, Stack, TextField } from '@mui/material'
import AuthShell from '../../components/auth/AuthShell'
import PasswordField from '../../components/auth/PasswordField'
import PasswordStrength from '../../components/auth/PasswordStrength'
import { authService } from '../../services/authService'
import { apiMessage } from '../../services/api'
import { PASSWORD_MESSAGE, PASSWORD_PATTERN } from '../../utils/password'

const schema = z
  .object({
    token: z.string().min(10, 'Paste the reset token or open the emailed link'),
    newPassword: z.string().regex(PASSWORD_PATTERN, PASSWORD_MESSAGE),
    confirmPassword: z.string().min(1, 'Confirm your new password'),
  })
  .refine((values) => values.newPassword === values.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })

export default function ResetPasswordPage() {
  const [params] = useSearchParams()
  const token = params.get('token') || ''
  const [checking, setChecking] = useState(Boolean(token))
  const [tokenValid, setTokenValid] = useState(!token ? false : true)
  const [error, setError] = useState('')
  const [done, setDone] = useState(false)

  const {
    control,
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    watch,
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { token, newPassword: '', confirmPassword: '' },
  })

  useEffect(() => {
    if (!token) return
    let active = true
    authService
      .verifyResetToken(token)
      .then((result) => {
        if (active) setTokenValid(Boolean(result?.valid))
      })
      .catch(() => {
        if (active) setTokenValid(false)
      })
      .finally(() => {
        if (active) setChecking(false)
      })
    return () => {
      active = false
    }
  }, [token])

  const onSubmit = async (values) => {
    setError('')
    try {
      await authService.resetPassword({
        token: values.token.trim(),
        newPassword: values.newPassword,
        confirmPassword: values.confirmPassword,
      })
      setDone(true)
    } catch (err) {
      setError(apiMessage(err, 'Could not reset the password. Please request a new link.'))
    }
  }

  return (
    <AuthShell
      title="Set a new password"
      subtitle="Reset links are single use and expire 30 minutes after they are issued."
      footer={
        <Link component={RouterLink} to="/login" variant="body2" sx={{ fontWeight: 700 }}>
          Back to sign in
        </Link>
      }
    >
      {checking ? (
        <Stack alignItems="center" sx={{ py: 6 }}>
          <CircularProgress size={26} />
        </Stack>
      ) : done ? (
        <Stack spacing={2}>
          <Alert severity="success" sx={{ borderRadius: 2 }}>
            Your password has been updated. Every previous session and reset link for this account
            is now invalid.
          </Alert>
          <Button component={RouterLink} to="/login" variant="contained" size="large">
            Sign in with the new password
          </Button>
        </Stack>
      ) : (
        <>
          {!tokenValid && token ? (
            <Alert severity="error" sx={{ mb: 2.5, borderRadius: 2 }}>
              This reset link is invalid or has expired. Request a new one from the forgot-password
              page.
            </Alert>
          ) : null}
          {error ? (
            <Alert severity="error" sx={{ mb: 2.5, borderRadius: 2 }}>
              {error}
            </Alert>
          ) : null}

          <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
            <Stack spacing={2}>
              {!token ? (
                <TextField
                  label="Reset token"
                  {...register('token')}
                  error={Boolean(errors.token)}
                  helperText={errors.token?.message}
                  autoFocus
                />
              ) : null}
              <Controller
                name="newPassword"
                control={control}
                render={({ field, fieldState }) => (
                  <PasswordField
                    {...field}
                    label="New password"
                    autoComplete="new-password"
                    error={fieldState.error}
                    helperText={fieldState.error ? PASSWORD_MESSAGE : undefined}
                  />
                )}
              />
              <PasswordStrength password={watch('newPassword')} />
              <Controller
                name="confirmPassword"
                control={control}
                render={({ field, fieldState }) => (
                  <PasswordField
                    {...field}
                    label="Confirm new password"
                    autoComplete="new-password"
                    error={fieldState.error}
                    helperText={fieldState.error?.message}
                  />
                )}
              />
              <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
                {isSubmitting ? 'Updating…' : 'Update password'}
              </Button>
            </Stack>
          </Box>
        </>
      )}
    </AuthShell>
  )
}
