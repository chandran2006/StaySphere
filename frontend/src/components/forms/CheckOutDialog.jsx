import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Alert,
  Box,
  Divider,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { frontDeskService } from '../../services/bookingService'
import { billingService } from '../../services/billingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PAYMENT_METHODS, humanize } from '../../constants'
import { formatCurrency, formatDate } from '../../utils/format'

const schema = z.object({
  method: z.string().min(1, 'Select a payment method'),
  amount: z.coerce.number().min(0, 'Amount cannot be negative'),
  discount: z.coerce.number().min(0, 'Discount cannot be negative'),
  foodCharges: z.coerce.number().min(0, 'Amount cannot be negative'),
  additionalServices: z.coerce.number().min(0, 'Amount cannot be negative'),
  referenceNo: z.string().max(60).optional().or(z.literal('')),
  notes: z.string().max(300).optional().or(z.literal('')),
})

const EMPTY_FORM = {
  method: 'CASH',
  amount: 0,
  discount: 0,
  foodCharges: 0,
  additionalServices: 0,
  referenceNo: '',
  notes: '',
}

export default function CheckOutDialog(props) {
  if (!props.open || !props.booking) return null
  return <CheckOutDialogBody {...props} />
}

function CheckOutDialogBody({ onClose, onSaved, booking }) {
  const toast = useToast()
  const [bill, setBill] = useState(null)
  const [billLoading, setBillLoading] = useState(true)
  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: EMPTY_FORM,
  })

  useEffect(() => {
    let active = true
    billingService
      .list({ search: booking.bookingRef, size: 1 })
      .then(async (data) => {
        if (!active) return
        if (data.content?.length) {
          const existing = await billingService.get(data.content[0].id)
          if (active) setBill(existing)
        }
      })
      .catch(() => {
        if (active) setBill(null)
      })
      .finally(() => {
        if (active) setBillLoading(false)
      })
    return () => {
      active = false
    }
  }, [booking.bookingRef])

  const submit = async (values) => {
    try {
      const result = await frontDeskService.checkOut({
        bookingId: booking.id,
        method: values.method,
        amount: values.amount || null,
        discount: values.discount || null,
        foodCharges: values.foodCharges || null,
        additionalServices: values.additionalServices || null,
        referenceNo: values.referenceNo || null,
        notes: values.notes || null,
      })
      toast.success(`Checked out. Invoice ${result.bill.billNumber} generated.`)
      onSaved?.(result)
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Check-out failed'))
    }
  }

  return (
    <FormDialog
      open
      onClose={onClose}
      title="Check out guest"
      subtitle={`${booking.guestName} · Room ${booking.roomNumber} · ${formatDate(booking.checkOutDate)}`}
      onSubmit={handleSubmit(submit)}
      submitLabel="Check out and settle"
      busy={isSubmitting}
      maxWidth="sm"
    >
      <Box sx={{ p: 2, borderRadius: 2, backgroundColor: '#F8F9FB', border: '1px solid', borderColor: 'divider', mb: 2.5 }}>
        <Stack direction="row" justifyContent="space-between">
          <Typography variant="body2" color="text.secondary">
            Booking
          </Typography>
          <Typography variant="body2" fontWeight={700}>
            {booking.bookingRef}
          </Typography>
        </Stack>
        <Stack direction="row" justifyContent="space-between" sx={{ mt: 0.5 }}>
          <Typography variant="body2" color="text.secondary">
            Room charges ({booking.nights} night(s))
          </Typography>
          <Typography variant="body2" fontWeight={700}>
            {formatCurrency(booking.totalAmount)}
          </Typography>
        </Stack>
        <Divider sx={{ my: 1 }} />
        {billLoading ? (
          <Typography variant="caption">Loading existing invoice…</Typography>
        ) : bill ? (
          <Stack direction="row" justifyContent="space-between">
            <Typography variant="body2" color="text.secondary">
              Existing invoice {bill.billNumber} balance
            </Typography>
            <Typography variant="body2" fontWeight={700}>
              {formatCurrency(bill.balanceDue)}
            </Typography>
          </Stack>
        ) : (
          <Typography variant="caption">
            An invoice will be generated with 12% GST on the total.
          </Typography>
        )}
      </Box>

      {bill && bill.balanceDue > 0 ? (
        <Alert severity="info" sx={{ mb: 2 }}>
          Balance due {formatCurrency(bill.balanceDue)}. Leave the amount as 0 to check out without collecting now.
        </Alert>
      ) : null}

      <FieldGrid columns={2}>
        <TextField label="Food charges" type="number" inputProps={{ min: 0, step: '0.01' }} {...register('foodCharges')} error={Boolean(errors.foodCharges)} helperText={errors.foodCharges?.message} />
        <TextField label="Additional services" type="number" inputProps={{ min: 0, step: '0.01' }} {...register('additionalServices')} error={Boolean(errors.additionalServices)} helperText={errors.additionalServices?.message} />
        <TextField label="Discount" type="number" inputProps={{ min: 0, step: '0.01' }} {...register('discount')} error={Boolean(errors.discount)} helperText={errors.discount?.message} />
        <TextField label="Amount collected now" type="number" inputProps={{ min: 0, step: '0.01' }} {...register('amount')} error={Boolean(errors.amount)} helperText={errors.amount?.message || '0 = no payment collected'} />
        <Controller
          name="method"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Payment method" error={Boolean(errors.method)} helperText={errors.method?.message}>
              {PAYMENT_METHODS.map((method) => (
                <MenuItem key={method} value={method}>
                  {humanize(method)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <TextField label="Payment reference" {...register('referenceNo')} helperText="Card/UPI reference (optional)" />
      </FieldGrid>
      <TextField label="Notes" {...register('notes')} fullWidth multiline minRows={2} sx={{ mt: 2 }} />
    </FormDialog>
  )
}
