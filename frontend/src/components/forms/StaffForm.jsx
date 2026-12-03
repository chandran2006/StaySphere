import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Checkbox, FormControlLabel, MenuItem, TextField, Typography } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { staffService } from '../../services/staffService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { todayISO } from '../../utils/format'

const schema = z.object({
  staffCode: z.string().min(1, 'Staff code is required').max(20),
  firstName: z.string().min(1, 'First name is required').max(60),
  lastName: z.string().min(1, 'Last name is required').max(60),
  phone: z.string().min(7, 'Enter a valid phone').max(20),
  email: z.string().email('Enter a valid email').optional().or(z.literal('')),
  designation: z.string().min(2, 'Designation is required').max(60),
  department: z.string().min(2, 'Department is required').max(40),
  shift: z.string().optional().or(z.literal('')),
  joinedOn: z.string().optional().or(z.literal('')),
  active: z.boolean(),
})

const DEPARTMENTS = ['Front Office', 'Housekeeping', 'Maintenance', 'Purchase', 'Food & Beverage']
const SHIFTS = ['Morning', 'Evening', 'Night', 'General']

export default function StaffForm({ open, onClose, onSaved, member }) {
  const toast = useToast()
  const editing = Boolean(member)
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      staffCode: '',
      firstName: '',
      lastName: '',
      phone: '',
      email: '',
      designation: '',
      department: 'Housekeeping',
      shift: 'Morning',
      joinedOn: todayISO(),
      active: true,
    },
  })

  useEffect(() => {
    if (!open) return
    reset(
      member
        ? {
            staffCode: member.staffCode,
            firstName: member.firstName,
            lastName: member.lastName,
            phone: member.phone,
            email: member.email || '',
            designation: member.designation,
            department: member.department,
            shift: member.shift || '',
            joinedOn: member.joinedOn || todayISO(),
            active: member.active,
          }
        : {
            staffCode: '',
            firstName: '',
            lastName: '',
            phone: '',
            email: '',
            designation: '',
            department: 'Housekeeping',
            shift: 'Morning',
            joinedOn: todayISO(),
            active: true,
          },
    )
  }, [open, member, reset])

  const submit = async (values) => {
    const payload = {
      ...values,
      email: values.email || null,
      shift: values.shift || null,
      joinedOn: values.joinedOn || null,
    }
    try {
      if (editing) {
        await staffService.update(member.id, payload)
        toast.success('Staff record updated')
      } else {
        await staffService.create(payload)
        toast.success('Staff member added')
      }
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not save the staff member'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={editing ? 'Edit staff member' : 'Add staff member'}
      onSubmit={handleSubmit(submit)}
      submitLabel={editing ? 'Save changes' : 'Add staff'}
      busy={isSubmitting}
      maxWidth="sm"
    >
      <FieldGrid columns={2}>
        <TextField label="Staff code" {...register('staffCode')} error={Boolean(errors.staffCode)} helperText={errors.staffCode?.message} />
        <TextField label="Designation" {...register('designation')} error={Boolean(errors.designation)} helperText={errors.designation?.message} />
        <TextField label="First name" {...register('firstName')} error={Boolean(errors.firstName)} helperText={errors.firstName?.message} />
        <TextField label="Last name" {...register('lastName')} error={Boolean(errors.lastName)} helperText={errors.lastName?.message} />
        <TextField label="Phone" {...register('phone')} error={Boolean(errors.phone)} helperText={errors.phone?.message} />
        <TextField label="Email" type="email" {...register('email')} error={Boolean(errors.email)} helperText={errors.email?.message} />
        <Controller
          name="department"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Department">
              {DEPARTMENTS.map((department) => (
                <MenuItem key={department} value={department}>
                  {department}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <Controller
          name="shift"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Shift">
              <MenuItem value="">Not set</MenuItem>
              {SHIFTS.map((shift) => (
                <MenuItem key={shift} value={shift}>
                  {shift}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <TextField label="Joined on" type="date" {...register('joinedOn')} slotProps={{ inputLabel: { shrink: true } }} />
        <Controller
          name="active"
          control={control}
          render={({ field }) => (
            <FormControlLabel
              control={<Checkbox checked={field.value} onChange={(event) => field.onChange(event.target.checked)} />}
              label={<Typography variant="body2">Active employee</Typography>}
              sx={{ mt: 1 }}
            />
          )}
        />
      </FieldGrid>
    </FormDialog>
  )
}
