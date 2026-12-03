import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { housekeepingService } from '../../services/housekeepingService'
import { roomService } from '../../services/roomService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PRIORITIES, humanize } from '../../constants'
import { todayISO } from '../../utils/format'

const schema = z.object({
  roomId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select a room'),
  staffId: z.string().optional(),
  taskDescription: z.string().min(3, 'Describe the task').max(400),
  priority: z.string().min(1, 'Select a priority'),
  dueDate: z.string().optional().or(z.literal('')),
  notes: z.string().max(300).optional().or(z.literal('')),
})

export default function TaskForm({ open, onClose, onSaved, task }) {
  const toast = useToast()
  const editing = Boolean(task)
  const [rooms, setRooms] = useState([])
  const [staff, setStaff] = useState([])
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { roomId: '', staffId: '', taskDescription: '', priority: 'MEDIUM', dueDate: todayISO(), notes: '' },
  })

  useEffect(() => {
    if (!open) return
    reset(
      task
        ? {
            roomId: task.roomId,
            staffId: task.staffId || '',
            taskDescription: task.taskDescription,
            priority: task.priority,
            dueDate: task.dueDate || '',
            notes: task.notes || '',
          }
        : { roomId: '', staffId: '', taskDescription: '', priority: 'MEDIUM', dueDate: todayISO(), notes: '' },
    )
    roomService.list({ size: 200, sort: 'roomNumber,asc' }).then((data) => setRooms(data.content)).catch(() => setRooms([]))
    housekeepingService.staff().then(setStaff).catch(() => setStaff([]))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, task])

  const submit = async (values) => {
    const payload = {
      roomId: Number(values.roomId),
      staffId: values.staffId ? Number(values.staffId) : null,
      taskDescription: values.taskDescription,
      priority: values.priority,
      dueDate: values.dueDate || null,
      notes: values.notes || null,
    }
    try {
      if (editing) {
        await housekeepingService.updateTask(task.id, {
          staffId: payload.staffId,
          taskDescription: payload.taskDescription,
          priority: payload.priority,
          dueDate: payload.dueDate,
          notes: payload.notes,
        })
        toast.success('Task updated')
      } else {
        await housekeepingService.createTask(payload)
        toast.success('Task created')
      }
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not save the task'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={editing ? 'Edit task' : 'New cleaning task'}
      subtitle="A room only returns to AVAILABLE after the cleaning task is completed."
      onSubmit={handleSubmit(submit)}
      submitLabel={editing ? 'Save task' : 'Create task'}
      busy={isSubmitting}
    >
      <FieldGrid columns={2}>
        <Controller
          name="roomId"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Room" disabled={editing} error={Boolean(errors.roomId)} helperText={errors.roomId?.message}>
              {rooms.map((room) => (
                <MenuItem key={room.id} value={room.id}>
                  {room.roomNumber} · {room.roomType} · {humanize(room.status)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <Controller
          name="staffId"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Assign to">
              <MenuItem value="">Unassigned</MenuItem>
              {staff.map((member) => (
                <MenuItem key={member.id} value={member.id}>
                  {member.fullName} · {member.designation}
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
        <TextField label="Due date" type="date" {...register('dueDate')} slotProps={{ inputLabel: { shrink: true } }} />
      </FieldGrid>
      <TextField
        label="Task description"
        {...register('taskDescription')}
        fullWidth
        multiline
        minRows={2}
        sx={{ mt: 2 }}
        error={Boolean(errors.taskDescription)}
        helperText={errors.taskDescription?.message}
      />
      <TextField label="Notes" {...register('notes')} fullWidth sx={{ mt: 2 }} />
    </FormDialog>
  )
}
