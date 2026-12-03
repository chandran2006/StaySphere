import { useEffect, useState } from 'react'
import { Controller, useFieldArray, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Box,
  Button,
  Checkbox,
  FormControlLabel,
  IconButton,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { purchaseService } from '../../services/purchaseService'
import { vendorService } from '../../services/vendorService'
import { inventoryService } from '../../services/inventoryService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatCurrency } from '../../utils/format'

const schema = z.object({
  vendorId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select a vendor'),
  expectedDeliveryDate: z.string().optional().or(z.literal('')),
  notes: z.string().max(400).optional().or(z.literal('')),
  submit: z.boolean(),
  lines: z
    .array(
      z.object({
        amenityId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select an amenity'),
        quantity: z.coerce.number().positive('Quantity must be positive'),
        unitPrice: z.coerce.number().min(0, 'Price cannot be negative'),
      }),
    )
    .min(1, 'Add at least one line'),
})

export default function PurchaseOrderForm(props) {
  if (!props.open) return null
  return <PurchaseOrderFormDialog {...props} />
}

function PurchaseOrderFormDialog({ onClose, onSaved }) {
  const toast = useToast()
  const [vendors, setVendors] = useState([])
  const [amenities, setAmenities] = useState([])
  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      vendorId: '',
      expectedDeliveryDate: '',
      notes: '',
      submit: false,
      lines: [{ amenityId: '', quantity: 1, unitPrice: 0 }],
    },
  })
  const { fields, append, remove } = useFieldArray({ control, name: 'lines' })
  const watchedLines = useWatch({ control, name: 'lines' }) || []
  const total = watchedLines.reduce(
    (sum, line) => sum + Number(line?.quantity || 0) * Number(line?.unitPrice || 0),
    0,
  )

  useEffect(() => {
    let active = true
    vendorService
      .active()
      .then((data) => {
        if (active) setVendors(data)
      })
      .catch(() => {
        if (active) setVendors([])
      })
    inventoryService
      .amenities({ size: 200, active: true, sort: 'amenityName,asc' })
      .then((data) => {
        if (active) setAmenities(data.content)
      })
      .catch(() => {
        if (active) setAmenities([])
      })
    return () => {
      active = false
    }
  }, [])

  const submit = async (values) => {
    try {
      const created = await purchaseService.create({
        vendorId: Number(values.vendorId),
        expectedDeliveryDate: values.expectedDeliveryDate || null,
        notes: values.notes || null,
        submit: values.submit,
        lines: values.lines.map((line) => ({
          amenityId: Number(line.amenityId),
          quantity: line.quantity,
          unitPrice: line.unitPrice,
        })),
      })
      toast.success(`Purchase order ${created.poNumber} created`)
      onSaved?.(created)
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not create the purchase order'))
    }
  }

  return (
    <FormDialog
      open
      onClose={onClose}
      title="New purchase order"
      subtitle="Stock is only added when the delivery is received against this order."
      onSubmit={handleSubmit(submit)}
      submitLabel="Create purchase order"
      busy={isSubmitting}
      maxWidth="md"
    >
      <FieldGrid columns={2}>
        <Controller
          name="vendorId"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Vendor" error={Boolean(errors.vendorId)} helperText={errors.vendorId?.message}>
              {vendors.map((vendor) => (
                <MenuItem key={vendor.id} value={vendor.id}>
                  {vendor.vendorName}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <TextField
          label="Expected delivery"
          type="date"
          {...register('expectedDeliveryDate')}
          slotProps={{ inputLabel: { shrink: true } }}
        />
      </FieldGrid>

      <Typography variant="h5" sx={{ mt: 2.5, mb: 1 }}>
        Order lines
      </Typography>
      <Stack spacing={1.25}>
        {fields.map((field, index) => (
          <Box
            key={field.id}
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr 1fr auto' },
              gap: 1,
              alignItems: 'start',
            }}
          >
            <Controller
              name={`lines.${index}.amenityId`}
              control={control}
              render={({ field: amenityField }) => (
                <TextField
                  {...amenityField}
                  select
                  label="Amenity"
                  size="small"
                  error={Boolean(errors.lines?.[index]?.amenityId)}
                  helperText={errors.lines?.[index]?.amenityId?.message}
                >
                  {amenities.map((amenity) => (
                    <MenuItem key={amenity.id} value={amenity.id}>
                      {amenity.amenityName} ({amenity.unit})
                    </MenuItem>
                  ))}
                </TextField>
              )}
            />
            <TextField
              label="Quantity"
              type="number"
              size="small"
              inputProps={{ min: 0.01, step: '0.01' }}
              {...register(`lines.${index}.quantity`)}
              error={Boolean(errors.lines?.[index]?.quantity)}
            />
            <TextField
              label="Unit price"
              type="number"
              size="small"
              inputProps={{ min: 0, step: '0.01' }}
              {...register(`lines.${index}.unitPrice`)}
              error={Boolean(errors.lines?.[index]?.unitPrice)}
            />
            <IconButton
              onClick={() => remove(index)}
              disabled={fields.length === 1}
              aria-label="Remove line"
            >
              <DeleteOutlineRoundedIcon fontSize="small" />
            </IconButton>
          </Box>
        ))}
      </Stack>

      <Button
        startIcon={<AddRoundedIcon />}
        onClick={() => append({ amenityId: '', quantity: 1, unitPrice: 0 })}
        sx={{ mt: 1 }}
        size="small"
      >
        Add another item
      </Button>

      <Box sx={{ mt: 2, p: 1.75, borderRadius: 2, backgroundColor: '#F8F9FB', border: '1px solid', borderColor: 'divider' }}>
        <Stack direction="row" justifyContent="space-between">
          <Typography variant="body2" color="text.secondary">
            Order total
          </Typography>
          <Typography variant="h4" color="primary.main">
            {formatCurrency(total)}
          </Typography>
        </Stack>
      </Box>

      <TextField label="Notes" {...register('notes')} fullWidth sx={{ mt: 2 }} multiline minRows={2} />
      <Controller
        name="submit"
        control={control}
        render={({ field }) => (
          <FormControlLabel
            sx={{ mt: 1 }}
            control={<Checkbox checked={field.value} onChange={(event) => field.onChange(event.target.checked)} />}
            label={<Typography variant="body2">Submit for administrator approval immediately</Typography>}
          />
        )}
      />
    </FormDialog>
  )
}
