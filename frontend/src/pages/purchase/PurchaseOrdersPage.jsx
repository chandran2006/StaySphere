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
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import PurchaseOrderForm from '../../components/forms/PurchaseOrderForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { useAuth } from '../../context/auth'
import { purchaseService } from '../../services/purchaseService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PO_STATUSES, humanize } from '../../constants'
import { formatCurrency, formatDate, formatDateTime } from '../../utils/format'

function ReceiveDialog(props) {
  if (!props.open || !props.order) return null
  return <ReceiveDialogBody {...props} />
}

function ReceiveDialogBody({ order, onClose, onSaved }) {
  const toast = useToast()
  const [quantities, setQuantities] = useState(() => {
    const initial = {}
    order.lines.forEach((line) => {
      initial[line.id] = line.pendingQuantity !== undefined
        ? Number(line.pendingQuantity)
        : Math.max(0, Number(line.quantity) - Number(line.receivedQuantity || 0))
    })
    return initial
  })
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const submit = async () => {
    const lines = Object.entries(quantities)
      .map(([id, quantity]) => ({ lineId: Number(id), receivedQuantity: Number(quantity) }))
      .filter((line) => line.receivedQuantity > 0)
    if (lines.length === 0) {
      setError('Enter at least one received quantity')
      return
    }
    setBusy(true)
    setError('')
    try {
      await purchaseService.receive(order.id, { lines })
      toast.success('Goods received and stock updated')
      onSaved?.()
      onClose()
    } catch (err) {
      setError(apiMessage(err, 'Could not receive the order'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} maxWidth="sm" fullWidth>
      <DialogTitle>Receive goods · {order.poNumber}</DialogTitle>
      <DialogContent dividers>
        {error ? <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert> : null}
        <Alert severity="info" sx={{ mb: 2 }}>
          Stock increases only for quantities recorded here. Partial receipts are supported.
        </Alert>
        <Stack spacing={2}>
          {order.lines.map((line) => {
            const pending = line.pendingQuantity !== undefined
              ? Number(line.pendingQuantity)
              : Math.max(0, Number(line.quantity) - Number(line.receivedQuantity || 0))
            return (
              <Stack key={line.id} direction="row" spacing={2} alignItems="center">
                <Box sx={{ flex: 1 }}>
                  <Typography sx={{ fontWeight: 600, fontSize: '0.85rem' }}>{line.amenityName}</Typography>
                  <Typography variant="caption">
                    Ordered {line.quantity} {line.unit} · received {line.receivedQuantity || 0} · pending {pending}
                  </Typography>
                </Box>
                <TextField
                  label="Receive"
                  type="number"
                  size="small"
                  value={quantities[line.id] ?? ''}
                  onChange={(event) => setQuantities((current) => ({ ...current, [line.id]: event.target.value }))}
                  inputProps={{ min: 0, max: pending }}
                  sx={{ width: 120 }}
                  disabled={pending === 0}
                />
              </Stack>
            )
          })}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={busy}>{busy ? 'Receiving…' : 'Receive stock'}</Button>
      </DialogActions>
    </Dialog>
  )
}

export default function PurchaseOrdersPage() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const isAdmin = hasRole('ADMIN')
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('orderDate')
  const [sortDir, setSortDir] = useState('desc')
  const [createOpen, setCreateOpen] = useState(false)
  const [detailsId, setDetailsId] = useState(null)
  const [receiving, setReceiving] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const { data, loading, error, reload } = useApi(
    () => purchaseService.list({ search: debounced || undefined, status: status || undefined, page, size, sort: `${sortBy},${sortDir}` }),
    [debounced, status, page, size, sortBy, sortDir],
  )

  const details = useApi(() => purchaseService.get(detailsId), [detailsId], { immediate: Boolean(detailsId) })

  const act = async (order, action) => {
    setBusyId(order.id)
    try {
      if (action === 'submit') await purchaseService.submit(order.id)
      if (action === 'approve') await purchaseService.approve(order.id)
      if (action === 'order') await purchaseService.order(order.id)
      if (action === 'cancel') await purchaseService.cancel(order.id)
      toast.success(`Purchase order ${order.poNumber} updated`)
      reload()
      if (detailsId === order.id) details.reload({ silent: true })
    } catch (err) {
      toast.error(apiMessage(err, 'Could not update the purchase order'))
    } finally {
      setBusyId(null)
    }
  }

  const actionsFor = (row) => {
    const buttons = []
    if (row.status === 'DRAFT') {
      buttons.push({ label: 'Submit', action: 'submit' })
      buttons.push({ label: 'Cancel', action: 'cancel', color: 'error' })
    }
    if (row.status === 'PENDING_APPROVAL' && isAdmin) buttons.push({ label: 'Approve', action: 'approve', variant: 'contained' })
    if (row.status === 'APPROVED') buttons.push({ label: 'Mark ordered', action: 'order' })
    return buttons
  }

  const columns = [
    {
      key: 'poNumber',
      header: 'Order',
      sortKey: 'poNumber',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 700, fontSize: '0.83rem' }}>{row.poNumber}</Typography>
          <Typography variant="caption">{formatDate(row.orderDate)} · {row.vendorName}</Typography>
        </Stack>
      ),
    },
    { key: 'status', header: 'Status', sortKey: 'status', render: (row) => <StatusChip value={row.status} /> },
    { key: 'totalAmount', header: 'Total', sortKey: 'totalAmount', align: 'right', render: (row) => formatCurrency(row.totalAmount) },
    { key: 'expectedDeliveryDate', header: 'Expected', sortKey: 'expectedDeliveryDate', render: (row) => formatDate(row.expectedDeliveryDate) },
    { key: 'createdBy', header: 'Created by', render: (row) => row.createdBy || '—' },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end" flexWrap="wrap" useFlexGap>
          <Button size="small" onClick={() => setDetailsId(row.id)}>View</Button>
          {actionsFor(row).map((button) => (
            <Button
              key={button.action}
              size="small"
              color={button.color || 'primary'}
              variant={button.variant || 'text'}
              disabled={busyId === row.id}
              onClick={() => act(row, button.action)}
            >
              {button.label}
            </Button>
          ))}
          {['APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED'].includes(row.status) ? (
            <Button size="small" variant="contained" onClick={() => setReceiving(row)}>Receive</Button>
          ) : null}
        </Stack>
      ),
    },
  ]

  const order = details.data

  return (
    <>
      <PageHeader
        eyebrow="Procurement"
        title="Purchase orders"
        subtitle="Raise, approve and receive supply orders. Only administrators can approve."
        actions={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setCreateOpen(true)}>New purchase order</Button>}
      />

      <SectionCard
        title="Orders"
        subtitle={`${data?.totalElements ?? 0} order(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search PO number or vendor" />}
      >
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ mb: 2 }}>
          <TextField select size="small" label="Status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0) }} sx={{ minWidth: 210 }}>
            <MenuItem value="">All statuses</MenuItem>
            {PO_STATUSES.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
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
          emptyTitle="No purchase orders"
          emptyMessage="Create an order when amenities run low."
        />
      </SectionCard>

      <PurchaseOrderForm open={createOpen} onClose={() => setCreateOpen(false)} onSaved={reload} />
      <ReceiveDialog open={Boolean(receiving)} order={receiving} onClose={() => setReceiving(null)} onSaved={reload} />

      <Drawer anchor="right" open={Boolean(detailsId)} onClose={() => setDetailsId(null)} PaperProps={{ sx: { width: { xs: '100%', sm: 520 } } }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ px: 3, py: 2 }}>
          <Typography variant="h3">Purchase order</Typography>
          <IconButton onClick={() => setDetailsId(null)} aria-label="Close details"><CloseRoundedIcon fontSize="small" /></IconButton>
        </Stack>
        <Divider />
        <DialogContent sx={{ px: 3 }}>
          {order ? (
            <>
              <Stack direction="row" justifyContent="space-between" alignItems="center">
                <Box>
                  <Typography sx={{ fontWeight: 800 }}>{order.poNumber}</Typography>
                  <Typography variant="caption">{order.vendorName} · {formatDate(order.orderDate)}</Typography>
                </Box>
                <StatusChip value={order.status} />
              </Stack>
              <Stack spacing={1} sx={{ mt: 2 }}>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Expected delivery</Typography><Typography variant="body2">{formatDate(order.expectedDeliveryDate)}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Created by</Typography><Typography variant="body2">{order.createdBy || '—'}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Approved by</Typography><Typography variant="body2">{order.approvedBy || '—'}</Typography></Stack>
                <Stack direction="row" justifyContent="space-between"><Typography variant="body2" color="text.secondary">Last updated</Typography><Typography variant="body2">{formatDateTime(order.updatedAt || order.orderDate)}</Typography></Stack>
              </Stack>

              <Divider sx={{ my: 2 }} />
              <Typography variant="h5" sx={{ mb: 1 }}>Order lines</Typography>
              <Stack divider={<Divider />}>
                {order.lines.map((line) => (
                  <Stack key={line.id} direction="row" justifyContent="space-between" sx={{ py: 1 }}>
                    <Box>
                      <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{line.amenityName}</Typography>
                      <Typography variant="caption">
                        {line.quantity} {line.unit} @ {formatCurrency(line.unitPrice)} · received {line.receivedQuantity || 0}
                      </Typography>
                    </Box>
                    <Typography sx={{ fontWeight: 700, fontSize: '0.84rem' }}>{formatCurrency(line.lineTotal)}</Typography>
                  </Stack>
                ))}
              </Stack>
              {order.notes ? <Alert severity="info" sx={{ mt: 2 }}>{order.notes}</Alert> : null}
              <Divider sx={{ my: 2 }} />
              <Stack direction="row" justifyContent="space-between">
                <Typography variant="h5">Total</Typography>
                <Typography variant="h4">{formatCurrency(order.totalAmount)}</Typography>
              </Stack>
            </>
          ) : (
            <Typography variant="body2" color="text.secondary">Loading order…</Typography>
          )}
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          {order && ['APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED'].includes(order.status) ? (
            <Button onClick={() => { setReceiving(order); setDetailsId(null) }}>Receive stock</Button>
          ) : null}
          {order && order.status === 'PENDING_APPROVAL' && isAdmin ? (
            <Button variant="contained" onClick={() => act(order, 'approve')}>Approve</Button>
          ) : null}
          <Button onClick={() => setDetailsId(null)}>Close</Button>
        </DialogActions>
      </Drawer>
    </>
  )
}
