import { useMemo, useState } from 'react'
import {
  Box,
  Button,
  Card,
  Stack,
  Tab,
  Tabs,
  TextField,
  Typography,
} from '@mui/material'
import PrintRoundedIcon from '@mui/icons-material/PrintRounded'
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded'
import DownloadRoundedIcon from '@mui/icons-material/DownloadRounded'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import StatGrid from '../../components/common/StatGrid'
import StatCard from '../../components/common/StatCard'
import ErrorBanner from '../../components/common/ErrorBanner'
import EmptyState from '../../components/common/EmptyState'
import { useApi } from '../../hooks/useApi'
import { reportService } from '../../services/reportService'
import { downloadCsv } from '../../utils/export'
import { exportTablePdf } from '../../utils/pdf'
import { formatCurrency, formatDate, formatDateTime, formatPercent, todayISO } from '../../utils/format'
import { humanize } from '../../constants'

const toFirstOfMonth = () => {
  const now = new Date()
  return new Date(now.getFullYear(), now.getMonth(), 1).toISOString().slice(0, 10)
}

const money = (value) => formatCurrency(value)

const TONES = { primary: 'navy', warning: 'red', neutral: 'grey' }

function ReportStats({ items }) {
  return (
    <StatGrid>
      {items.map((item) => (
        <StatCard key={item.label} label={item.label} value={item.value} tone={TONES[item.tone] || 'grey'} />
      ))}
    </StatGrid>
  )
}

function ExportBar({ title, columns, rows, summary, disabled }) {
  return (
    <Stack direction="row" spacing={1}>
      <Button
        size="small"
        startIcon={<DownloadRoundedIcon />}
        disabled={disabled || !rows?.length}
        onClick={() =>
          downloadCsv(title, columns, rows)
        }
      >
        CSV
      </Button>
      <Button
        size="small"
        startIcon={<PictureAsPdfRoundedIcon />}
        disabled={disabled || !rows?.length}
        onClick={() =>
          exportTablePdf({
            title,
            subtitle: `StaySphere · generated ${new Date().toLocaleString('en-IN')}`,
            columns,
            rows,
            filename: title.toLowerCase().replace(/\s+/g, '-'),
            summary,
          })
        }
      >
        PDF
      </Button>
      <Button size="small" startIcon={<PrintRoundedIcon />} onClick={() => window.print()}>
        Print
      </Button>
    </Stack>
  )
}

function RevenueReport({ report }) {
  const columns = [
    { header: 'Date', value: (row) => formatDate(row.date) },
    { header: 'Collected', value: (row) => Number(row.collected).toFixed(2) },
    { header: 'Billed', value: (row) => Number(row.billed).toFixed(2) },
  ]
  return (
    <>
      <ReportStats
        items={[
          { label: 'Collected', value: money(report.totalCollected), tone: 'primary' },
          { label: 'Billed', value: money(report.totalBilled) },
          { label: 'GST collected', value: money(report.taxCollected) },
          { label: 'Outstanding', value: money(report.outstanding), tone: 'warning' },
        ]}
      />
      <Card sx={{ p: 2.5, mt: 2 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Daily collections</Typography>
          <ExportBar
            title="Revenue Summary"
            columns={columns}
            rows={report.daily}
            summary={[
              { label: 'From', value: report.from },
              { label: 'To', value: report.to },
              { label: 'Collected', value: money(report.totalCollected) },
            ]}
          />
        </Stack>
        <Box sx={{ height: 280 }}>
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={report.daily}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAECF0" />
              <XAxis dataKey="date" tickFormatter={(value) => formatDate(value)} fontSize={11} />
              <YAxis tickFormatter={(value) => `₹${Math.round(value / 1000)}k`} fontSize={11} />
              <Tooltip formatter={(value) => money(value)} labelFormatter={(value) => formatDate(value)} />
              <Legend />
              <Line type="monotone" dataKey="collected" name="Collected" stroke="#0B1F3A" strokeWidth={2} dot={false} />
              <Line type="monotone" dataKey="billed" name="Billed" stroke="#C9A227" strokeWidth={2} dot={false} />
            </LineChart>
          </ResponsiveContainer>
        </Box>
      </Card>
      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, mt: 2 }}>
        <SectionCard title="Revenue by room type" dense>
          {report.byRoomType.length ? (
            <Stack spacing={1.25}>
              {report.byRoomType.map((row) => (
                <Stack key={row.label} direction="row" justifyContent="space-between">
                  <Typography variant="body2">{row.label}</Typography>
                  <Typography sx={{ fontWeight: 700, fontSize: '0.84rem' }}>{money(row.amount)}</Typography>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState compact title="No revenue in range" />
          )}
        </SectionCard>
        <SectionCard title="Collections by method" dense>
          {report.byMethod.length ? (
            <Stack spacing={1.25}>
              {report.byMethod.map((row) => (
                <Stack key={row.label} direction="row" justifyContent="space-between">
                  <Typography variant="body2">{humanize(row.label)}</Typography>
                  <Typography sx={{ fontWeight: 700, fontSize: '0.84rem' }}>{money(row.amount)}</Typography>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState compact title="No payments in range" />
          )}
        </SectionCard>
      </Box>
    </>
  )
}

function OccupancyReport({ report }) {
  const columns = [
    { header: 'Room type', value: (row) => row.roomType },
    { header: 'Total', value: (row) => row.totalRooms },
    { header: 'Occupied', value: (row) => row.occupied },
    { header: 'Available', value: (row) => row.available },
    { header: 'Reserved', value: (row) => row.reserved },
    { header: 'Cleaning', value: (row) => row.cleaning },
    { header: 'Maintenance', value: (row) => row.maintenance },
    { header: 'Occupancy %', value: (row) => Number(row.occupancyPercent).toFixed(1) },
  ]
  return (
    <>
      <ReportStats
        items={[
          { label: 'Total rooms', value: report.totalRooms },
          { label: 'Occupied', value: report.occupiedRooms },
          { label: 'Available', value: report.availableRooms },
          { label: 'Occupancy', value: formatPercent(report.occupancyPercent), tone: 'primary' },
        ]}
      />
      <Card sx={{ mt: 2, p: 2.5 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Occupancy by room type</Typography>
          <ExportBar title="Daily Occupancy Report" columns={columns} rows={report.rows} />
        </Stack>
        <Box sx={{ height: 260 }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={report.rows}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAECF0" />
              <XAxis dataKey="roomType" fontSize={11} />
              <YAxis fontSize={11} />
              <Tooltip />
              <Legend />
              <Bar dataKey="occupied" name="Occupied" fill="#0B1F3A" radius={[4, 4, 0, 0]} />
              <Bar dataKey="available" name="Available" fill="#C9A227" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </Box>
      </Card>
      <Card sx={{ mt: 2, overflow: 'hidden' }}>
        <Box component="table" sx={{ width: '100%', borderCollapse: 'collapse', '& td, & th': { px: 2, py: 1.25, textAlign: 'left', borderBottom: '1px solid', borderColor: 'divider' } }}>
          <thead>
            <tr>{columns.map((column) => <th key={column.header}><Typography variant="caption" sx={{ fontWeight: 700 }}>{column.header}</Typography></th>)}</tr>
          </thead>
          <tbody>
            {report.rows.map((row) => (
              <tr key={row.roomType}>
                {columns.map((column) => <td key={column.header}><Typography variant="body2">{column.value(row)}</Typography></td>)}
              </tr>
            ))}
          </tbody>
        </Box>
      </Card>
    </>
  )
}

function BookingsReport({ report }) {
  const columns = [
    { header: 'Reference', value: (row) => row.bookingRef },
    { header: 'Guest', value: (row) => row.guestName },
    { header: 'Room', value: (row) => `${row.roomNumber} (${row.roomType})` },
    { header: 'Check-in', value: (row) => row.checkInDate },
    { header: 'Check-out', value: (row) => row.checkOutDate },
    { header: 'Status', value: (row) => row.status },
    { header: 'Total', value: (row) => Number(row.totalAmount).toFixed(2) },
  ]
  return (
    <>
      <ReportStats
        items={[
          { label: 'Bookings', value: report.totalBookings },
          { label: 'Completed', value: report.completed, tone: 'primary' },
          { label: 'Cancelled', value: report.cancelled, tone: 'warning' },
          { label: 'Booking value', value: money(report.totalValue) },
        ]}
      />
      <Card sx={{ mt: 2, p: 2.5 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Status distribution</Typography>
          <ExportBar title="Booking History Report" columns={columns} rows={report.bookings} />
        </Stack>
        <Box sx={{ height: 220 }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={report.statusDistribution}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAECF0" />
              <XAxis dataKey="label" fontSize={11} />
              <YAxis fontSize={11} allowDecimals={false} />
              <Tooltip formatter={(value) => `${value} booking(s)`} />
              <Bar dataKey="amount" name="Bookings" fill="#0B1F3A" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </Box>
      </Card>
      <Typography variant="caption" sx={{ display: 'block', mt: 1.5 }}>
        Showing {report.bookings.length} booking(s) in the selected range.
      </Typography>
    </>
  )
}

function HousekeepingReport({ report }) {
  const columns = [
    { header: 'Staff', value: (row) => row.staffName },
    { header: 'Tasks', value: (row) => row.totalTasks },
    { header: 'Completed', value: (row) => row.completedTasks },
    { header: 'Completion %', value: (row) => Number(row.completionRate).toFixed(1) },
  ]
  return (
    <>
      <ReportStats
        items={[
          { label: 'Total tasks', value: report.totalTasks },
          { label: 'Completed', value: report.completedTasks, tone: 'primary' },
          { label: 'Open', value: report.openTasks, tone: 'warning' },
        ]}
      />
      <Card sx={{ mt: 2, p: 2.5 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Task status</Typography>
        </Stack>
        <Box sx={{ height: 200 }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={report.statusDistribution}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAECF0" />
              <XAxis dataKey="label" fontSize={11} />
              <YAxis fontSize={11} allowDecimals={false} />
              <Tooltip formatter={(value) => `${value} task(s)`} />
              <Bar dataKey="amount" name="Tasks" fill="#C9A227" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </Box>
      </Card>
      <Card sx={{ mt: 2, p: 2.5 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Staff completion</Typography>
          <ExportBar title="Housekeeping Task Report" columns={columns} rows={report.staffStats} />
        </Stack>
        <Box component="table" sx={{ width: '100%', borderCollapse: 'collapse', '& td, & th': { px: 1.5, py: 1.1, textAlign: 'left', borderBottom: '1px solid', borderColor: 'divider' } }}>
          <thead>
            <tr>{columns.map((column) => <th key={column.header}><Typography variant="caption" sx={{ fontWeight: 700 }}>{column.header}</Typography></th>)}</tr>
          </thead>
          <tbody>
            {report.staffStats.map((row) => (
              <tr key={row.staffId ?? row.staffName}>
                {columns.map((column) => <td key={column.header}><Typography variant="body2">{column.value(row)}</Typography></td>)}
              </tr>
            ))}
          </tbody>
        </Box>
      </Card>
    </>
  )
}

function InventoryReport({ report }) {
  const columns = [
    { header: 'Amenity', value: (row) => row.amenityName },
    { header: 'Unit', value: (row) => row.unit },
    { header: 'Stock', value: (row) => row.stockQuantity },
    { header: 'Reorder level', value: (row) => row.reorderLevel },
    { header: 'Unit cost', value: (row) => Number(row.unitCost).toFixed(2) },
    { header: 'Stock value', value: (row) => Number(row.stockValue).toFixed(2) },
    { header: 'Low stock', value: (row) => (row.lowStock ? 'YES' : 'NO') },
  ]
  return (
    <>
      <ReportStats
        items={[
          { label: 'Total stock value', value: money(report.totalStockValue), tone: 'primary' },
          { label: 'Amenities', value: report.totalAmenities },
          { label: 'Low stock', value: report.lowStockCount, tone: 'warning' },
          { label: 'Out of stock', value: report.outOfStockCount },
        ]}
      />
      <Card sx={{ mt: 2, p: 2.5 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Amenity stock report</Typography>
          <ExportBar title="Amenity Stock Report" columns={columns} rows={report.amenities} />
        </Stack>
        <Box component="table" sx={{ width: '100%', borderCollapse: 'collapse', '& td, & th': { px: 1.25, py: 1, textAlign: 'left', borderBottom: '1px solid', borderColor: 'divider' } }}>
          <thead>
            <tr>{columns.map((column) => <th key={column.header}><Typography variant="caption" sx={{ fontWeight: 700 }}>{column.header}</Typography></th>)}</tr>
          </thead>
          <tbody>
            {report.amenities.map((row) => (
              <tr key={row.id}>
                {columns.map((column) => <td key={column.header}><Typography variant="body2">{column.value(row)}</Typography></td>)}
              </tr>
            ))}
          </tbody>
        </Box>
      </Card>
    </>
  )
}

function VendorReport({ report }) {
  const columns = [
    { header: 'Vendor', value: (row) => row.vendorName },
    { header: 'Orders', value: (row) => row.orders },
    { header: 'Ordered value', value: (row) => Number(row.totalAmount).toFixed(2) },
    { header: 'Received value', value: (row) => Number(row.receivedAmount).toFixed(2) },
  ]
  return (
    <>
      <ReportStats items={[{ label: 'Vendor spend', value: money(report.grandTotal), tone: 'primary' }]} />
      <Card sx={{ mt: 2, p: 2.5 }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 1.5 }}>
          <Typography variant="h4">Vendor-wise purchase totals</Typography>
          <ExportBar title="Vendor Purchase Report" columns={columns} rows={report.rows} />
        </Stack>
        <Box component="table" sx={{ width: '100%', borderCollapse: 'collapse', '& td, & th': { px: 1.5, py: 1.1, textAlign: 'left', borderBottom: '1px solid', borderColor: 'divider' } }}>
          <thead>
            <tr>{columns.map((column) => <th key={column.header}><Typography variant="caption" sx={{ fontWeight: 700 }}>{column.header}</Typography></th>)}</tr>
          </thead>
          <tbody>
            {report.rows.map((row) => (
              <tr key={row.vendorName}>
                {columns.map((column) => <td key={column.header}><Typography variant="body2">{column.value(row)}</Typography></td>)}
              </tr>
            ))}
          </tbody>
        </Box>
      </Card>
    </>
  )
}

export default function ReportsPage() {
  const [tab, setTab] = useState('revenue')
  const [from, setFrom] = useState(toFirstOfMonth)
  const [to, setTo] = useState(todayISO)

  const { data, loading, error, reload } = useApi(() => {
    if (tab === 'inventory') return reportService.inventory()
    if (tab === 'vendors') return reportService.vendors()
    if (tab === 'occupancy') return reportService.occupancy({ from, to })
    if (tab === 'bookings') return reportService.bookings({ from, to })
    if (tab === 'housekeeping') return reportService.housekeeping({ from, to })
    return reportService.revenue({ from, to })
  }, [tab, from, to])

  const generatedAt = useMemo(() => data?.generatedAt, [data])

  return (
    <>
      <PageHeader
        eyebrow="Analytics"
        title="Reports"
        subtitle="Operational and financial reports with CSV, PDF and print output."
        actions={
          <>
            <TextField size="small" label="From" type="date" value={from} onChange={(event) => setFrom(event.target.value)} slotProps={{ inputLabel: { shrink: true } }} sx={{ width: 160, backgroundColor: '#fff' }} />
            <TextField size="small" label="To" type="date" value={to} onChange={(event) => setTo(event.target.value)} slotProps={{ inputLabel: { shrink: true } }} sx={{ width: 160, backgroundColor: '#fff' }} />
          </>
        }
      />

      <SectionCard
        title="Report library"
        subtitle={generatedAt ? `Generated ${formatDateTime(generatedAt)}` : 'Select a report'}
        action={
          <Tabs value={tab} onChange={(_, value) => setTab(value)} variant="scrollable" scrollButtons="auto">
            <Tab value="revenue" label="Revenue" />
            <Tab value="occupancy" label="Occupancy" />
            <Tab value="bookings" label="Bookings" />
            <Tab value="housekeeping" label="Housekeeping" />
            <Tab value="inventory" label="Inventory" />
            <Tab value="vendors" label="Vendors" />
          </Tabs>
        }
      >
        <ErrorBanner message={error} onRetry={reload} />
        {loading ? (
          <Typography variant="body2" color="text.secondary" sx={{ py: 4 }}>Generating report…</Typography>
        ) : !data ? null : tab === 'revenue' ? (
          <RevenueReport report={data} />
        ) : tab === 'occupancy' ? (
          <OccupancyReport report={data} />
        ) : tab === 'bookings' ? (
          <BookingsReport report={data} />
        ) : tab === 'housekeeping' ? (
          <HousekeepingReport report={data} />
        ) : tab === 'inventory' ? (
          <InventoryReport report={data} />
        ) : (
          <VendorReport report={data} />
        )}
        <Typography variant="caption" sx={{ display: 'block', mt: 2.5 }}>
          PDFs are generated in the browser by the React app. They are not Oracle Reports or BI Publisher outputs;
          see docs/oracle-requirements for that implementation guide.
        </Typography>
      </SectionCard>
    </>
  )
}
