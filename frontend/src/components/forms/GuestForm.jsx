import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { guestService } from '../../services/guestService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { ID_PROOF_TYPES, humanize } from '../../constants'

const schema = z.object({
  firstName: z.string().min(1, 'First name is required').max(60),
  lastName: z.string().min(1, 'Last name is required').max(60),
  email: z.string().min(1, 'Email is required').email('Enter a valid email'),
  phone: z.string().min(7, 'Enter a valid phone number').max(20),
  address: z.string().max(300).optional().or(z.literal('')),
  idProofType: z.string().optional(),
  idProofNumber: z.string().max(40).optional().or(z.literal('')),
})

const empty = {
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  address: '',
  idProofType: '',
  idProofNumber: '',
}

export default function GuestForm({ open, onClose, onSaved, guest }) {
  const toast = useToast()
  const editing = Boolean(guest)
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(schema), defaultValues: empty })

  useEffect(() => {
    if (!open) return
    reset(
      guest
        ? {
            firstName: guest.firstName,
            lastName: guest.lastName,
            email: guest.email,
            phone: guest.phone,
            address: guest.address || '',
            idProofType: guest.idProofType || '',
            idProofNumber: guest.idProofNumber || '',
          }
        : empty,
    )
  }, [open, guest, reset])

  const submit = async (values) => {
    const payload = {
      ...values,
      address: values.address || null,
      idProofType: values.idProofType || null,
      idProofNumber: values.idProofNumber || null,
    }
    try {
      const saved = editing ? await guestService.update(guest.id, payload) : await guestService.create(payload)
      toast.success(editing ? 'Guest updated' : 'Guest registered')
      onSaved?.(saved)
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not save the guest'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={editing ? 'Edit guest' : 'Register guest'}
      subtitle="Identity details are required at check-in under hotel policy."
      onSubmit={handleSubmit(submit)}
      submitLabel={editing ? 'Save changes' : 'Register guest'}
      busy={isSubmitting}
      maxWidth="sm"
    >
      <FieldGrid columns={2}>
        <TextField label="First name" {...register('firstName')} error={Boolean(errors.firstName)} helperText={errors.firstName?.message} />
        <TextField label="Last name" {...register('lastName')} error={Boolean(errors.lastName)} helperText={errors.lastName?.message} />
        <TextField label="Email" type="email" {...register('email')} error={Boolean(errors.email)} helperText={errors.email?.message} />
        <TextField label="Phone" {...register('phone')} error={Boolean(errors.phone)} helperText={errors.phone?.message} />
        <Controller
          name="idProofType"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="ID proof type">
            <MenuItem value="">Not captured</MenuItem>
            {ID_PROOF_TYPES.map((type) => (
              <MenuItem key={type} value={type}>
                {humanize(type)}
              </MenuItem>
            ))}
            </TextField>
          )}
        />
        <TextField label="ID proof number" {...register('idProofNumber')} error={Boolean(errors.idProofNumber)} helperText={errors.idProofNumber?.message} />
        <TextField
          label="Address"
          {...register('address')}
          multiline
          minRows={2}
          sx={{ gridColumn: { sm: '1 / -1' } }}
          error={Boolean(errors.address)}
          helperText={errors.address?.message}
        />
      </FieldGrid>
    </FormDialog>
  )
}
