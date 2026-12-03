import { useState } from 'react'
import {
  Alert,
  Button,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Drawer,
  FormControlLabel,
  IconButton,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import AddCircleOutlineRoundedIcon from '@mui/icons-material/AddCircleOutlineRounded'
import RemoveCircleOutlineRoundedIcon from '@mui/icons-material/RemoveCircleOutlineRounded'
import EditRoundedIcon from '@mui/icons-material/EditRounded'
import HistoryRoundedIcon from '@mui/icons-material/HistoryRounded'
import CloseRoundedIcon from '@mui/icons-material/CloseRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import AmenityForm from '../../components/forms/AmenityForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { inventoryService } from '../../services/inventoryService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatCurrency, formatDateTime } from '../../utils/format'
import { humanize } from '../../constants'

function StockDialog(props) {
  if (!props.open || !props.amenity) return null
  return <StockDialogBody {...props} />
}

function StockDialogBody({ mode, amenity, onClose, onSaved }) {
  const toast = useToast()
  const [quantity, setQuantity] = useState('')
  const [unitCost, setUnitCost] = useState(String(amenity.unitCost))
  const [notes, setNotes] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async () => {
    setBusy(true)
    setError('')
    try {
      const payload = {
        amenityId: amenity.id,
        quantity: Number(quantity),
        unitCost: unitCost === '' ? null : Number(unitCost),
        notes: notes || null,
      }
      if (mode === 'in') {
        await inventoryService.stockIn(payload)
        toast.success(`Received ${quantity} ${amenity.unit} of ${amenity.amenityName}`)
      } else {
        await inventoryService.stockOut(payload)
        toast.success(`Issued ${quantity} ${amenity.unit} of ${amenity.amenityName}`)
      }
      onSaved?.()
      onClose()
    } catch (err) {
      setError(apiMessage(err, 'Could not update stock'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} maxWidth="xs" fullWidth>
      <DialogTitle>
        {mode === 'in' ? 'Stock in' : 'Stock out'} · {amenity.amenityName}
      </DialogTitle>
      <DialogContent dividers>
        {error ? <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert> : null}
        <Stack spacing={2}>
          <Alert severity="info">
            Current stock {amenity.stockQuantity} {amenity.unit}. Stock can never go negative.
          </Alert>
          <TextField label={`Quantity (${amenity.unit})`} type="number" value={quantity} onChange={(event) => setQuantity(event.target.value)} fullWidth autoFocus />
          {mode === 'in' ? (
            <TextField label="Unit cost (₹)" type="number" value={unitCost} onChange={(event) => setUnitCost(event.target.value)} fullWidth />
          ) : null}
          <TextField label="Notes / reference" value={notes} onChange={(event) => setNotes(event.target.value)} fullWidth multiline minRows={2} />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={busy || !quantity}>
          {busy ? 'Saving…' : mode === 'in' ? 'Add stock' : 'Issue stock'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}

function HistoryDrawer({ amenity, onClose }) {
  const { data, loading } = useApi(
    () => inventoryService.transactions({ amenityId: amenity.id, size: 25 }),
    [amenity?.id],
    { immediate: Boolean(amenity) },
  )

  return (
    <Drawer anchor="right" open={Boolean(amenity)} onClose={onClose} PaperProps={{ sx: { width: { xs: '100%', sm: 440 } } }}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ px: 3, py: 2 }}>
        <Typography variant="h3">{amenity?.amenityName} ledger</Typography>
        <IconButton onClick={onClose} aria-label="Close ledger"><CloseRoundedIcon fontSize="small" /></IconButton>
      </Stack>
      <Divider />
      <DialogContent sx={{ px: 3 }}>
        {loading ? (
          <Typography variant="body2" color="text.secondary">Loading movements…</Typography>
        ) : data?.content?.length ? (
          <Stack divider={<Divider />}>
            {data.content.map((txn) => (
              <Stack key={txn.id} spacing={0.4} sx={{ py: 1.3 }}>
                <Stack direction="row" justifyContent="space-between">
                  <Typography sx={{ fontWeight: 600, fontSize: '0.82rem' }}>{humanize(txn.txnType)}</Typography>
                  <Typography sx={{ fontWeight: 700, fontSize: '0.82rem' }}>
                    {txn.txnType === 'STOCK_OUT' ? '−' : '+'}{txn.quantity}
                  </Typography>
                </Stack>
                <Typography variant="caption">
                  Balance {txn.balanceAfter} · {formatDateTime(txn.createdAt)}
                </Typography>
                {txn.notes ? <Typography variant="caption">{txn.notes}</Typography> : null}
              </Stack>
            ))}
          </Stack>
        ) : (
          <Typography variant="body2" color="text.secondary">No movements recorded.</Typography>
        )}
      </DialogContent>
    </Drawer>
  )
}

export default function AmenitiesPage() {
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [lowStock, setLowStock] = useState(false)
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('amenityName')
  const [sortDir, setSortDir] = useState('asc')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [stock, setStock] = useState(null)
  const [history, setHistory] = useState(null)

  const { data, loading, error, reload } = useApi(
    () => inventoryService.amenities({ search: debounced || undefined, lowStock: lowStock || undefined, page, size, sort: `${sortBy},${sortDir}` }),
    [debounced, lowStock, page, size, sortBy, sortDir],
  )

  const columns = [
    {
      key: 'amenityName',
      header: 'Amenity',
      sortKey: 'amenityName',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.amenityName}</Typography>
          <Typography variant="caption">{row.unit}</Typography>
        </Stack>
      ),
    },
    {
      key: 'stockQuantity',
      header: 'In stock',
      sortKey: 'stockQuantity',
      align: 'right',
      render: (row) => (
        <Stack alignItems="flex-end">
          <Typography sx={{ fontWeight: 700 }}>{row.stockQuantity}</Typography>
          <StatusChip value={row.outOfStock ? 'URGENT' : row.lowStock ? 'HIGH' : 'ACTIVE'} label={row.outOfStock ? 'Out of stock' : row.lowStock ? 'Low' : 'Healthy'} />
        </Stack>
      ),
    },
    { key: 'reorderLevel', header: 'Reorder at', sortKey: 'reorderLevel', align: 'right', render: (row) => row.reorderLevel },
    { key: 'unitCost', header: 'Unit cost', sortKey: 'unitCost', align: 'right', render: (row) => formatCurrency(row.unitCost) },
    { key: 'stockValue', header: 'Stock value', align: 'right', render: (row) => formatCurrency(row.stockValue) },
    { key: 'lastUpdated', header: 'Last updated', render: (row) => formatDateTime(row.lastUpdated) },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button size="small" startIcon={<AddCircleOutlineRoundedIcon fontSize="small" />} onClick={() => setStock({ mode: 'in', amenity: row })}>In</Button>
          <Button size="small" startIcon={<RemoveCircleOutlineRoundedIcon fontSize="small" />} onClick={() => setStock({ mode: 'out', amenity: row })}>Out</Button>
          <IconButton size="small" aria-label="History" onClick={() => setHistory(row)}><HistoryRoundedIcon fontSize="small" /></IconButton>
          <IconButton size="small" aria-label="Edit amenity" onClick={() => { setEditing(row); setFormOpen(true) }}><EditRoundedIcon fontSize="small" /></IconButton>
        </Stack>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Procurement"
        title="Amenities"
        subtitle="Stock levels, reorder alerts and every movement in the inventory ledger."
        actions={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => { setEditing(null); setFormOpen(true) }}>Add amenity</Button>}
      />

      <SectionCard
        title="Amenity stock"
        subtitle={`${data?.totalElements ?? 0} item(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search amenity" />}
      >
        <Stack direction="row" spacing={2} alignItems="center" sx={{ mb: 2 }}>
          <FormControlLabel
            control={<Checkbox checked={lowStock} onChange={(event) => { setLowStock(event.target.checked); setPage(0) }} />}
            label={<Typography variant="body2">Only low stock</Typography>}
          />
          <Button variant="text" onClick={() => { setLowStock(false); setSearch(''); setPage(0) }}>Reset filters</Button>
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
          emptyTitle="No amenities found"
          emptyMessage="Add the supplies your housekeeping team uses."
        />
      </SectionCard>

      <AmenityForm open={formOpen} amenity={editing} onClose={() => { setFormOpen(false); setEditing(null) }} onSaved={reload} />
      <StockDialog
        open={Boolean(stock)}
        mode={stock?.mode}
        amenity={stock?.amenity}
        onClose={() => setStock(null)}
        onSaved={reload}
      />
      <HistoryDrawer amenity={history} onClose={() => setHistory(null)} />
    </>
  )
}
