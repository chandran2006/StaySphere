import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Checkbox, FormControlLabel, MenuItem, TextField, Typography } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { housekeepingService } from '../../services/housekeepingService'
import { roomService } from '../../services/roomService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PRIORITIES, humanize } from '../../constants'

const schema = z.object({
  roomId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select a room'),
  issueDescription: z.string().min(5, 'Describe the issue').max(500),
  priority: z.string().min(1, 'Select a priority'),
  takeRoomOutOfService: z.boolean(),
})

export default function MaintenanceForm({ open, onClose, onSaved }) {
  const toast = useToast()
  const [rooms, setRooms] = useState([])
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { roomId: '', issueDescription: '', priority: 'MEDIUM', takeRoomOutOfService: true },
  })

  useEffect(() => {
    if (!open) return
    reset({ roomId: '', issueDescription: '', priority: 'MEDIUM', takeRoomOutOfService: true })
    roomService.list({ size: 200, sort: 'roomNumber,asc' }).then((data) => setRooms(data.content)).catch(() => setRooms([]))
  }, [open, reset])

  const submit = async (values) => {
    try {
      await housekeepingService.reportMaintenance({
        roomId: Number(values.roomId),
        issueDescription: values.issueDescription,
        priority: values.priority,
        takeRoomOutOfService: values.takeRoomOutOfService,
      })
      toast.success('Maintenance request reported')
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not report the issue'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title="Report maintenance issue"
      subtitle="The room is blocked for sale until the issue is resolved and re-cleaned."
      onSubmit={handleSubmit(submit)}
      submitLabel="Report issue"
      busy={isSubmitting}
    >
      <FieldGrid columns={2}>
        <Controller
          name="roomId"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Room" error={Boolean(errors.roomId)} helperText={errors.roomId?.message}>
              {rooms.map((room) => (
                <MenuItem key={room.id} value={room.id}>
                  {room.roomNumber} · {room.roomType} · {humanize(room.status)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <Controller
          name="priority"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Priority">
              {PRIORITIES.map((priority) => (
                <MenuItem key={priority} value={priority}>
                  {humanize(priority)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
      </FieldGrid>
      <TextField
        label="Issue description"
        {...register('issueDescription')}
        fullWidth
        multiline
        minRows={3}
        sx={{ mt: 2 }}
        error={Boolean(errors.issueDescription)}
        helperText={errors.issueDescription?.message}
      />
      <Controller
        name="takeRoomOutOfService"
        control={control}
        render={({ field }) => (
          <FormControlLabel
            sx={{ mt: 1.5 }}
            control={
              <Checkbox checked={field.value} onChange={(event) => field.onChange(event.target.checked)} />
            }
            label={<Typography variant="body2">Take the room out of service immediately</Typography>}
          />
        )}
      />
    </FormDialog>
  )
}
