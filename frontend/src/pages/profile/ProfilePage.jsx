import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, Button, Divider, Stack, TextField, Typography } from '@mui/material'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import StatusChip from '../../components/common/StatusChip'
import FieldGrid from '../../components/common/FieldGrid'
import { useAuth } from '../../context/auth'
import { authService } from '../../services/authService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { ROLE_LABELS } from '../../constants'
import { formatDateTime } from '../../utils/format'

const schema = z
  .object({
    currentPassword: z.string().min(1, 'Current password is required'),
    newPassword: z.string().min(8, 'Use at least 8 characters').max(72),
    confirmPassword: z.string().min(8, 'Confirm the new password'),
  })
  .refine((values) => values.newPassword === values.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })

export default function ProfilePage() {
  const { user, roles } = useAuth()
  const toast = useToast()
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(schema), defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' } })

  const submit = async (values) => {
    try {
      await authService.changePassword({ currentPassword: values.currentPassword, newPassword: values.newPassword })
      toast.success('Password updated')
      reset({ currentPassword: '', newPassword: '', confirmPassword: '' })
    } catch (error) {
      toast.error(apiMessage(error, 'Could not update the password'))
    }
  }

  return (
    <>
      <PageHeader eyebrow="Account" title="My profile" subtitle="Your account details and password." />

      <Stack direction={{ xs: 'column', md: 'row' }} spacing={2}>
        <SectionCard title="Account" subtitle="Managed by the administrator" sx={{ flex: 1 }}>
          <Stack spacing={1.2}>
            <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Full name</Typography><Typography variant="body2" fontWeight={600}>{user?.fullName}</Typography></Stack>
            <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Username</Typography><Typography variant="body2">{user?.username}</Typography></Stack>
            <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Email</Typography><Typography variant="body2">{user?.email}</Typography></Stack>
            <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Phone</Typography><Typography variant="body2">{user?.phone || '—'}</Typography></Stack>
            <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Roles</Typography><Typography variant="body2">{(roles || []).map((role) => ROLE_LABELS[role] || role).join(', ')}</Typography></Stack>
            <Stack direction="row" justifyContent="space-between" alignItems="center"><Typography variant="body2" color="text.secondary">Status</Typography><StatusChip value={user?.active === false ? 'INACTIVE' : 'ACTIVE'} /></Stack>
            <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Last login</Typography><Typography variant="body2">{user?.lastLoginAt ? formatDateTime(user.lastLoginAt) : '—'}</Typography></Stack>
          </Stack>
          <Divider sx={{ my: 2 }} />
          <Alert severity="info">
            Access is enforced by the Spring Boot API on every request. Signing out revokes this session's token.
          </Alert>
        </SectionCard>

        <SectionCard title="Change password" subtitle="Minimum 8 characters" sx={{ flex: 1 }}>
          <form onSubmit={handleSubmit(submit)} noValidate>
            <FieldGrid columns={1}>
              <TextField label="Current password" type="password" {...register('currentPassword')} error={Boolean(errors.currentPassword)} helperText={errors.currentPassword?.message} autoComplete="current-password" />
              <TextField label="New password" type="password" {...register('newPassword')} error={Boolean(errors.newPassword)} helperText={errors.newPassword?.message} autoComplete="new-password" />
              <TextField label="Confirm new password" type="password" {...register('confirmPassword')} error={Boolean(errors.confirmPassword)} helperText={errors.confirmPassword?.message} autoComplete="new-password" />
            </FieldGrid>
            <Button type="submit" variant="contained" sx={{ mt: 2 }} disabled={isSubmitting}>
              {isSubmitting ? 'Updating…' : 'Update password'}
            </Button>
          </form>
        </SectionCard>
      </Stack>
    </>
  )
}
