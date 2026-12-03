import { useState } from 'react'
import { Button, MenuItem, Stack, TextField, Typography } from '@mui/material'
import PersonAddAltRoundedIcon from '@mui/icons-material/PersonAddAltRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import UserForm from '../../components/forms/UserForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { useAuth } from '../../context/auth'
import { userService } from '../../services/authService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { ROLE_LABELS } from '../../constants'
import { formatDateTime } from '../../utils/format'

export default function UsersPage() {
  const { user } = useAuth()
  const toast = useToast()
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [role, setRole] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [formOpen, setFormOpen] = useState(false)
  const [toggling, setToggling] = useState(null)
  const [busy, setBusy] = useState(false)

  const { data, loading, error, reload } = useApi(
    () => userService.list({ search: debounced || undefined, page, size, sort: 'username,asc' }),
    [debounced, page, size],
  )

  const rows = (data?.content || []).filter((row) => (role ? (row.roles || []).includes(role) : true))

  const toggle = async () => {
    setBusy(true)
    try {
      await userService.setActive(toggling.id, !toggling.active)
      toast.success(`Account ${toggling.active ? 'deactivated' : 'activated'}`)
      setToggling(null)
      reload()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not change the account status'))
    } finally {
      setBusy(false)
    }
  }

  const columns = [
    {
      key: 'username',
      header: 'Account',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.fullName}</Typography>
          <Typography variant="caption">{row.username} · {row.email}</Typography>
        </Stack>
      ),
    },
    {
      key: 'role',
      header: 'Roles',
      render: (row) => (
        <Stack direction="row" spacing={0.5} flexWrap="wrap" useFlexGap>
          {(row.roles || []).map((name) => (
            <StatusChip key={name} value="ASSIGNED" label={ROLE_LABELS[name] || name} />
          ))}
        </Stack>
      ),
    },
    { key: 'phone', header: 'Phone', render: (row) => row.phone || '—' },
    { key: 'lastLoginAt', header: 'Last login', render: (row) => (row.lastLoginAt ? formatDateTime(row.lastLoginAt) : 'Never') },
    { key: 'createdAt', header: 'Created', render: (row) => formatDateTime(row.createdAt) },
    { key: 'active', header: 'Status', render: (row) => <StatusChip value={row.active ? 'ACTIVE' : 'INACTIVE'} /> },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Button
          size="small"
          color={row.active ? 'error' : 'primary'}
          disabled={row.username === user?.username}
          onClick={() => setToggling(row)}
        >
          {row.active ? 'Deactivate' : 'Activate'}
        </Button>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Administration"
        title="User accounts"
        subtitle="Role-based access for administrators, reception, housekeeping and purchase."
        actions={<Button variant="contained" startIcon={<PersonAddAltRoundedIcon />} onClick={() => setFormOpen(true)}>Create account</Button>}
      />

      <SectionCard
        title="Accounts"
        subtitle={`${data?.totalElements ?? 0} account(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search username, name or email" />}
      >
        <Stack direction="row" spacing={1.5} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
          <TextField select size="small" label="Role" value={role} onChange={(event) => { setRole(event.target.value); setPage(0) }} sx={{ minWidth: 190 }}>
            <MenuItem value="">All roles</MenuItem>
            {Object.entries(ROLE_LABELS).map(([value, label]) => <MenuItem key={value} value={value}>{label}</MenuItem>)}
          </TextField>
          <Button variant="text" onClick={() => { setRole(''); setSearch(''); setPage(0) }}>Reset filters</Button>
        </Stack>

        <DataTable
          columns={columns}
          rows={rows}
          loading={loading}
          error={error}
          onRetry={reload}
          page={page}
          size={size}
          totalElements={data?.totalElements || 0}
          totalPages={data?.totalPages || 1}
          onPageChange={setPage}
          emptyTitle="No accounts found"
          emptyMessage="Create the first user account."
        />
      </SectionCard>

      <UserForm open={formOpen} onClose={() => setFormOpen(false)} onSaved={reload} />
      <ConfirmDialog
        open={Boolean(toggling)}
        title={toggling?.active ? 'Deactivate account' : 'Activate account'}
        message={
          toggling?.active
            ? `${toggling?.username} will be signed out and blocked from the API immediately. Audit history is retained.`
            : `${toggling?.username} will be able to sign in again with their existing password.`
        }
        confirmLabel={toggling?.active ? 'Deactivate' : 'Activate'}
        destructive={Boolean(toggling?.active)}
        busy={busy}
        onClose={() => setToggling(null)}
        onConfirm={toggle}
      />
    </>
  )
}
