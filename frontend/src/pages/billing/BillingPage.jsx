import { useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import ReceiptLongRoundedIcon from '@mui/icons-material/ReceiptLongRounded'
import PaymentsRoundedIcon from '@mui/icons-material/PaymentsRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import PaymentDialog from '../../components/forms/PaymentDialog'
import InvoiceView from '../../components/billing/InvoiceView'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { billingService } from '../../services/billingService'
import { bookingService, frontDeskService } from '../../services/bookingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PAYMENT_STATUSES, humanize } from '../../constants'
import { formatCurrency, formatDate, formatDateTime } from '../../utils/format'

function GenerateInvoiceDialog(props) {
  if (!props.open) return null
  return <GenerateInvoiceDialogBody {...props} />
}

function GenerateInvoiceDialogBody({ onClose, onSaved }) {
  const toast = useToast()
  const [stays, setStays] = useState([])
  const [bookingId, setBookingId] = useState('')
  const [amounts, setAmounts] = useState({ foodCharges: 0, additionalServices: 0, discount: 0, notes: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true
    frontDeskService
      .checkIns({ status: 'CHECKED_IN', size: 100 })
      .then((data) =>
        Promise.all(data.content.map((stay) => bookingService.get(stay.bookingId))).then((bookings) => {
          if (active) setStays(bookings.filter((booking) => !booking.billed))
        }),
      )
      .catch(() => {
        if (active) setStays([])
      })
    return () => {
      active = false
    }
  }, [])

  const submit = async () => {
    if (!bookingId) {
      setError('Select an in-house booking')
      return
    }
    setBusy(true)
    setError('')
    try {
      await billingService.create({
        bookingId: Number(bookingId),
        foodCharges: Number(amounts.foodCharges) || null,
        additionalServices: Number(amounts.additionalServices) || null,
        discount: Number(amounts.discount) || null,
        notes: amounts.notes || null,
      })
      toast.success('Invoice generated')
      onSaved?.()
      onClose()
    } catch (err) {
      setError(apiMessage(err, 'Could not generate the invoice'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} maxWidth="sm" fullWidth>
      <DialogTitle>Generate invoice</DialogTitle>
      <DialogContent dividers>
        {error ? <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert> : null}
        <Stack spacing={2}>
          <TextField select label="In-house booking" value={bookingId} onChange={(event) => setBookingId(event.target.value)} fullWidth>
            {stays.length === 0 ? <MenuItem value="">No in-house booking without an invoice</MenuItem> : null}
            {stays.map((booking) => (
              <MenuItem key={booking.id} value={booking.id}>
                {booking.bookingRef} · {booking.guestName} · Room {booking.roomNumber} · {formatCurrency(booking.totalAmount)}
              </MenuItem>
            ))}
          </TextField>
          <Stack direction="row" spacing={1.5}>
            <TextField label="Food charges" type="number" value={amounts.foodCharges} onChange={(event) => setAmounts((current) => ({ ...current, foodCharges: event.target.value }))} fullWidth />
            <TextField label="Additional services" type="number" value={amounts.additionalServices} onChange={(event) => setAmounts((current) => ({ ...current, additionalServices: event.target.value }))} fullWidth />
            <TextField label="Discount" type="number" value={amounts.discount} onChange={(event) => setAmounts((current) => ({ ...current, discount: event.target.value }))} fullWidth />
          </Stack>
          <TextField label="Notes" value={amounts.notes} onChange={(event) => setAmounts((current) => ({ ...current, notes: event.target.value }))} multiline minRows={2} fullWidth />
          <Typography variant="caption">Room charges and 12% GST are computed by the server from the booking snapshot.</Typography>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={busy}>{busy ? 'Generating…' : 'Generate invoice'}</Button>
      </DialogActions>
    </Dialog>
  )
}

export default function BillingPage() {
  const toast = useToast()
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('generatedAt')
  const [sortDir, setSortDir] = useState('desc')
  const [invoiceId, setInvoiceId] = useState(null)
  const [paying, setPaying] = useState(null)
  const [generating, setGenerating] = useState(false)

  const { data, loading, error, reload } = useApi(
    () => billingService.list({ search: debounced || undefined, status: status || undefined, page, size, sort: `${sortBy},${sortDir}` }),
    [debounced, status, page, size, sortBy, sortDir],
  )

  const openPayment = async (row) => {
    try {
      const bill = await billingService.get(row.id)
      setPaying(bill)
    } catch (err) {
      toast.error(apiMessage(err))
    }
  }

  const columns = [
    {
      key: 'billNumber',
      header: 'Invoice',
      sortKey: 'billNumber',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 700, fontSize: '0.83rem' }}>{row.billNumber}</Typography>
          <Typography variant="caption">{row.bookingRef} · Room {row.roomNumber}</Typography>
        </Stack>
      ),
    },
    {
      key: 'guestName',
      header: 'Guest',
      sortKey: 'guestName',
      render: (row) => (
        <Stack>
          <Typography variant="body2">{row.guestName}</Typography>
          <Typography variant="caption">{formatDate(row.checkInDate)} → {formatDate(row.checkOutDate)}</Typography>
        </Stack>
      ),
    },
    { key: 'grandTotal', header: 'Total', sortKey: 'grandTotal', align: 'right', render: (row) => formatCurrency(row.grandTotal) },
    { key: 'amountPaid', header: 'Paid', sortKey: 'amountPaid', align: 'right', render: (row) => formatCurrency(row.amountPaid) },
    {
      key: 'balanceDue',
      header: 'Balance',
      sortKey: 'balanceDue',
      align: 'right',
      render: (row) => <Typography sx={{ fontWeight: 700, color: row.balanceDue > 0 ? 'warning.dark' : 'success.main' }}>{formatCurrency(row.balanceDue)}</Typography>,
    },
    { key: 'paymentStatus', header: 'Status', sortKey: 'paymentStatus', render: (row) => <StatusChip value={row.paymentStatus} /> },
    { key: 'generatedAt', header: 'Generated', sortKey: 'generatedAt', render: (row) => formatDateTime(row.generatedAt) },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button size="small" startIcon={<ReceiptLongRoundedIcon fontSize="small" />} onClick={() => setInvoiceId(row.id)}>Invoice</Button>
          <Button
            size="small"
            startIcon={<PaymentsRoundedIcon fontSize="small" />}
            disabled={row.paymentStatus === 'PAID' || row.balanceDue <= 0}
            onClick={() => openPayment(row)}
          >
            Pay
          </Button>
        </Stack>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Front desk"
        title="Billing"
        subtitle="Invoices with GST, settlements and printable guest receipts."
        actions={<Button variant="contained" onClick={() => setGenerating(true)}>Generate invoice</Button>}
      />

      <SectionCard
        title="Invoice register"
        subtitle={`${data?.totalElements ?? 0} invoice(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search invoice, guest or booking" />}
      >
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ mb: 2 }}>
          <TextField select size="small" label="Payment status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0) }} sx={{ minWidth: 190 }}>
            <MenuItem value="">All statuses</MenuItem>
            {PAYMENT_STATUSES.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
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
          emptyTitle="No invoices yet"
          emptyMessage="Invoices are generated at check-out or on demand for in-house guests."
        />
      </SectionCard>

      <InvoiceView open={Boolean(invoiceId)} onClose={() => setInvoiceId(null)} billId={invoiceId} />
      <PaymentDialog
        open={Boolean(paying)}
        bill={paying}
        onClose={() => setPaying(null)}
        onSaved={() => {
          reload()
          setInvoiceId(null)
        }}
      />
      <GenerateInvoiceDialog open={generating} onClose={() => setGenerating(false)} onSaved={reload} />
    </>
  )
}
