import { useMemo, useState } from 'react'
import {
  Box,
  Button,
  Divider,
  Stack,
  Tab,
  Tabs,
  Typography,
} from '@mui/material'
import LoginRoundedIcon from '@mui/icons-material/LoginRounded'
import LogoutRoundedIcon from '@mui/icons-material/LogoutRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import ErrorBanner from '../../components/common/ErrorBanner'
import CheckInDialog from '../../components/forms/CheckInDialog'
import CheckOutDialog from '../../components/forms/CheckOutDialog'
import { useApi } from '../../hooks/useApi'
import { frontDeskService, bookingService } from '../../services/bookingService'
import { dashboardService } from '../../services/dashboardService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatCurrency, formatDateTime, formatDate } from '../../utils/format'

export default function FrontDeskPage() {
  const toast = useToast()
  const [tab, setTab] = useState(0)
  const [search, setSearch] = useState('')
  const [checkInTarget, setCheckInTarget] = useState(null)
  const [checkOutTarget, setCheckOutTarget] = useState(null)
  const [loadingBooking, setLoadingBooking] = useState(null)

  const dashboard = useApi(() => dashboardService.reception(), [])
  const inHouse = useApi(() => frontDeskService.checkIns({ status: 'CHECKED_IN', size: 100, sort: 'actualCheckIn,desc' }), [])
  const past = useApi(() => frontDeskService.checkOuts(), [])

  const arrivals = useMemo(() => {
    const list = dashboard.data?.arrivals || []
    if (!search.trim()) return list
    const term = search.toLowerCase()
    return list.filter((booking) => `${booking.guestName} ${booking.bookingRef} ${booking.roomNumber}`.toLowerCase().includes(term))
  }, [dashboard.data, search])

  const departures = useMemo(() => {
    const list = dashboard.data?.departures || []
    if (!search.trim()) return list
    const term = search.toLowerCase()
    return list.filter((booking) => `${booking.guestName} ${booking.bookingRef} ${booking.roomNumber}`.toLowerCase().includes(term))
  }, [dashboard.data, search])

  const refreshAll = () => {
    dashboard.reload({ silent: true })
    inHouse.reload({ silent: true })
    past.reload({ silent: true })
  }

  const startCheckOut = async (bookingId) => {
    setLoadingBooking(bookingId)
    try {
      const booking = await bookingService.get(bookingId)
      setCheckOutTarget(booking)
    } catch (error) {
      toast.error(apiMessage(error, 'Could not load the booking'))
    } finally {
      setLoadingBooking(null)
    }
  }

  const activeError = dashboard.error || inHouse.error || past.error

  return (
    <>
      <PageHeader
        eyebrow="Front desk"
        title="Check-in / check-out"
        subtitle="Verify identity on arrival, settle the folio on departure and release rooms to housekeeping."
        actions={<SearchField value={search} onChange={setSearch} placeholder="Filter by guest, reference or room" />}
      />

      <ErrorBanner message={activeError} onRetry={() => { dashboard.reload(); inHouse.reload(); past.reload() }} />

      <SectionCard title="Front desk queue" subtitle="Live arrivals, in-house guests and today's departures">
        <Tabs value={tab} onChange={(_, value) => setTab(value)} sx={{ borderBottom: '1px solid', borderColor: 'divider', mb: 2 }}>
          <Tab label={`Arrivals (${arrivals.length})`} />
          <Tab label={`In house (${inHouse.data?.totalElements ?? 0})`} />
          <Tab label={`Departures (${departures.length})`} />
          <Tab label="Recent check-outs" />
        </Tabs>

        {tab === 0 ? (
          arrivals.length ? (
            <Stack divider={<Divider />}>
              {arrivals.map((booking) => (
                <Stack key={booking.id} direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ xs: 'flex-start', sm: 'center' }} spacing={1.5} sx={{ py: 1.5 }}>
                  <Box>
                    <Stack direction="row" spacing={1} alignItems="center">
                      <Typography sx={{ fontWeight: 700 }}>{booking.guestName}</Typography>
                      <StatusChip value={booking.status} />
                    </Stack>
                    <Typography variant="caption">
                      {booking.bookingRef} · Room {booking.roomNumber} · {booking.nights} night(s) · {formatCurrency(booking.totalAmount)}
                    </Typography>
                  </Box>
                  <Button variant="contained" size="small" startIcon={<LoginRoundedIcon />} onClick={() => setCheckInTarget(booking)}>
                    Check in
                  </Button>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState title="No arrivals waiting" message="Confirmed arrivals for today appear here." />
          )
        ) : null}

        {tab === 1 ? (
          inHouse.data?.content?.length ? (
            <Stack divider={<Divider />}>
              {inHouse.data.content.map((stay) => (
                <Stack key={stay.id} direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ xs: 'flex-start', sm: 'center' }} spacing={1.5} sx={{ py: 1.5 }}>
                  <Box>
                    <Typography sx={{ fontWeight: 700 }}>{stay.guestName}</Typography>
                    <Typography variant="caption">
                      Room {stay.roomNumber} · {stay.bookingRef} · checked in {formatDateTime(stay.actualCheckIn)}
                    </Typography>
                  </Box>
                  <Button
                    size="small"
                    variant="outlined"
                    startIcon={<LogoutRoundedIcon />}
                    disabled={loadingBooking === stay.bookingId}
                    onClick={() => startCheckOut(stay.bookingId)}
                  >
                    Check out
                  </Button>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState title="No guests in house" message="Checked-in guests will appear here." />
          )
        ) : null}

        {tab === 2 ? (
          departures.length ? (
            <Stack divider={<Divider />}>
              {departures.map((booking) => (
                <Stack key={booking.id} direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ xs: 'flex-start', sm: 'center' }} spacing={1.5} sx={{ py: 1.5 }}>
                  <Box>
                    <Typography sx={{ fontWeight: 700 }}>{booking.guestName}</Typography>
                    <Typography variant="caption">
                      {booking.bookingRef} · Room {booking.roomNumber} · due {formatDate(booking.checkOutDate)}
                    </Typography>
                  </Box>
                  <Button size="small" variant="contained" startIcon={<LogoutRoundedIcon />} onClick={() => setCheckOutTarget(booking)}>
                    Check out
                  </Button>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState title="No departures due today" message="Guests checking out today appear here." />
          )
        ) : null}

        {tab === 3 ? (
          past.data?.length ? (
            <Stack divider={<Divider />}>
              {past.data.slice(0, 25).map((stay) => (
                <Stack key={stay.id} direction="row" justifyContent="space-between" sx={{ py: 1.4 }}>
                  <Box>
                    <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{stay.guestName}</Typography>
                    <Typography variant="caption">Room {stay.roomNumber} · {stay.bookingRef}</Typography>
                  </Box>
                  <Typography variant="caption">{formatDateTime(stay.actualCheckOut)}</Typography>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState title="No check-outs recorded" />
          )
        ) : null}
      </SectionCard>

      <CheckInDialog
        open={Boolean(checkInTarget)}
        onClose={() => setCheckInTarget(null)}
        onSaved={refreshAll}
        bookings={checkInTarget ? [checkInTarget] : []}
        preselectedId={checkInTarget?.id}
      />
      <CheckOutDialog open={Boolean(checkOutTarget)} onClose={() => setCheckOutTarget(null)} onSaved={refreshAll} booking={checkOutTarget} />
    </>
  )
}
