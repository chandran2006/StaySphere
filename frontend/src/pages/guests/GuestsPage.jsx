import { useState } from 'react'
import {
  Button,
  DialogActions,
  DialogContent,
  Divider,
  Drawer,
  IconButton,
  Stack,
  Tab,
  Tabs,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import EditRoundedIcon from '@mui/icons-material/EditRounded'
import PersonOffRoundedIcon from '@mui/icons-material/PersonOffRounded'
import CloseRoundedIcon from '@mui/icons-material/CloseRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import StatusChip from '../../components/common/StatusChip'
import SearchField from '../../components/common/SearchField'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import EmptyState from '../../components/common/EmptyState'
import GuestForm from '../../components/forms/GuestForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { guestService } from '../../services/guestService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatCurrency, formatDate, formatDateTime } from '../../utils/format'
import { humanize } from '../../constants'

export default function GuestsPage() {
  const toast = useToast()
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('createdAt')
  const [sortDir, setSortDir] = useState('desc')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [deactivating, setDeactivating] = useState(null)
  const [busy, setBusy] = useState(false)
  const [profileId, setProfileId] = useState(null)
  const [tab, setTab] = useState(0)

  const { data, loading, error, reload } = useApi(
    () => guestService.list({ search: debounced || undefined, page, size, sort: `${sortBy},${sortDir}` }),
    [debounced, page, size, sortBy, sortDir],
  )

  const profile = useApi(() => guestService.profile(profileId), [profileId], { immediate: Boolean(profileId) })
  const bookings = useApi(() => guestService.bookings(profileId), [profileId], { immediate: Boolean(profileId) })
  const bills = useApi(() => guestService.bills(profileId), [profileId], { immediate: Boolean(profileId) })

  const handleDeactivate = async () => {
    setBusy(true)
    try {
      await guestService.deactivate(deactivating.id)
      toast.success('Guest deactivated')
      setDeactivating(null)
      reload()
    } catch (err) {
      toast.error(apiMessage(err, 'Could not deactivate the guest'))
    } finally {
      setBusy(false)
    }
  }

  const closeProfile = () => {
    setProfileId(null)
    setTab(0)
  }

  const columns = [
    {
      key: 'name',
      header: 'Guest',
      sortKey: 'firstName',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{row.fullName}</Typography>
          <Typography variant="caption">{row.email}</Typography>
        </Stack>
      ),
    },
    { key: 'phone', header: 'Phone' },
    {
      key: 'idProof',
      header: 'ID proof',
      render: (row) =>
        row.idProofNumber ? (
          <Stack>
            <Typography variant="body2">{row.idProofNumber}</Typography>
            <Typography variant="caption">{humanize(row.idProofType)}</Typography>
          </Stack>
        ) : (
          '—'
        ),
    },
    { key: 'createdAt', header: 'Registered', sortKey: 'createdAt', render: (row) => formatDate(row.createdAt) },
    { key: 'active', header: 'Status', render: (row) => <StatusChip value={row.active ? 'ACTIVE' : 'INACTIVE'} /> },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button size="small" onClick={() => setProfileId(row.id)}>
            View
          </Button>
          <IconButton
            size="small"
            aria-label="Edit guest"
            onClick={() => {
              setEditing(row)
              setFormOpen(true)
            }}
          >
            <EditRoundedIcon fontSize="small" />
          </IconButton>
          <IconButton
            size="small"
            aria-label="Deactivate guest"
            disabled={!row.active}
            onClick={() => setDeactivating(row)}
          >
            <PersonOffRoundedIcon fontSize="small" />
          </IconButton>
        </Stack>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Front desk"
        title="Guests"
        subtitle="Registered guest profiles with stay history and billing."
        actions={
          <Button
            variant="contained"
            startIcon={<AddRoundedIcon />}
            onClick={() => {
              setEditing(null)
              setFormOpen(true)
            }}
          >
            Register guest
          </Button>
        }
      />

      <SectionCard
        title="Guest directory"
        subtitle={`${data?.totalElements ?? 0} guest record(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search name, email, phone or ID" />}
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
          onSortChange={(key, dir) => {
            setSortBy(key)
            setSortDir(dir)
          }}
          emptyTitle="No guests found"
          emptyMessage="Register a guest to start taking bookings."
          emptyAction={{
            label: 'Register guest',
            onClick: () => {
              setEditing(null)
              setFormOpen(true)
            },
          }}
        />
      </SectionCard>

      <GuestForm
        open={formOpen}
        guest={editing}
        onClose={() => {
          setFormOpen(false)
          setEditing(null)
        }}
        onSaved={reload}
      />

      <ConfirmDialog
        open={Boolean(deactivating)}
        title="Deactivate guest"
        message={`${deactivating?.fullName} will keep their booking history but cannot be used for new reservations.`}
        confirmLabel="Deactivate"
        destructive
        busy={busy}
        onClose={() => setDeactivating(null)}
        onConfirm={handleDeactivate}
      />

      <Drawer anchor="right" open={Boolean(profileId)} onClose={closeProfile} PaperProps={{ sx: { width: { xs: '100%', sm: 480 } } }}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ px: 3, py: 2 }}>
          <Typography variant="h3">Guest profile</Typography>
          <IconButton onClick={closeProfile} aria-label="Close profile">
            <CloseRoundedIcon fontSize="small" />
          </IconButton>
        </Stack>
        <Divider />
        <DialogContent sx={{ px: 3 }}>
          {profile.data?.guest ? (
            <>
              <Typography variant="h2" sx={{ fontSize: '1.3rem' }}>
                {profile.data.guest.fullName}
              </Typography>
              <Typography variant="body2" color="text.secondary">
                {profile.data.guest.email} · {profile.data.guest.phone}
              </Typography>
              <Typography variant="caption" sx={{ display: 'block', mt: 0.5 }}>
                {profile.data.guest.idProofType
                  ? `${humanize(profile.data.guest.idProofType)} ${profile.data.guest.idProofNumber || ''}`
                  : 'ID not captured'}{' '}
                · Registered {formatDate(profile.data.guest.createdAt)}
              </Typography>

              <Stack direction="row" spacing={2} sx={{ mt: 2.5 }}>
                <Stack>
                  <Typography variant="caption">Completed stays</Typography>
                  <Typography variant="h3">{profile.data.totalStays}</Typography>
                </Stack>
                <Stack>
                  <Typography variant="caption">Active bookings</Typography>
                  <Typography variant="h3">{profile.data.activeBookings}</Typography>
                </Stack>
                <Stack>
                  <Typography variant="caption">Lifetime spend</Typography>
                  <Typography variant="h3">{formatCurrency(profile.data.totalSpending)}</Typography>
                </Stack>
              </Stack>

              <Tabs value={tab} onChange={(_, value) => setTab(value)} sx={{ mt: 2.5, borderBottom: '1px solid', borderColor: 'divider' }}>
                <Tab label={`Bookings (${bookings.data?.length || 0})`} />
                <Tab label={`Invoices (${bills.data?.length || 0})`} />
              </Tabs>

              {tab === 0 ? (
                bookings.data?.length ? (
                  <Stack divider={<Divider />} sx={{ mt: 1 }}>
                    {bookings.data.map((booking) => (
                      <Stack key={booking.id} spacing={0.5} sx={{ py: 1.4 }}>
                        <Stack direction="row" justifyContent="space-between">
                          <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{booking.bookingRef}</Typography>
                          <StatusChip value={booking.status} />
                        </Stack>
                        <Typography variant="caption">
                          Room {booking.roomNumber} · {formatDate(booking.checkInDate)} → {formatDate(booking.checkOutDate)}
                        </Typography>
                        <Typography variant="caption">{formatCurrency(booking.totalAmount)}</Typography>
                      </Stack>
                    ))}
                  </Stack>
                ) : (
                  <EmptyState compact title="No bookings yet" />
                )
              ) : bills.data?.length ? (
                <Stack divider={<Divider />} sx={{ mt: 1 }}>
                  {bills.data.map((bill) => (
                    <Stack key={bill.id} spacing={0.5} sx={{ py: 1.4 }}>
                      <Stack direction="row" justifyContent="space-between">
                        <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{bill.billNumber}</Typography>
                        <StatusChip value={bill.paymentStatus} />
                      </Stack>
                      <Typography variant="caption">{formatDateTime(bill.generatedAt)}</Typography>
                      <Typography variant="caption">
                        {formatCurrency(bill.grandTotal)} · balance {formatCurrency(bill.balanceDue)}
                      </Typography>
                    </Stack>
                  ))}
                </Stack>
              ) : (
                <EmptyState compact title="No invoices yet" />
              )}
            </>
          ) : (
            <Typography variant="body2" color="text.secondary">
              Loading profile…
            </Typography>
          )}
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button
            onClick={() => {
              setEditing(profile.data?.guest)
              setFormOpen(true)
            }}
            disabled={!profile.data?.guest}
          >
            Edit guest
          </Button>
          <Button variant="contained" onClick={closeProfile}>
            Close
          </Button>
        </DialogActions>
      </Drawer>
    </>
  )
}
