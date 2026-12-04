import { useState } from 'react'
import { Link as RouterLink } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material'
import AuthShell from '../../components/auth/AuthShell'
import { authService } from '../../services/authService'
import { apiMessage } from '../../services/api'

const schema = z.object({
  email: z.string().email('Enter a valid email'),
})

export default function ForgotPasswordPage() {
  const [error, setError] = useState('')
  const [result, setResult] = useState(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(schema), defaultValues: { email: '' } })

  const onSubmit = async (values) => {
    setError('')
    try {
      const response = await authService.forgotPassword(values.email.trim())
      setResult(response)
    } catch (err) {
      setError(apiMessage(err, 'Could not start the password reset. Please try again.'))
    }
  }

  return (
    <AuthShell
      title="Forgot password"
      subtitle="Enter the email on your staff account and we will start a reset."
      footer={
        <Typography variant="body2" color="text.secondary">
          Remembered it?{' '}
          <Link component={RouterLink} to="/login" sx={{ fontWeight: 700 }}>
            Back to sign in
          </Link>
        </Typography>
      }
    >
      {error ? (
        <Alert severity="error" sx={{ mb: 2.5, borderRadius: 2 }}>
          {error}
        </Alert>
      ) : null}

      {result ? (
        <Stack spacing={2}>
          <Alert severity="success" sx={{ borderRadius: 2 }}>
            {result.message}
          </Alert>
          {result.resetToken ? (
            <>
              <Alert severity="warning" sx={{ borderRadius: 2 }}>
                <strong>Development mode.</strong> Email delivery is not configured, so the reset
                link is shown here instead of being sent. This is disabled in production.
              </Alert>
              <Button
                component={RouterLink}
                to={`/reset-password?token=${encodeURIComponent(result.resetToken)}`}
                variant="contained"
              >
                Continue to reset password
              </Button>
            </>
          ) : (
            <Typography variant="body2" color="text.secondary">
              If the address is registered, an administrator or mail service will deliver the reset
              link shortly. The link can be used once and expires in 30 minutes.
            </Typography>
          )}
        </Stack>
      ) : (
        <Box component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
          <Stack spacing={2}>
            <TextField
              label="Email"
              type="email"
              {...register('email')}
              error={Boolean(errors.email)}
              helperText={errors.email?.message}
              autoComplete="email"
              autoFocus
            />
            <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
              {isSubmitting ? 'Sending…' : 'Send reset link'}
            </Button>
            <Typography variant="caption" color="text.secondary">
              We respond the same way whether or not the address is registered.
            </Typography>
          </Stack>
        </Box>
      )}
    </AuthShell>
  )
}
