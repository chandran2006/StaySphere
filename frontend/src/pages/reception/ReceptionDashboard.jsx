import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Box,
  Button,
  Divider,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import PersonAddAltRoundedIcon from '@mui/icons-material/PersonAddAltRounded'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import LoginRoundedIcon from '@mui/icons-material/LoginRounded'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded'
import BedRoundedIcon from '@mui/icons-material/BedRounded'
import PaymentsRoundedIcon from '@mui/icons-material/PaymentsRounded'
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded'
import PageHeader from '../../components/common/PageHeader'
import StatCard from '../../components/common/StatCard'
import StatGrid from '../../components/common/StatGrid'
import SectionCard from '../../components/common/SectionCard'
import ErrorBanner from '../../components/common/ErrorBanner'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import BookingForm from '../../components/forms/BookingForm'
import GuestForm from '../../components/forms/GuestForm'
import CheckInDialog from '../../components/forms/CheckInDialog'
import CheckOutDialog from '../../components/forms/CheckOutDialog'
import { useApi } from '../../hooks/useApi'
import { dashboardService } from '../../services/dashboardService'
import { formatCurrency, formatDate, formatNumber } from '../../utils/format'
import { humanize } from '../../constants'

export default function ReceptionDashboard() {
  const navigate = useNavigate()
  const { data, loading, error, reload } = useApi(() => dashboardService.reception(), [])
  const [bookingOpen, setBookingOpen] = useState(false)
  const [guestOpen, setGuestOpen] = useState(false)
  const [checkInBooking, setCheckInBooking] = useState(null)
  const [checkOutBooking, setCheckOutBooking] = useState(null)

  if (error) return <ErrorBanner message={error} onRetry={reload} />

  if (loading && !data) {
    return (
      <>
        <PageHeader eyebrow="Front desk" title="Reception overview" subtitle="Loading today's arrivals and departures…" />
        <StatGrid>
          {Array.from({ length: 6 }).map((_, index) => (
            <Skeleton key={index} variant="rounded" height={110} />
          ))}
        </StatGrid>
        <Skeleton variant="rounded" height={320} />
      </>
    )
  }

  if (!data) return null

  return (
    <>
      <PageHeader
        eyebrow="Front desk"
        title="Reception overview"
        subtitle="Arrivals, departures and collections for StaySphere Residency, Ooty."
        actions={
          <>
            <Button variant="outlined" startIcon={<PersonAddAltRoundedIcon />} onClick={() => setGuestOpen(true)}>
              Register guest
            </Button>
            <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setBookingOpen(true)}>
              New booking
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCard icon={<EventAvailableRoundedIcon />} label="Arrivals today" value={formatNumber(data.todaysArrivals)} hint="Confirmed bookings" tone="gold" />
        <StatCard icon={<LogoutRoundedIcon />} label="Departures today" value={formatNumber(data.todaysDepartures)} hint="In-house guests leaving" tone="blue" />
        <StatCard icon={<BedRoundedIcon />} label="Available rooms" value={formatNumber(data.availableRooms)} hint={`${data.roomStatus?.CLEANING || 0} being cleaned`} tone="green" />
        <StatCard icon={<BedRoundedIcon />} label="Occupied rooms" value={formatNumber(data.occupiedRooms)} hint={`${data.guestsInHouse} guests in house`} tone="navy" />
        <StatCard icon={<ReceiptLongRoundedIcon />} label="Pending reservations" value={formatNumber(data.pendingReservations)} hint="Confirmed and pending" tone="grey" />
        <StatCard icon={<PaymentsRoundedIcon />} label="Collections today" value={formatCurrency(data.todaysCollections)} hint={`${data.unpaidBills} unpaid invoice(s)`} tone="green" />
      </StatGrid>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', xl: '1.15fr 1fr' }, mb: 2 }}>
        <SectionCard
          title="Today's arrivals"
          subtitle="Check guests in after verifying their photo ID"
          action={<Button size="small" onClick={() => navigate('/reception/front-desk')}>Front desk</Button>}
        >
          {data.arrivals.length ? (
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Guest</TableCell>
                  <TableCell>Room</TableCell>
                  <TableCell>Stay</TableCell>
                  <TableCell align="right">Action</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {data.arrivals.map((booking) => (
                  <TableRow key={booking.id} hover>
                    <TableCell>
                      <Typography sx={{ fontWeight: 600, fontSize: '0.82rem' }}>{booking.guestName}</Typography>
                      <Typography variant="caption">{booking.bookingRef} · {booking.guestPhone}</Typography>
                    </TableCell>
                    <TableCell>{booking.roomNumber}</TableCell>
                    <TableCell>
                      <Typography variant="body2">{formatDate(booking.checkInDate)}</Typography>
                      <Typography variant="caption">{booking.nights} night(s)</Typography>
                    </TableCell>
                    <TableCell align="right">
                      <Button size="small" startIcon={<LoginRoundedIcon />} onClick={() => setCheckInBooking(booking)}>
                        Check in
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <EmptyState compact title="No arrivals today" message="All expected guests have been checked in." />
          )}
        </SectionCard>

        <SectionCard title="Today's departures" subtitle="Settle the folio and release the room for cleaning">
          {data.departures.length ? (
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Guest</TableCell>
                  <TableCell>Room</TableCell>
                  <TableCell align="right">Action</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {data.departures.map((booking) => (
                  <TableRow key={booking.id} hover>
                    <TableCell>
                      <Typography sx={{ fontWeight: 600, fontSize: '0.82rem' }}>{booking.guestName}</Typography>
                      <Typography variant="caption">{booking.bookingRef}</Typography>
                    </TableCell>
                    <TableCell>{booking.roomNumber}</TableCell>
                    <TableCell align="right">
                      <Button size="small" startIcon={<LogoutRoundedIcon />} onClick={() => setCheckOutBooking(booking)}>
                        Check out
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <EmptyState compact title="No departures today" message="No in-house guest is due to leave." />
          )}
        </SectionCard>
      </Box>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', lg: '1fr 1fr' } }}>
        <SectionCard title="Upcoming reservations" subtitle="Confirmed arrivals for the coming days">
          {data.upcomingReservations.length ? (
            <Stack divider={<Divider flexItem />}>
              {data.upcomingReservations.map((booking) => (
                <Stack key={booking.id} direction="row" justifyContent="space-between" alignItems="center" sx={{ py: 1.1 }}>
                  <Box>
                    <Typography sx={{ fontSize: '0.84rem', fontWeight: 600 }}>{booking.guestName}</Typography>
                    <Typography variant="caption">
                      {booking.bookingRef} · Room {booking.roomNumber} · {formatDate(booking.checkInDate)}
                    </Typography>
                  </Box>
                  <Stack alignItems="flex-end">
                    <StatusChip value={booking.status} />
                    <Typography variant="caption">{formatCurrency(booking.totalAmount)}</Typography>
                  </Stack>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState compact title="No upcoming reservations" />
          )}
        </SectionCard>

        <SectionCard title="Room status" subtitle="Live housekeeping and occupancy view">
          <Stack spacing={1.2}>
            {Object.entries(data.roomStatus || {}).map(([status, count]) => (
              <Stack key={status} direction="row" justifyContent="space-between" alignItems="center">
                <Typography variant="body2">{humanize(status)}</Typography>
                <Typography sx={{ fontWeight: 700 }}>{count}</Typography>
              </Stack>
            ))}
          </Stack>
          <Stack direction="row" spacing={1} sx={{ mt: 2 }}>
            <Button size="small" variant="outlined" onClick={() => navigate('/reception/rooms')}>
              Room board
            </Button>
            <Button size="small" onClick={() => navigate('/reception/billing')}>
              Billing
            </Button>
          </Stack>
        </SectionCard>
      </Box>

      <BookingForm open={bookingOpen} onClose={() => setBookingOpen(false)} onSaved={reload} />
      <GuestForm open={guestOpen} onClose={() => setGuestOpen(false)} onSaved={reload} />
      <CheckInDialog
        open={Boolean(checkInBooking)}
        onClose={() => setCheckInBooking(null)}
        onSaved={reload}
        bookings={checkInBooking ? [checkInBooking] : []}
        preselectedId={checkInBooking?.id}
      />
      <CheckOutDialog
        open={Boolean(checkOutBooking)}
        onClose={() => setCheckOutBooking(null)}
        onSaved={reload}
        booking={checkOutBooking}
      />
    </>
  )
}
