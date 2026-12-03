import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { authService } from '../../services/authService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { ROLE_LABELS } from '../../constants'

const schema = z.object({
  username: z.string().min(4, 'At least 4 characters').max(50),
  email: z.string().email('Enter a valid email'),
  password: z.string().min(8, 'Use at least 8 characters').max(72),
  fullName: z.string().min(2, 'Full name is required').max(120),
  phone: z.string().max(20).optional().or(z.literal('')),
  role: z.string().min(1, 'Select a role'),
})

export default function UserForm({ open, onClose, onSaved }) {
  const toast = useToast()
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { username: '', email: '', password: '', fullName: '', phone: '', role: 'RECEPTION' },
  })

  useEffect(() => {
    if (!open) return
    reset({ username: '', email: '', password: '', fullName: '', phone: '', role: 'RECEPTION' })
  }, [open, reset])

  const submit = async (values) => {
    try {
      await authService.register({ ...values, phone: values.phone || null })
      toast.success('User account created')
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not create the account'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title="Create user account"
      subtitle="Passwords are hashed with BCrypt and never returned by the API."
      onSubmit={handleSubmit(submit)}
      submitLabel="Create account"
      busy={isSubmitting}
    >
      <FieldGrid columns={2}>
        <TextField label="Username" {...register('username')} error={Boolean(errors.username)} helperText={errors.username?.message} />
        <TextField label="Full name" {...register('fullName')} error={Boolean(errors.fullName)} helperText={errors.fullName?.message} />
        <TextField label="Email" type="email" {...register('email')} error={Boolean(errors.email)} helperText={errors.email?.message} />
        <TextField label="Phone" {...register('phone')} error={Boolean(errors.phone)} helperText={errors.phone?.message} />
        <TextField label="Temporary password" type="password" {...register('password')} error={Boolean(errors.password)} helperText={errors.password?.message} />
        <Controller
          name="role"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Role">
              {Object.entries(ROLE_LABELS).map(([value, label]) => (
                <MenuItem key={value} value={value}>
                  {label}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
      </FieldGrid>
      <Alert severity="info" sx={{ mt: 2 }}>
        Share the temporary password securely; the user can change it from their profile.
      </Alert>
    </FormDialog>
  )
}
