import { useMemo, useState } from 'react'
import {
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  IconButton,
  Stack,
  Typography,
} from '@mui/material'
import ChevronLeftRoundedIcon from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRoundedIcon from '@mui/icons-material/ChevronRightRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import ErrorBanner from '../../components/common/ErrorBanner'
import StatusChip from '../../components/common/StatusChip'
import BookingForm from '../../components/forms/BookingForm'
import { useApi } from '../../hooks/useApi'
import { bookingService } from '../../services/bookingService'
import { formatCurrency, formatDate } from '../../utils/format'

const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

const toISO = (date) => {
  const offset = date.getTimezoneOffset()
  return new Date(date.getTime() - offset * 60000).toISOString().slice(0, 10)
}

const startOfMonth = (date) => new Date(date.getFullYear(), date.getMonth(), 1)
const endOfMonth = (date) => new Date(date.getFullYear(), date.getMonth() + 1, 0)

export default function BookingCalendarPage() {
  const [cursor, setCursor] = useState(() => startOfMonth(new Date()))
  const [createOpen, setCreateOpen] = useState(false)
  const [selected, setSelected] = useState(null)

  const from = toISO(startOfMonth(cursor))
  const to = toISO(endOfMonth(cursor))
  const { data, loading, error, reload } = useApi(() => bookingService.calendar({ from, to }), [from, to])

  const cells = useMemo(() => {
    const first = startOfMonth(cursor)
    const last = endOfMonth(cursor)
    const leading = (first.getDay() + 6) % 7
    const days = []
    for (let i = 0; i < leading; i += 1) days.push(null)
    for (let day = 1; day <= last.getDate(); day += 1) {
      days.push(new Date(cursor.getFullYear(), cursor.getMonth(), day))
    }
    while (days.length % 7 !== 0) days.push(null)
    return days
  }, [cursor])

  const bookingsByDate = useMemo(() => {
    const map = {}
    ;(data || []).forEach((booking) => {
      const start = new Date(booking.checkInDate)
      const end = new Date(booking.checkOutDate)
      for (let day = new Date(start); day < end; day.setDate(day.getDate() + 1)) {
        const key = toISO(day)
        map[key] = map[key] || []
        map[key].push(booking)
      }
    })
    return map
  }, [data])

  const [todayISO] = useState(() => toISO(new Date()))

  return (
    <>
      <PageHeader
        eyebrow="Front desk"
        title="Booking calendar"
        subtitle="Month view of every stay. Click a booking to see its details."
        actions={
          <>
            <Button variant="outlined" onClick={() => setCursor(startOfMonth(new Date()))}>Today</Button>
            <Button variant="contained" onClick={() => setCreateOpen(true)}>New booking</Button>
          </>
        }
      />

      <ErrorBanner message={error} onRetry={reload} />

      <SectionCard
        title={cursor.toLocaleDateString('en-IN', { month: 'long', year: 'numeric' })}
        subtitle={`${data?.length || 0} reservation(s) this month`}
        action={
          <Stack direction="row" spacing={0.5} alignItems="center">
            <IconButton onClick={() => setCursor(new Date(cursor.getFullYear(), cursor.getMonth() - 1, 1))} aria-label="Previous month">
              <ChevronLeftRoundedIcon />
            </IconButton>
            <IconButton onClick={() => setCursor(new Date(cursor.getFullYear(), cursor.getMonth() + 1, 1))} aria-label="Next month">
              <ChevronRightRoundedIcon />
            </IconButton>
          </Stack>
        }
      >
        <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0,1fr))', border: '1px solid', borderColor: 'divider', borderRadius: 2, overflow: 'hidden' }}>
          {WEEKDAYS.map((day) => (
            <Box key={day} sx={{ py: 1, textAlign: 'center', backgroundColor: '#F9FAFB', borderBottom: '1px solid', borderColor: 'divider' }}>
              <Typography sx={{ fontSize: '0.7rem', fontWeight: 700, letterSpacing: '0.06em', color: 'text.secondary' }}>{day}</Typography>
            </Box>
          ))}
          {cells.map((date, index) => {
            const key = date ? toISO(date) : `empty-${index}`
            const items = date ? bookingsByDate[key] || [] : []
            return (
              <Box
                key={key}
                sx={{
                  minHeight: 108,
                  p: 0.75,
                  borderRight: (index + 1) % 7 === 0 ? 'none' : '1px solid',
                  borderBottom: index >= cells.length - 7 ? 'none' : '1px solid',
                  borderColor: 'divider',
                  backgroundColor: !date ? '#FCFCFD' : key === todayISO ? 'rgba(201,162,39,0.07)' : '#fff',
                }}
              >
                {date ? (
                  <>
                    <Typography sx={{ fontSize: '0.72rem', fontWeight: key === todayISO ? 800 : 600, color: key === todayISO ? 'secondary.dark' : 'text.secondary', mb: 0.5 }}>
                      {date.getDate()}
                    </Typography>
                    <Stack spacing={0.4}>
                      {items.slice(0, 3).map((booking) => (
                        <Box
                          key={`${booking.id}-${key}`}
                          onClick={() => setSelected(booking)}
                          role="button"
                          tabIndex={0}
                          onKeyDown={(event) => {
                            if (event.key === 'Enter' || event.key === ' ') setSelected(booking)
                          }}
                          sx={{
                            px: 0.6,
                            py: 0.35,
                            borderRadius: 1,
                            cursor: 'pointer',
                            backgroundColor: booking.status === 'CHECKED_IN' ? 'rgba(21,127,91,0.12)' : 'rgba(11,31,58,0.07)',
                            borderLeft: `3px solid ${booking.status === 'CHECKED_IN' ? '#157F5B' : '#0B1F3A'}`,
                          }}
                        >
                          <Typography sx={{ fontSize: '0.66rem', fontWeight: 600, lineHeight: 1.3 }} noWrap>
                            {booking.roomNumber} · {booking.guestName.split(' ')[0]}
                          </Typography>
                        </Box>
                      ))}
                      {items.length > 3 ? (
                        <Typography sx={{ fontSize: '0.62rem', color: 'text.secondary' }}>+{items.length - 3} more</Typography>
                      ) : null}
                    </Stack>
                  </>
                ) : null}
              </Box>
            )
          })}
        </Box>
        {loading ? <Typography variant="caption" sx={{ display: 'block', mt: 1 }}>Refreshing calendar…</Typography> : null}
      </SectionCard>

      <BookingForm open={createOpen} onClose={() => setCreateOpen(false)} onSaved={reload} />

      <Dialog open={Boolean(selected)} onClose={() => setSelected(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Booking {selected?.bookingRef}</DialogTitle>
        <DialogContent dividers>
          {selected ? (
            <Stack spacing={1}>
              <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Guest</Typography><Typography variant="body2" fontWeight={600}>{selected.guestName}</Typography></Stack>
              <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Room</Typography><Typography variant="body2">{selected.roomNumber} · {selected.roomType}</Typography></Stack>
              <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Check-in</Typography><Typography variant="body2">{formatDate(selected.checkInDate)}</Typography></Stack>
              <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Check-out</Typography><Typography variant="body2">{formatDate(selected.checkOutDate)}</Typography></Stack>
              <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Guests</Typography><Typography variant="body2">{selected.adults} adult(s), {selected.children} child(ren)</Typography></Stack>
              <Stack direction="row" justifyContent="space-between" alignItems="center"><Typography variant="body2" color="text.secondary">Status</Typography><StatusChip value={selected.status} /></Stack>
              <Divider />
              <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Total</Typography><Typography variant="body2" fontWeight={700}>{formatCurrency(selected.totalAmount)}</Typography></Stack>
            </Stack>
          ) : null}
        </DialogContent>
        <DialogActions>
          <Button variant="contained" onClick={() => setSelected(null)}>Close</Button>
        </DialogActions>
      </Dialog>
    </>
  )
}
