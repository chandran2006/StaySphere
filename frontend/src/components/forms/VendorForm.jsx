import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { vendorService } from '../../services/vendorService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'

const schema = z.object({
  vendorName: z.string().min(2, 'Vendor name is required').max(120),
  contactPerson: z.string().min(2, 'Contact person is required').max(100),
  phone: z.string().min(7, 'Enter a valid phone').max(20),
  email: z.string().email('Enter a valid email').optional().or(z.literal('')),
  address: z.string().max(300).optional().or(z.literal('')),
  status: z.string().optional(),
})

export default function VendorForm({ open, onClose, onSaved, vendor }) {
  const toast = useToast()
  const editing = Boolean(vendor)
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { vendorName: '', contactPerson: '', phone: '', email: '', address: '', status: 'ACTIVE' },
  })

  useEffect(() => {
    if (!open) return
    reset(
      vendor
        ? {
            vendorName: vendor.vendorName,
            contactPerson: vendor.contactPerson,
            phone: vendor.phone,
            email: vendor.email || '',
            address: vendor.address || '',
            status: vendor.status,
          }
        : { vendorName: '', contactPerson: '', phone: '', email: '', address: '', status: 'ACTIVE' },
    )
  }, [open, vendor, reset])

  const submit = async (values) => {
    const payload = { ...values, email: values.email || null, address: values.address || null }
    try {
      if (editing) {
        await vendorService.update(vendor.id, payload)
        toast.success('Vendor updated')
      } else {
        await vendorService.create(payload)
        toast.success('Vendor added')
      }
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not save the vendor'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={editing ? 'Edit vendor' : 'Add vendor'}
      onSubmit={handleSubmit(submit)}
      submitLabel={editing ? 'Save changes' : 'Add vendor'}
      busy={isSubmitting}
    >
      <FieldGrid columns={2}>
        <TextField label="Vendor name" {...register('vendorName')} error={Boolean(errors.vendorName)} helperText={errors.vendorName?.message} sx={{ gridColumn: { sm: '1 / -1' } }} />
        <TextField label="Contact person" {...register('contactPerson')} error={Boolean(errors.contactPerson)} helperText={errors.contactPerson?.message} />
        <TextField label="Phone" {...register('phone')} error={Boolean(errors.phone)} helperText={errors.phone?.message} />
        <TextField label="Email" type="email" {...register('email')} error={Boolean(errors.email)} helperText={errors.email?.message} />
        <Controller
          name="status"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Status">
              <MenuItem value="ACTIVE">Active</MenuItem>
              <MenuItem value="INACTIVE">Inactive</MenuItem>
            </TextField>
          )}
        />
        <TextField label="Address" {...register('address')} multiline minRows={2} sx={{ gridColumn: { sm: '1 / -1' } }} />
      </FieldGrid>
    </FormDialog>
  )
}
