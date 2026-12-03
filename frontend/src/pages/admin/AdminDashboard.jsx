import { useNavigate } from 'react-router-dom'
import {
  Box,
  Button,
  Chip,
  Divider,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableRow,
  Typography,
} from '@mui/material'
import BedRoundedIcon from '@mui/icons-material/BedRounded'
import EventAvailableRoundedIcon from '@mui/icons-material/EventAvailableRounded'
import EventBusyRoundedIcon from '@mui/icons-material/EventBusyRounded'
import PeopleAltRoundedIcon from '@mui/icons-material/PeopleAltRounded'
import PaymentsRoundedIcon from '@mui/icons-material/PaymentsRounded'
import TrendingUpRoundedIcon from '@mui/icons-material/TrendingUpRounded'
import CleaningServicesRoundedIcon from '@mui/icons-material/CleaningServicesRounded'
import WarningAmberRoundedIcon from '@mui/icons-material/WarningAmberRounded'
import MeetingRoomRoundedIcon from '@mui/icons-material/MeetingRoomRounded'
import BookingRoundedIcon from '@mui/icons-material/BookOnlineRounded'
import PageHeader from '../../components/common/PageHeader'
import StatCard from '../../components/common/StatCard'
import StatGrid from '../../components/common/StatGrid'
import SectionCard from '../../components/common/SectionCard'
import ErrorBanner from '../../components/common/ErrorBanner'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import ChartCard from '../../components/charts/ChartCard'
import {
  BookingStatusChart,
  BookingTrendChart,
  OccupancyBarChart,
  RevenueTrendChart,
  RoomTypeRevenueChart,
} from '../../components/charts/Charts'
import { useApi } from '../../hooks/useApi'
import { dashboardService } from '../../services/dashboardService'
import { formatCurrency, formatDateTime, formatNumber } from '../../utils/format'
import { humanize } from '../../constants'

const SKELETON_CARDS = 12

const MiniList = ({ items, empty, render }) =>
  items?.length ? (
    <Stack divider={<Divider flexItem />} spacing={0}>
      {items.map((item, index) => (
        <Box key={item.id ?? index} sx={{ py: 1.1 }}>
          {render(item)}
        </Box>
      ))}
    </Stack>
  ) : (
    <EmptyState compact title={empty} message="Nothing needs attention right now." />
  )

export default function AdminDashboard() {
  const navigate = useNavigate()
  const { data, loading, error, reload } = useApi(() => dashboardService.admin(), [])

  if (error) return <ErrorBanner message={error} onRetry={reload} />

  if (loading && !data) {
    return (
      <>
        <PageHeader eyebrow="Administrator" title="Hotel overview" subtitle="Loading live hotel performance…" />
        <StatGrid>
          {Array.from({ length: SKELETON_CARDS }).map((_, index) => (
            <Skeleton key={index} variant="rounded" height={112} />
          ))}
        </StatGrid>
        <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', lg: '2fr 1fr' } }}>
          <Skeleton variant="rounded" height={300} />
          <Skeleton variant="rounded" height={300} />
        </Box>
      </>
    )
  }

  if (!data) return null

  return (
    <>
      <PageHeader
        eyebrow="Administrator"
        title="Hotel overview"
        subtitle="Live occupancy, revenue and operational alerts across all 120 rooms."
        actions={
          <>
            <Button variant="outlined" onClick={() => navigate('/admin/reports')}>
              View reports
            </Button>
            <Button variant="contained" startIcon={<BookingRoundedIcon />} onClick={() => navigate('/admin/bookings')}>
              New booking
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCard icon={<MeetingRoomRoundedIcon />} label="Total rooms" value={formatNumber(data.totalRooms)} hint="Across 6 floors" />
        <StatCard icon={<BedRoundedIcon />} label="Available" value={formatNumber(data.availableRooms)} hint="Ready to sell" tone="green" />
        <StatCard icon={<BedRoundedIcon />} label="Occupied" value={formatNumber(data.occupiedRooms)} hint={`${data.cleaningRooms} cleaning · ${data.reservedRooms} reserved`} tone="blue" />
        <StatCard icon={<EventAvailableRoundedIcon />} label="Today's check-ins" value={formatNumber(data.todaysCheckIns)} hint="Expected arrivals" tone="gold" />
        <StatCard icon={<EventBusyRoundedIcon />} label="Today's check-outs" value={formatNumber(data.todaysCheckOuts)} hint="Due departures" tone="gold" />
        <StatCard icon={<PeopleAltRoundedIcon />} label="Total guests" value={formatNumber(data.totalGuests)} hint="Active guest profiles" />
        <StatCard icon={<PaymentsRoundedIcon />} label="Today's revenue" value={formatCurrency(data.todayRevenue)} hint="Collections today" tone="green" />
        <StatCard icon={<TrendingUpRoundedIcon />} label="Monthly revenue" value={formatCurrency(data.monthlyRevenue)} hint="Collected this month" tone="green" />
        <StatCard icon={<PaymentsRoundedIcon />} label="Outstanding" value={formatCurrency(data.outstandingAmount)} hint="Unpaid invoice balance" tone="red" />
        <StatCard icon={<CleaningServicesRoundedIcon />} label="Pending housekeeping" value={formatNumber(data.pendingHousekeepingTasks)} hint="Open cleaning tasks" tone="gold" />
        <StatCard icon={<WarningAmberRoundedIcon />} label="Low stock amenities" value={formatNumber(data.lowStockAmenities)} hint="At or below reorder level" tone="red" />
        <StatCard icon={<BookingRoundedIcon />} label="Maintenance rooms" value={formatNumber(data.maintenanceRooms)} hint="Blocked from sale" tone="grey" />
      </StatGrid>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', xl: '2fr 1fr' }, mb: 2 }}>
        <ChartCard
          title="Monthly revenue"
          subtitle="Collections over the last 12 months"
          action={
            <Chip size="small" label={`${formatCurrency(data.monthlyRevenue)} this month`} sx={{ bgcolor: 'rgba(201,162,39,0.14)' }} />
          }
        >
          <RevenueTrendChart data={data.monthlyRevenueTrend} />
        </ChartCard>
        <ChartCard title="Occupancy by room type" subtitle="Share of rooms currently occupied">
          <OccupancyBarChart data={data.occupancyByRoomType} vertical />
        </ChartCard>
      </Box>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: 'repeat(2, minmax(0,1fr))', xl: 'repeat(3, minmax(0,1fr))' }, mb: 2 }}>
        <ChartCard title="Booking trends" subtitle="Reservations by arrival month">
          <BookingTrendChart data={data.bookingTrend} />
        </ChartCard>
        <ChartCard title="Revenue by room type" subtitle="Billed value over the last 12 months">
          <RoomTypeRevenueChart data={data.revenueByRoomType} />
        </ChartCard>
        <ChartCard title="Booking status mix" subtitle="All reservations on record">
          <BookingStatusChart data={data.bookingStatusDistribution} />
        </ChartCard>
      </Box>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', xl: '1.6fr 1fr' }, mb: 2 }}>
        <SectionCard
          title="Recent bookings"
          subtitle="Latest reservations created at the front desk"
          action={<Button size="small" onClick={() => navigate('/admin/bookings')}>View all</Button>}
        >
          {data.recentBookings.length ? (
            <Table size="small">
              <TableBody>
                {data.recentBookings.map((booking) => (
                  <TableRow key={booking.id} hover>
                    <TableCell>
                      <Typography sx={{ fontWeight: 600, fontSize: '0.82rem' }}>{booking.guestName}</Typography>
                      <Typography variant="caption">{booking.bookingRef}</Typography>
                    </TableCell>
                    <TableCell>Room {booking.roomNumber}</TableCell>
                    <TableCell>
                      {booking.checkInDate} → {booking.checkOutDate}
                    </TableCell>
                    <TableCell align="right">
                      <Stack alignItems="flex-end" spacing={0.5}>
                        <StatusChip value={booking.status} />
                        <Typography variant="caption">{formatCurrency(booking.totalAmount)}</Typography>
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <EmptyState compact title="No bookings yet" message="Create the first reservation from the front desk." />
          )}
        </SectionCard>

        <SectionCard title="Housekeeping overview" subtitle="Cleaning board by status">
          <Stack spacing={1.25}>
            {Object.entries(data.housekeepingOverview || {}).map(([status, count]) => (
              <Stack key={status} direction="row" justifyContent="space-between" alignItems="center">
                <Typography variant="body2">{humanize(status)}</Typography>
                <Stack direction="row" spacing={1} alignItems="center" sx={{ flex: 1, ml: 2 }}>
                  <Box sx={{ flex: 1, height: 6, borderRadius: 3, backgroundColor: '#EEF1F5', overflow: 'hidden' }}>
                    <Box
                      sx={{
                        height: '100%',
                        width: `${Math.min(100, count * 20)}%`,
                        backgroundColor: status === 'COMPLETED' ? '#157F5B' : status === 'CANCELLED' ? '#B42318' : '#C9A227',
                        borderRadius: 3,
                      }}
                    />
                  </Box>
                  <Typography sx={{ fontWeight: 700, fontSize: '0.82rem', minWidth: 22, textAlign: 'right' }}>{count}</Typography>
                </Stack>
              </Stack>
            ))}
          </Stack>
          <Button size="small" sx={{ mt: 2 }} onClick={() => navigate('/admin/housekeeping')}>
            Open cleaning board
          </Button>
        </SectionCard>
      </Box>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: 'repeat(2, minmax(0,1fr))', xl: 'repeat(4, minmax(0,1fr))' } }}>
        <SectionCard title="Arrivals today" dense subtitle={`${data.todaysArrivals.length} expected`}>
          <MiniList
            items={data.todaysArrivals}
            empty="No arrivals scheduled"
            render={(booking) => (
              <Stack direction="row" justifyContent="space-between" spacing={1}>
                <Box>
                  <Typography sx={{ fontSize: '0.82rem', fontWeight: 600 }}>{booking.guestName}</Typography>
                  <Typography variant="caption">Room {booking.roomNumber} · {booking.adults} adult(s)</Typography>
                </Box>
                <StatusChip value={booking.status} />
              </Stack>
            )}
          />
        </SectionCard>

        <SectionCard title="Departures today" dense subtitle={`${data.todaysDepartures.length} due`}>
          <MiniList
            items={data.todaysDepartures}
            empty="No departures scheduled"
            render={(booking) => (
              <Stack direction="row" justifyContent="space-between" spacing={1}>
                <Box>
                  <Typography sx={{ fontSize: '0.82rem', fontWeight: 600 }}>{booking.guestName}</Typography>
                  <Typography variant="caption">Room {booking.roomNumber} · {booking.nights} night(s)</Typography>
                </Box>
                <StatusChip value={booking.status} />
              </Stack>
            )}
          />
        </SectionCard>

        <SectionCard title="Recent payments" dense subtitle="Latest collections">
          <MiniList
            items={data.recentPayments}
            empty="No payments recorded"
            render={(payment) => (
              <Stack direction="row" justifyContent="space-between" spacing={1}>
                <Box>
                  <Typography sx={{ fontSize: '0.82rem', fontWeight: 600 }}>{formatCurrency(payment.amount)}</Typography>
                  <Typography variant="caption">{payment.billNumber} · {humanize(payment.method)}</Typography>
                </Box>
                <Typography variant="caption">{formatDateTime(payment.paidAt)}</Typography>
              </Stack>
            )}
          />
        </SectionCard>

        <SectionCard
          title="Low stock alerts"
          dense
          subtitle="Reorder before the next turnover"
          action={<Button size="small" onClick={() => navigate('/admin/amenities')}>Stock</Button>}
        >
          <MiniList
            items={data.lowStockAlerts}
            empty="All amenities stocked"
            render={(item) => (
              <Stack direction="row" justifyContent="space-between" spacing={1}>
                <Box>
                  <Typography sx={{ fontSize: '0.82rem', fontWeight: 600 }}>{item.amenityName}</Typography>
                  <Typography variant="caption">
                    {item.stockQuantity} {item.unit} left · reorder at {item.reorderLevel}
                  </Typography>
                </Box>
                <Chip size="small" label={item.outOfStock ? 'Out' : 'Low'} color={item.outOfStock ? 'error' : 'warning'} />
              </Stack>
            )}
          />
        </SectionCard>
      </Box>

      <Box sx={{ mt: 2 }}>
        <SectionCard
          title="Purchase orders awaiting action"
          subtitle="Pending approval, approved or ordered"
          action={<Button size="small" onClick={() => navigate('/admin/purchase-orders')}>Manage</Button>}
        >
          {data.pendingOrders.length ? (
            <Table size="small">
              <TableBody>
                {data.pendingOrders.map((order) => (
                  <TableRow key={order.id} hover>
                    <TableCell>
                      <Typography sx={{ fontSize: '0.82rem', fontWeight: 600 }}>{order.poNumber}</Typography>
                      <Typography variant="caption">{order.vendorName}</Typography>
                    </TableCell>
                    <TableCell>{formatDateTime(order.orderDate)}</TableCell>
                    <TableCell align="right">{formatCurrency(order.totalAmount)}</TableCell>
                    <TableCell align="right">
                      <StatusChip value={order.status} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <EmptyState compact title="No open purchase orders" message="Create one from the procurement module." />
          )}
        </SectionCard>
      </Box>
    </>
  )
}
