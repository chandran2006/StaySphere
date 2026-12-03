import { useState } from 'react'
import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Stack,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import EditRoundedIcon from '@mui/icons-material/EditRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import VendorForm from '../../components/forms/VendorForm'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import EmptyState from '../../components/common/EmptyState'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { vendorService } from '../../services/vendorService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatCurrency, formatDate } from '../../utils/format'

function HistoryDialog({ vendor, onClose }) {
  const { data, loading } = useApi(() => vendorService.purchaseOrders(vendor.id), [vendor?.id], { immediate: Boolean(vendor) })
  return (
    <Dialog open={Boolean(vendor)} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>{vendor?.vendorName} · purchase history</DialogTitle>
      <DialogContent dividers>
        {loading ? (
          <Typography variant="body2" color="text.secondary">Loading orders…</Typography>
        ) : data?.length ? (
          <Stack divider={<Divider />}>
            {data.map((po) => (
              <Stack key={po.id} direction="row" justifyContent="space-between" alignItems="center" sx={{ py: 1.3 }}>
                <Stack>
                  <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{po.poNumber}</Typography>
                  <Typography variant="caption">{formatDate(po.orderDate)} · {po.lines?.length || po.lineCount || 0} line(s)</Typography>
                </Stack>
                <Stack alignItems="flex-end" spacing={0.4}>
                  <Typography sx={{ fontWeight: 700, fontSize: '0.84rem' }}>{formatCurrency(po.totalAmount)}</Typography>
                  <StatusChip value={po.status} />
                </Stack>
              </Stack>
            ))}
          </Stack>
        ) : (
          <EmptyState compact title="No purchase orders" message="Orders placed with this vendor will appear here." />
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  )
}

export default function VendorsPage() {
  const toast = useToast()
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('vendorName')
  const [sortDir, setSortDir] = useState('asc')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [history, setHistory] = useState(null)
  const [toggling, setToggling] = useState(null)
  const [busy, setBusy] = useState(false)

  const { data, loading, error, reload } = useApi(
    () => vendorService.list({ search: debounced || undefined, page, size, sort: `${sortBy},${sortDir}` }),
    [debounced, page, size, sortBy, sortDir],
  )

  const toggle = async () => {
    setBusy(true)
    try {
      await vendorService.setStatus(toggling.id, toggling.active ? 'INACTIVE' : 'ACTIVE')
      toast.success(`Vendor ${toggling.active ? 'deactivated' : 'activated'}`)
      setToggling(null)
      reload()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not change the vendor status'))
    } finally {
      setBusy(false)
    }
  }

  const columns = [
    {
      key: 'vendorName',
      header: 'Vendor',
      sortKey: 'vendorName',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.vendorName}</Typography>
          <Typography variant="caption">{row.email}</Typography>
        </Stack>
      ),
    },
    { key: 'contactPerson', header: 'Contact', render: (row) => <Stack><Typography variant="body2">{row.contactPerson}</Typography><Typography variant="caption">{row.phone}</Typography></Stack> },
    { key: 'address', header: 'Address', render: (row) => <Typography variant="caption">{row.address}</Typography> },
    { key: 'status', header: 'Status', render: (row) => <StatusChip value={row.active ? 'ACTIVE' : 'INACTIVE'} /> },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button size="small" onClick={() => setHistory(row)}>History</Button>
          <Button size="small" onClick={() => setToggling(row)}>{row.active ? 'Deactivate' : 'Activate'}</Button>
          <Button size="small" startIcon={<EditRoundedIcon fontSize="small" />} onClick={() => { setEditing(row); setFormOpen(true) }}>Edit</Button>
        </Stack>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Procurement"
        title="Vendors"
        subtitle="Approved suppliers for housekeeping and maintenance supplies."
        actions={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => { setEditing(null); setFormOpen(true) }}>Add vendor</Button>}
      />

      <SectionCard
        title="Vendor directory"
        subtitle={`${data?.totalElements ?? 0} vendor(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search vendor or contact" />}
      >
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
          emptyTitle="No vendors found"
          emptyMessage="Add a supplier to raise purchase orders."
        />
      </SectionCard>

      <VendorForm open={formOpen} vendor={editing} onClose={() => { setFormOpen(false); setEditing(null) }} onSaved={reload} />
      <HistoryDialog vendor={history} onClose={() => setHistory(null)} />
      <ConfirmDialog
        open={Boolean(toggling)}
        title={toggling?.active ? 'Deactivate vendor' : 'Activate vendor'}
        message={toggling?.active ? `${toggling?.vendorName} cannot receive new purchase orders while inactive.` : `${toggling?.vendorName} will be available for new purchase orders.`}
        confirmLabel={toggling?.active ? 'Deactivate' : 'Activate'}
        destructive={Boolean(toggling?.active)}
        busy={busy}
        onClose={() => setToggling(null)}
        onConfirm={toggle}
      />
    </>
  )
}
