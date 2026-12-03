import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { billingService } from '../../services/billingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PAYMENT_METHODS, humanize } from '../../constants'
import { formatCurrency } from '../../utils/format'

const schema = z.object({
  amount: z.coerce.number().positive('Amount must be greater than zero'),
  method: z.string().min(1, 'Select a payment method'),
  referenceNo: z.string().max(60).optional().or(z.literal('')),
  notes: z.string().max(300).optional().or(z.literal('')),
})

export default function PaymentDialog({ open, onClose, onSaved, bill }) {
  const toast = useToast()
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { amount: 0, method: 'CASH', referenceNo: '', notes: '' },
  })

  useEffect(() => {
    if (!open || !bill) return
    reset({ amount: Number(bill.balanceDue || 0), method: 'CASH', referenceNo: '', notes: '' })
  }, [open, bill, reset])

  if (!bill) return null

  const submit = async (values) => {
    try {
      await billingService.addPayment(bill.id, {
        amount: values.amount,
        method: values.method,
        referenceNo: values.referenceNo || null,
        notes: values.notes || null,
      })
      toast.success('Payment recorded')
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not record the payment'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title="Record payment"
      subtitle={`Invoice ${bill.billNumber} · ${bill.guestName}`}
      onSubmit={handleSubmit(submit)}
      submitLabel="Record payment"
      busy={isSubmitting}
    >
      <Alert severity="info" sx={{ mb: 2 }}>
        Balance due {formatCurrency(bill.balanceDue)}. Card details are never stored; only the payment
        reference is retained.
      </Alert>
      <FieldGrid columns={2}>
        <TextField label="Amount" type="number" inputProps={{ min: 0.01, step: '0.01' }} {...register('amount')} error={Boolean(errors.amount)} helperText={errors.amount?.message} />
        <Controller
          name="method"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Method">
              {PAYMENT_METHODS.map((method) => (
                <MenuItem key={method} value={method}>
                  {humanize(method)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
      </FieldGrid>
      <TextField label="Reference" {...register('referenceNo')} fullWidth sx={{ mt: 2 }} helperText="UPI/card/bank reference (optional)" />
      <TextField label="Notes" {...register('notes')} fullWidth multiline minRows={2} sx={{ mt: 2 }} />
    </FormDialog>
  )
}
