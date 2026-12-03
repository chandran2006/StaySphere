import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Alert, MenuItem, TextField } from '@mui/material'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { inventoryService } from '../../services/inventoryService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'

const schema = z.object({
  amenityName: z.string().min(2, 'Name is required').max(80),
  unit: z.string().min(1, 'Unit is required').max(20),
  stockQuantity: z.coerce.number().min(0, 'Stock cannot be negative'),
  reorderLevel: z.coerce.number().min(0, 'Reorder level cannot be negative'),
  unitCost: z.coerce.number().min(0, 'Unit cost cannot be negative'),
})

const UNITS = ['Piece', 'Box', 'Bottle', 'Litre', 'Roll', 'Kit', 'Pair', 'Kg']

export default function AmenityForm({ open, onClose, onSaved, amenity }) {
  const toast = useToast()
  const editing = Boolean(amenity)
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { amenityName: '', unit: 'Piece', stockQuantity: 0, reorderLevel: 0, unitCost: 0 },
  })

  useEffect(() => {
    if (!open) return
    reset(
      amenity
        ? {
            amenityName: amenity.amenityName,
            unit: amenity.unit,
            stockQuantity: Number(amenity.stockQuantity),
            reorderLevel: Number(amenity.reorderLevel),
            unitCost: Number(amenity.unitCost),
          }
        : { amenityName: '', unit: 'Piece', stockQuantity: 0, reorderLevel: 0, unitCost: 0 },
    )
  }, [open, amenity, reset])

  const submit = async (values) => {
    try {
      if (editing) {
        await inventoryService.updateAmenity(amenity.id, values)
        toast.success('Amenity updated')
      } else {
        await inventoryService.createAmenity(values)
        toast.success('Amenity added')
      }
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not save the amenity'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={editing ? 'Edit amenity' : 'Add amenity'}
      subtitle={editing ? 'Stock changes are recorded through stock-in and stock-out.' : undefined}
      onSubmit={handleSubmit(submit)}
      submitLabel={editing ? 'Save changes' : 'Add amenity'}
      busy={isSubmitting}
    >
      <FieldGrid columns={2}>
        <TextField
          label="Amenity name"
          {...register('amenityName')}
          error={Boolean(errors.amenityName)}
          helperText={errors.amenityName?.message}
          sx={{ gridColumn: { sm: '1 / -1' } }}
        />
        <Controller
          name="unit"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Unit">
              {UNITS.map((unit) => (
                <MenuItem key={unit} value={unit}>
                  {unit}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <TextField
          label="Stock quantity"
          type="number"
          inputProps={{ min: 0, step: '0.01' }}
          {...register('stockQuantity')}
          disabled={editing}
          helperText={editing ? 'Use stock-in/out to adjust' : undefined}
          error={Boolean(errors.stockQuantity)}
        />
        <TextField label="Reorder level" type="number" inputProps={{ min: 0, step: '0.01' }} {...register('reorderLevel')} error={Boolean(errors.reorderLevel)} helperText={errors.reorderLevel?.message} />
        <TextField label="Unit cost (₹)" type="number" inputProps={{ min: 0, step: '0.01' }} {...register('unitCost')} error={Boolean(errors.unitCost)} helperText={errors.unitCost?.message} />
      </FieldGrid>
      {!editing ? (
        <Alert severity="info" sx={{ mt: 2 }}>
          Opening stock is recorded as the first inventory transaction automatically.
        </Alert>
      ) : null}
    </FormDialog>
  )
}
