import { useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Drawer,
  IconButton,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import CloseRoundedIcon from '@mui/icons-material/CloseRounded'
import LoginRoundedIcon from '@mui/icons-material/LoginRounded'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import BookingForm from '../../components/forms/BookingForm'
import CheckInDialog from '../../components/forms/CheckInDialog'
import CheckOutDialog from '../../components/forms/CheckOutDialog'
import InvoiceView from '../../components/billing/InvoiceView'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { bookingService } from '../../services/bookingService'
import { billingService } from '../../services/billingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { BOOKING_STATUSES, humanize } from '../../constants'
import { formatCurrency, formatDate, formatDateTime } from '../../utils/format'

function ModifyDialog(props) {
  if (!props.open || !props.booking) return null
  return <ModifyDialogBody {...props} />
}

function ModifyDialogBody({ booking, onClose, onSaved }) {
  const toast = useToast()
  const [values, setValues] = useState({
    checkInDate: booking.checkInDate,
    checkOutDate: booking.checkOutDate,
    adults: booking.adults,
    children: booking.children,
    specialRequests: booking.specialRequests || '',
  })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async () => {
    setBusy(true)
    setError('')
    try {
      await bookingService.modify(booking.id, {
        roomId: booking.roomId,
        checkInDate: values.checkInDate,
        checkOutDate: values.checkOutDate,
        adults: Number(values.adults),
        children: Number(values.children),
        specialRequests: values.specialRequests || null,
      })
      toast.success('Booking updated and re-priced')
      onSaved?.()
      onClose()
    } catch (err) {
      setError(apiMessage(err, 'Could not modify the booking'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} maxWidth="xs" fullWidth>
      <DialogTitle>Modify booking</DialogTitle>
      <DialogContent dividers>
        {error ? <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert> : null}
        <Stack spacing={2}>
          <TextField label="Check-in" type="date" value={values.checkInDate} onChange={(event) => setValues((current) => ({ ...current, checkInDate: event.target.value }))} slotProps={{ inputLabel: { shrink: true } }} />
          <TextField label="Check-out" type="date" value={values.checkOutDate} onChange={(event) => setValues((current) => ({ ...current, checkOutDate: event.target.value }))} slotProps={{ inputLabel: { shrink: true } }} />
          <Stack direction="row" spacing={1.5}>
            <TextField label="Adults" type="number" value={values.adults} onChange={(event) => setValues((current) => ({ ...current, adults: event.target.value }))} fullWidth />
            <TextField label="Children" type="number" value={values.children} onChange={(event) => setValues((current) => ({ ...current, children: event.target.value }))} fullWidth />
          </Stack>
          <TextField label="Special requests" value={values.specialRequests} onChange={(event) => setValues((current) => ({ ...current, specialRequests: event.target.value }))} multiline minRows={2} />
          <Typography variant="caption">Room {booking?.roomNumber} is kept; overlapping dates are rejected by the server.</Typography>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={busy}>{busy ? 'Saving…' : 'Save changes'}</Button>
      </DialogActions>
    </Dialog>
  )
}

function CancelDialog(props) {
  if (!props.open || !props.booking) return null
  return <CancelDialogBody {...props} />
}

function CancelDialogBody({ booking, onClose, onSaved }) {
  const toast = useToast()
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async () => {
    setBusy(true)
    try {
      await bookingService.cancel(booking.id, reason || null)
      toast.success('Booking cancelled')
      onSaved?.()
      onClose()
    } catch (err) {
      toast.error(apiMessage(err, 'Could not cancel the booking'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} maxWidth="xs" fullWidth>
      <DialogTitle>Cancel booking {booking.bookingRef}</DialogTitle>
      <DialogContent dividers>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          Cancelling releases the room for the selected dates. This cannot be undone.
        </Typography>
        <TextField label="Reason" value={reason} onChange={(event) => setReason(event.target.value)} fullWidth multiline minRows={2} />
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Keep booking</Button>
        <Button color="error" variant="contained" onClick={submit} disabled={busy}>{busy ? 'Cancelling…' : 'Cancel booking'}</Button>
      </DialogActions>
    </Dialog>
  )
}

export default function BookingsPage() {
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('checkInDate')
  const [sortDir, setSortDir] = useState('desc')
  const [createOpen, setCreateOpen] = useState(false)
  const [detailsId, setDetailsId] = useState(null)
  const [checkInBooking, setCheckInBooking] = useState(null)
  const [checkOutBooking, setCheckOutBooking] = useState(null)
  const [modifying, setModifying] = useState(null)
  const [cancelling, setCancelling] = useState(null)
  const [invoiceId, setInvoiceId] = useState(null)

  const { data, loading, error, reload } = useApi(
    () =>
      bookingService.list({
        search: debounced || undefined,
        status: status || undefined,
        page,
        size,
        sort: `${sortBy},${sortDir}`,
      }),
    [debounced, status, page, size, sortBy, sortDir],
  )

  const details = useApi(() => bookingService.get(detailsId), [detailsId], { immediate: Boolean(detailsId) })
  const bills = useApi(
    () => billingService.list({ search: details.data?.bookingRef, size: 1 }),
    [details.data?.bookingRef],
    { immediate: Boolean(details.data?.bookingRef) },
  )

  const columns = [
    {
      key: 'bookingRef',
      header: 'Booking',
      sortKey: 'bookingRef',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 700, fontSize: '0.83rem' }}>{row.bookingRef}</Typography>
          <Typography variant="caption">{row.guestName}</Typography>
        </Stack>
      ),
    },
    { key: 'room', header: 'Room', render: (row) => <Stack><Typography variant="body2">{row.roomNumber}</Typography><Typography variant="caption">{row.roomType}</Typography></Stack> },
    {
      key: 'stay',
      header: 'Stay',
      sortKey: 'checkInDate',
      render: (row) => (
        <Stack>
          <Typography variant="body2">{formatDate(row.checkInDate)} → {formatDate(row.checkOutDate)}</Typography>
          <Typography variant="caption">{row.nights} night(s) · {row.adults}A {row.children}C</Typography>
        </Stack>
      ),
    },
    { key: 'status', header: 'Status', sortKey: 'status', render: (row) => <StatusChip value={row.status} /> },
    { key: 'totalAmount', header: 'Total', sortKey: 'totalAmount', align: 'right', render: (row) => formatCurrency(row.totalAmount) },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end" flexWrap="wrap" useFlexGap>
          <Button size="small" onClick={() => setDetailsId(row.id)}>View</Button>
          {row.status === 'CONFIRMED' ? (
            <Button size="small" startIcon={<LoginRoundedIcon fontSize="small" />} onClick={() => setCheckInBooking(row)}>Check in</Button>
          ) : null}
          {row.status === 'CHECKED_IN' ? (
            <Button size="small" startIcon={<LogoutRoundedIcon fontSize="small" />} onClick={() => setCheckOutBooking(row)}>Check out</Button>
          ) : null}
          {(row.status === 'CONFIRMED' || row.status === 'PENDING') ? (
            <>
              <Button size="small" onClick={() => setModifying(row)}>Modify</Button>
              <Button size="small" color="error" onClick={() => setCancelling(row)}>Cancel</Button>
            </>
          ) : null}
        </Stack>
      ),
    },
  ]

  const detailsBill = bills.data?.content?.[0]

  return (
    <>
      <PageHeader
        eyebrow="Front desk"
        title="Bookings"
        subtitle="Every reservation with server-enforced overlap protection."
        actions={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setCreateOpen(true)}>New booking</Button>}
      />

      <SectionCard
        title="Reservations"
        subtitle={`${data?.totalElements ?? 0} booking(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search reference, guest or room" />}
      >
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ mb: 2 }}>
          <TextField select size="small" label="Status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0) }} sx={{ minWidth: 180 }}>
            <MenuItem value="">All statuses</MenuItem>
            {BOOKING_STATUSES.map((option) => (
              <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>
            ))}
          </TextField>
          <Button variant="text" onClick={() => { setStatus(''); setSearch(''); setPage(0) }}>Reset filters</Button>
        </Stack>

        <DataTable
          columns={columns}
          rows={data?.content || []}
          loading={loading}
          error={error}
          onRetry={reload}
          page={page}
          size={size}
          totalElements={data?.totalElements || 0}
          totalPages={data?.totalPages || 1}
          onPageChange={setPage}
          sortBy={sortBy}
          sortDir={sortDir}
          onSortChange={(key, dir) => { setSortBy(key); setSortDir(dir) }}
          emptyTitle="No bookings found"
          emptyMessage="Create a reservation to get started."
          emptyAction={{ label: 'New booking', onClick: () => setCreateOpen(true) }}
        />
      </SectionCard>

      <BookingForm open={createOpen} onClose={() => setCreateOpen(false)} onSaved={reload} />

      <Drawer anchor="right" open={Boolean(detailsId)} onClose={() => setDetailsId(null)} PaperProps={{ sx: { width: { xs: '100%', sm: 460 } } }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ px: 3, py: 2 }}>
          <Typography variant="h3">Booking details</Typography>
          <IconButton onClick={() => setDetailsId(null)} aria-label="Close details"><CloseRoundedIcon fontSize="small" /></IconButton>
        </Stack>
        <Divider />
        <DialogContent sx={{ px: 3 }}>
          {details.data ? (
            <>
              <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
                <Box>
                  <Typography sx={{ fontWeight: 800 }}>{details.data.bookingRef}</Typography>
                  <Typography variant="caption">{formatDateTime(details.data.createdAt)}</Typography>
                </Box>
                <StatusChip value={details.data.status} />
              </Stack>
              <Stack spacing={1.2}>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Guest</Typography><Typography variant="body2" fontWeight={600}>{details.data.guestName}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Phone</Typography><Typography variant="body2">{details.data.guestPhone}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Room</Typography><Typography variant="body2">{details.data.roomNumber} · {details.data.roomType}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Stay</Typography><Typography variant="body2">{formatDate(details.data.checkInDate)} → {formatDate(details.data.checkOutDate)}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Occupancy</Typography><Typography variant="body2">{details.data.adults} adult(s), {details.data.children} child(ren)</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Season</Typography><Typography variant="body2">{details.data.seasonCode || '—'}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Nightly tariff</Typography><Typography variant="body2">{formatCurrency(details.data.nightlyTariff)}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Total</Typography><Typography variant="body2" fontWeight={700}>{formatCurrency(details.data.totalAmount)}</Typography></Stack>
              </Stack>
              {details.data.specialRequests ? (
                <Alert severity="info" sx={{ mt: 2 }}>{details.data.specialRequests}</Alert>
              ) : null}
              {detailsBill ? (
                <Button
                  fullWidth
                  variant="outlined"
                  sx={{ mt: 2 }}
                  onClick={() => setInvoiceId(detailsBill.id)}
                >
                  View invoice {detailsBill.billNumber}
                </Button>
              ) : null}
            </>
          ) : (
            <Typography variant="body2" color="text.secondary">Loading booking…</Typography>
          )}
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          {details.data?.status === 'CONFIRMED' ? (
            <Button onClick={() => { setCheckInBooking(details.data); setDetailsId(null) }} startIcon={<LoginRoundedIcon />}>Check in</Button>
          ) : null}
          {details.data?.status === 'CHECKED_IN' ? (
            <Button onClick={() => { setCheckOutBooking(details.data); setDetailsId(null) }} startIcon={<LogoutRoundedIcon />}>Check out</Button>
          ) : null}
          <Button variant="contained" onClick={() => setDetailsId(null)}>Close</Button>
        </DialogActions>
      </Drawer>

      <CheckInDialog open={Boolean(checkInBooking)} onClose={() => setCheckInBooking(null)} onSaved={reload} bookings={checkInBooking ? [checkInBooking] : []} preselectedId={checkInBooking?.id} />
      <CheckOutDialog open={Boolean(checkOutBooking)} onClose={() => setCheckOutBooking(null)} onSaved={reload} booking={checkOutBooking} />
      <ModifyDialog open={Boolean(modifying)} booking={modifying} onClose={() => setModifying(null)} onSaved={reload} />
      <CancelDialog open={Boolean(cancelling)} booking={cancelling} onClose={() => setCancelling(null)} onSaved={reload} />
      <InvoiceView open={Boolean(invoiceId)} onClose={() => setInvoiceId(null)} billId={invoiceId} />
    </>
  )
}
