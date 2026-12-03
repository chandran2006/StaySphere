import { useEffect, useMemo, useState } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Alert,
  Autocomplete,
  Box,
  Button,
  CircularProgress,
  Divider,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded'
import CheckCircleRoundedIcon from '@mui/icons-material/CheckCircleRounded'
import FormDialog from '../common/FormDialog'
import FieldGrid from '../common/FieldGrid'
import { bookingService } from '../../services/bookingService'
import { guestService } from '../../services/guestService'
import { roomService } from '../../services/roomService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { addDaysISO, formatCurrency, nightsBetween, todayISO } from '../../utils/format'

const schema = z
  .object({
    guestId: z.union([z.string(), z.number()]).refine((value) => Boolean(value), 'Select a guest'),
    checkInDate: z.string().min(1, 'Check-in date is required'),
    checkOutDate: z.string().min(1, 'Check-out date is required'),
    adults: z.coerce.number().min(1, 'At least one adult').max(10),
    children: z.coerce.number().min(0).max(8),
    roomTypeId: z.string().optional(),
    specialRequests: z.string().max(500).optional().or(z.literal('')),
  })
  .refine((values) => new Date(values.checkOutDate) > new Date(values.checkInDate), {
    message: 'Check-out must be after check-in',
    path: ['checkOutDate'],
  })

export default function BookingForm(props) {
  if (!props.open) return null
  return <BookingFormDialog {...props} />
}

function BookingFormDialog({ open, onClose, onSaved, preselectedRoomId }) {
  const toast = useToast()
  const [guests, setGuests] = useState([])
  const [roomTypes, setRoomTypes] = useState([])
  const [availability, setAvailability] = useState(null)
  const [searching, setSearching] = useState(false)
  const [selectedRoom, setSelectedRoom] = useState(null)
  const [quote, setQuote] = useState(null)
  const [quoteLoading, setQuoteLoading] = useState(false)
  const [searchError, setSearchError] = useState('')

  const {
    register,
    control,
    handleSubmit,
    getValues,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      guestId: '',
      checkInDate: todayISO(),
      checkOutDate: addDaysISO(2),
      adults: 2,
      children: 0,
      roomTypeId: '',
      specialRequests: '',
    },
  })

  const [checkInDate, checkOutDate] = useWatch({
    control,
    name: ['checkInDate', 'checkOutDate'],
  })

  useEffect(() => {
    let active = true
    guestService
      .list({ size: 200, active: true, sort: 'firstName,asc' })
      .then((data) => {
        if (active) setGuests(data.content)
      })
      .catch(() => {
        if (active) setGuests([])
      })
    roomService
      .types()
      .then((data) => {
        if (active) setRoomTypes(data)
      })
      .catch(() => {
        if (active) setRoomTypes([])
      })
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    if (!selectedRoom || !checkInDate || !checkOutDate) return undefined
    let active = true
    // Defer the spinner to a microtask so the effect itself commits no state.
    Promise.resolve().then(() => {
      if (active) setQuoteLoading(true)
    })
    bookingService
      .quote({ roomId: selectedRoom.id, checkIn: checkInDate, checkOut: checkOutDate })
      .then((data) => {
        if (active) setQuote(data)
      })
      .catch(() => {
        if (active) setQuote(null)
      })
      .finally(() => {
        if (active) setQuoteLoading(false)
      })
    return () => {
      active = false
    }
  }, [selectedRoom, checkInDate, checkOutDate])

  const nights = useMemo(() => nightsBetween(checkInDate, checkOutDate), [checkInDate, checkOutDate])

  const searchAvailability = async () => {
    setSearchError('')
    setSelectedRoom(null)
    setQuote(null)
    const values = getValues()
    if (!values.checkInDate || !values.checkOutDate || nights <= 0) {
      setSearchError('Choose valid check-in and check-out dates first')
      return
    }
    setSearching(true)
    try {
      const data = await roomService.availability({
        checkIn: values.checkInDate,
        checkOut: values.checkOutDate,
        roomTypeId: values.roomTypeId || undefined,
      })
      setAvailability(data)
      if (preselectedRoomId) {
        const preselected = data.rooms.find((room) => room.id === Number(preselectedRoomId))
        if (preselected) setSelectedRoom(preselected)
      }
    } catch (error) {
      setSearchError(apiMessage(error, 'Could not check availability'))
    } finally {
      setSearching(false)
    }
  }

  const submit = async (values) => {
    if (!selectedRoom) {
      setSearchError('Select an available room before confirming the booking')
      return
    }
    try {
      const booking = await bookingService.create({
        guestId: Number(values.guestId),
        roomId: selectedRoom.id,
        checkInDate: values.checkInDate,
        checkOutDate: values.checkOutDate,
        adults: values.adults,
        children: values.children,
        specialRequests: values.specialRequests || null,
      })
      toast.success(`Booking ${booking.bookingRef} confirmed`)
      onSaved?.(booking)
      onClose()
    } catch (error) {
      setSearchError(apiMessage(error, 'Booking failed'))
    }
  }

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title="New reservation"
      subtitle="Availability and double-booking checks are enforced by the server at confirmation."
      onSubmit={handleSubmit(submit)}
      submitLabel={selectedRoom ? `Confirm ${formatCurrency(quote?.totalAmount || 0)}` : 'Confirm booking'}
      busy={isSubmitting}
      maxWidth="md"
      disableSubmit={!selectedRoom}
    >
      <Controller
        name="guestId"
        control={control}
        render={({ field }) => (
          <Autocomplete
            options={guests}
            getOptionLabel={(option) => `${option.fullName} · ${option.phone}`}
            value={guests.find((guest) => guest.id === Number(field.value)) || null}
            onChange={(_, value) => field.onChange(value ? value.id : '')}
            renderInput={(params) => (
              <TextField
                {...params}
                label="Guest"
                placeholder="Search registered guests"
                error={Boolean(errors.guestId)}
                helperText={errors.guestId?.message || 'Guest must be registered first'}
              />
            )}
            sx={{ mb: 2.5 }}
          />
        )}
      />

      <FieldGrid columns={2}>
        <TextField
          label="Check-in"
          type="date"
          {...register('checkInDate')}
          slotProps={{ inputLabel: { shrink: true } }}
          error={Boolean(errors.checkInDate)}
          helperText={errors.checkInDate?.message}
        />
        <TextField
          label="Check-out"
          type="date"
          {...register('checkOutDate')}
          slotProps={{ inputLabel: { shrink: true } }}
          error={Boolean(errors.checkOutDate)}
          helperText={errors.checkOutDate?.message}
        />
        <TextField label="Adults" type="number" inputProps={{ min: 1, max: 10 }} {...register('adults')} error={Boolean(errors.adults)} helperText={errors.adults?.message} />
        <TextField label="Children" type="number" inputProps={{ min: 0, max: 8 }} {...register('children')} error={Boolean(errors.children)} helperText={errors.children?.message} />
        <Controller
          name="roomTypeId"
          control={control}
          render={({ field }) => (
            <TextField {...field} select label="Room type">
              <MenuItem value="">Any room type</MenuItem>
              {roomTypes.map((type) => (
                <MenuItem key={type.id} value={String(type.id)}>
                  {type.typeName} · {formatCurrency(type.baseTariff)}
                </MenuItem>
              ))}
            </TextField>
          )}
        />
        <Box sx={{ display: 'flex', alignItems: 'center' }}>
          <Button
            variant="outlined"
            startIcon={searching ? <CircularProgress size={16} /> : <EventAvailableRoundedIcon />}
            onClick={searchAvailability}
            disabled={searching}
            fullWidth
          >
            {searching ? 'Checking…' : `Check availability (${nights} night${nights === 1 ? '' : 's'})`}
          </Button>
        </Box>
      </FieldGrid>

      <TextField
        label="Special requests"
        {...register('specialRequests')}
        fullWidth
        sx={{ mt: 2 }}
        placeholder="Late arrival, high floor, extra bed…"
      />

      {searchError ? (
        <Alert severity="error" sx={{ mt: 2 }}>
          {searchError}
        </Alert>
      ) : null}

      {availability ? (
        <Box sx={{ mt: 2.5 }}>
          <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.25 }}>
            <Typography variant="h5">
              {availability.totalAvailable} room{availability.totalAvailable === 1 ? '' : 's'} available
            </Typography>
            <Typography variant="caption">
              {availability.checkIn} → {availability.checkOut}
            </Typography>
          </Stack>
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0,1fr))' },
              gap: 1.25,
              maxHeight: 240,
              overflowY: 'auto',
              pr: 0.5,
            }}
          >
            {availability.rooms.length === 0 ? (
              <Alert severity="warning" sx={{ gridColumn: '1 / -1' }}>
                No rooms of this type are free for the selected dates. Try different dates or another room type.
              </Alert>
            ) : (
              availability.rooms.map((room) => {
                const selected = selectedRoom?.id === room.id
                return (
                  <Box
                    key={room.id}
                    onClick={() => setSelectedRoom(room)}
                    role="button"
                    tabIndex={0}
                    onKeyDown={(event) => {
                      if (event.key === 'Enter' || event.key === ' ') setSelectedRoom(room)
                    }}
                    sx={{
                      p: 1.5,
                      borderRadius: 2,
                      border: '1px solid',
                      borderColor: selected ? 'secondary.main' : 'divider',
                      backgroundColor: selected ? 'rgba(201,162,39,0.08)' : '#fff',
                      cursor: 'pointer',
                      transition: 'all 120ms ease',
                      '&:hover': { borderColor: 'secondary.main' },
                    }}
                  >
                    <Stack direction="row" justifyContent="space-between" alignItems="center">
                      <Typography sx={{ fontWeight: 700 }}>Room {room.roomNumber}</Typography>
                      {selected ? <CheckCircleRoundedIcon fontSize="small" color="secondary" /> : null}
                    </Stack>
                    <Typography variant="caption" sx={{ display: 'block' }}>
                      {room.roomType} · Floor {room.floorNumber} · up to {room.maxCapacity} guests
                    </Typography>
                    <Typography variant="body2" sx={{ mt: 0.5, fontWeight: 600, color: 'primary.main' }}>
                      {formatCurrency(room.tariff)} base / night
                    </Typography>
                  </Box>
                )
              })
            )}
          </Box>
        </Box>
      ) : null}

      {selectedRoom ? (
        <Box sx={{ mt: 2.5, p: 2, borderRadius: 2, border: '1px dashed', borderColor: 'secondary.main', backgroundColor: '#FFFDF6' }}>
          {quoteLoading ? (
            <Typography variant="body2">Calculating seasonal tariff…</Typography>
          ) : quote ? (
            <>
              <Stack direction="row" justifyContent="space-between">
                <Typography variant="body2">
                  {quote.seasonName} · multiplier {quote.multiplier}
                </Typography>
                <Typography variant="body2" fontWeight={700}>
                  Room {selectedRoom.roomNumber}
                </Typography>
              </Stack>
              <Divider sx={{ my: 1 }} />
              <Stack direction="row" justifyContent="space-between">
                <Typography variant="body2" color="text.secondary">
                  Average nightly tariff × {quote.nights} night(s)
                </Typography>
                <Typography variant="body2">
                  {formatCurrency(quote.nightlyTariff)} × {quote.nights}
                </Typography>
              </Stack>
              <Stack direction="row" justifyContent="space-between" sx={{ mt: 0.5 }}>
                <Typography variant="h5">Total (before tax)</Typography>
                <Typography variant="h5" color="secondary.dark">
                  {formatCurrency(quote.totalAmount)}
                </Typography>
              </Stack>
            </>
          ) : (
            <Typography variant="body2">Tariff unavailable for the selected dates.</Typography>
          )}
        </Box>
      ) : null}
    </FormDialog>
  )
}
