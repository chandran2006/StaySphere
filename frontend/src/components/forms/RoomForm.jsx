import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { roomService } from '../../services/roomService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { ROOM_STATUSES, humanize } from '../../constants'

const schema = z.object({
  roomNumber: z.string().min(1, 'Room number is required').max(10),
  roomTypeId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select a room type'),
  floorNumber: z.coerce.number().min(0, 'Floor cannot be negative'),
  maxCapacity: z.coerce.number().min(1, 'Capacity must be at least 1').max(8),
  tariff: z.coerce.number().positive('Tariff must be greater than zero'),
  status: z.string().optional(),
  notes: z.string().max(300).optional().or(z.literal('')),
})

export default function RoomForm({ open, onClose, onSaved, room }) {
  const toast = useToast()
  const editing = Boolean(room)
  const [types, setTypes] = useState([])
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { roomNumber: '', roomTypeId: '', floorNumber: 1, maxCapacity: 2, tariff: 2500, status: 'AVAILABLE', notes: '' },
  })

  useEffect(() => {
    if (!open) return
    roomService.types().then(setTypes).catch(() => setTypes([]))
    reset(
      room
        ? {
            roomNumber: room.roomNumber,
            roomTypeId: room.roomTypeId,
            floorNumber: room.floorNumber,
            maxCapacity: room.maxCapacity,
            tariff: Number(room.tariff),
            status: room.status,
            notes: room.notes || '',
          }
        : { roomNumber: '', roomTypeId: '', floorNumber: 1, maxCapacity: 2, tariff: 2500, status: 'AVAILABLE', notes: '' },
    )
  }, [open, room, reset])

  const submit = async (values) => {
    const payload = { ...values, roomTypeId: Number(values.roomTypeId), notes: values.notes || null }
    try {
      if (editing) {
        await roomService.update(room.id, payload)
        toast.success('Room updated')
      } else {
        await roomService.create(payload)
        toast.success('Room added')
      }
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not save the room'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={editing ? `Edit room ${room.roomNumber}` : 'Add room'}
      onSubmit={handleSubmit(submit)}
      submitLabel={editing ? 'Save changes' : 'Add room'}
      busy={isSubmitting}
    >
      <FieldGrid columns={2}>
        <TextField label="Room number" {...register('roomNumber')} error={Boolean(errors.roomNumber)} helperText={errors.roomNumber?.message} />
        <Controller
          name="roomTypeId"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Room type" error={Boolean(errors.roomTypeId)} helperText={errors.roomTypeId?.message}>
              {types.map((type) => (
                <MenuItem key={type.id} value={type.id}>
                  {type.typeName} · {type.maxCapacity} guests
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <TextField label="Floor" type="number" inputProps={{ min: 0 }} {...register('floorNumber')} error={Boolean(errors.floorNumber)} helperText={errors.floorNumber?.message} />
        <TextField label="Maximum capacity" type="number" inputProps={{ min: 1, max: 8 }} {...register('maxCapacity')} error={Boolean(errors.maxCapacity)} helperText={errors.maxCapacity?.message} />
        <TextField label="Tariff (₹ per night)" type="number" inputProps={{ min: 1, step: '0.01' }} {...register('tariff')} error={Boolean(errors.tariff)} helperText={errors.tariff?.message} />
        <Controller
          name="status"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Status">
              {ROOM_STATUSES.map((status) => (
                <MenuItem key={status} value={status}>
                  {humanize(status)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <TextField label="Notes" {...register('notes')} multiline minRows={2} sx={{ gridColumn: { sm: '1 / -1' } }} />
      </FieldGrid>
    </FormDialog>
  )
}
