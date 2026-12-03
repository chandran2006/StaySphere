import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, Checkbox, FormControlLabel, MenuItem, TextField, Typography } from '@mui/material'
import FormDialog from '../common/FormDialog'
import { bookingService, frontDeskService } from '../../services/bookingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatDate } from '../../utils/format'

const schema = z.object({
  bookingId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select a booking'),
  idVerified: z.literal(true, { errorMap: () => ({ message: 'Identity must be verified' }) }),
  notes: z.string().max(300).optional().or(z.literal('')),
})

export default function CheckInDialog(props) {
  if (!props.open) return null
  return <CheckInDialogBody {...props} />
}

function CheckInDialogBody({ onClose, onSaved, bookings = [], preselectedId }) {
  const toast = useToast()
  const [options, setOptions] = useState(bookings)
  const [loading, setLoading] = useState(bookings.length === 0)
  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { bookingId: preselectedId || '', idVerified: false, notes: '' },
  })

  useEffect(() => {
    if (bookings.length) return undefined
    let active = true
    bookingService
      .list({ status: 'CONFIRMED', size: 100, sort: 'checkInDate,asc' })
      .then((data) => {
        if (active) setOptions(data.content)
      })
      .catch((error) => toast.error(apiMessage(error)))
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [bookings.length, toast])

  const submit = async (values) => {
    try {
      const result = await frontDeskService.checkIn({
        bookingId: Number(values.bookingId),
        idVerified: true,
        notes: values.notes || null,
      })
      toast.success(`Checked in to room ${result.roomNumber}`)
      onSaved?.(result)
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Check-in failed'))
    }
  }

  return (
    <FormDialog
      open
      onClose={onClose}
      title="Check in guest"
      subtitle="Confirm the booking, verify the guest's photo ID and hand over the room key."
      onSubmit={handleSubmit(submit)}
      submitLabel="Check in"
      busy={isSubmitting}
    >
      <Controller
        name="bookingId"
        control={control}
        render={({ field }) => (
          <TextField
            {...field}
            select
            fullWidth
            label={loading ? 'Loading confirmed bookings…' : 'Confirmed booking'}
            error={Boolean(errors.bookingId)}
            helperText={errors.bookingId?.message}
            sx={{ mb: 2 }}
          >
            {options.length === 0 ? <MenuItem value="">No confirmed bookings available</MenuItem> : null}
            {options.map((booking) => (
              <MenuItem key={booking.id} value={booking.id}>
                {booking.bookingRef} · {booking.guestName} · Room {booking.roomNumber} ·{' '}
                {formatDate(booking.checkInDate)}
              </MenuItem>
            ))}
          </TextField>
        )}
      />
      <TextField label="Check-in notes" {...register('notes')} fullWidth multiline minRows={2} />
      <Controller
        name="idVerified"
        control={control}
        render={({ field }) => (
          <FormControlLabel
            sx={{ mt: 1.5 }}
            control={
              <Checkbox
                checked={field.value === true}
                onChange={(event) => field.onChange(event.target.checked)}
              />
            }
            label={<Typography variant="body2">I have verified the guest's government photo ID</Typography>}
          />
        )}
      />
      {errors.idVerified ? (
        <Alert severity="warning" sx={{ mt: 1 }}>
          {errors.idVerified.message}
        </Alert>
      ) : null}
    </FormDialog>
  )
}
