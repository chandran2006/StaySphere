import { useState } from 'react'
import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  Tab,
  Tabs,
  TextField,
  Typography,
} from '@mui/material'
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
import { ACCOUNT_STATUSES, ROLE_LABELS } from '../../constants'
import { formatDateTime } from '../../utils/format'

export default function UsersPage() {
  const { user } = useAuth()
  const toast = useToast()
  const [tab, setTab] = useState(0)
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [role, setRole] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [formOpen, setFormOpen] = useState(false)
  const [toggling, setToggling] = useState(null)
  const [rejecting, setRejecting] = useState(null)
  const [roleTarget, setRoleTarget] = useState(null)
  const [newRole, setNewRole] = useState('RECEPTION')
  const [busy, setBusy] = useState(false)

  const accounts = useApi(
    () =>
      userService.list({
        search: debounced || undefined,
        status: status || undefined,
        role: role || undefined,
        page,
        size,
        sort: 'username,asc',
      }),
    [debounced, status, role, page, size],
  )

  const pending = useApi(
    () => userService.pending({ page, size, sort: 'createdAt,asc' }),
    [page, size],
  )

  const run = async (action, successMessage) => {
    setBusy(true)
    try {
      await action()
      toast.success(successMessage)
      accounts.reload()
      pending.reload()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not update the account'))
    } finally {
      setBusy(false)
    }
  }

  const approve = (row) => run(() => userService.approve(row.id), `${row.username} approved`)
  const reject = (row) =>
    run(() => userService.reject(row.id), `${row.username} rejected`).then(() => setRejecting(null))
  const toggle = (row) =>
    run(
      () => userService.setActive(row.id, !row.active),
      `Account ${row.active ? 'deactivated' : 'activated'}`,
    ).then(() => setToggling(null))
  const changeRole = () =>
    run(
      () => userService.setRole(roleTarget.id, newRole),
      `${roleTarget?.username} is now ${ROLE_LABELS[newRole] || newRole}`,
    ).then(() => setRoleTarget(null))

  const accountColumns = [
    {
      key: 'username',
      header: 'Account',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.fullName}</Typography>
          <Typography variant="caption">
            {row.username} · {row.email}
          </Typography>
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
    {
      key: 'lastLoginAt',
      header: 'Last login',
      render: (row) => (row.lastLoginAt ? formatDateTime(row.lastLoginAt) : 'Never'),
    },
    { key: 'createdAt', header: 'Created', render: (row) => formatDateTime(row.createdAt) },
    {
      key: 'accountStatus',
      header: 'Status',
      render: (row) => <StatusChip value={row.accountStatus || (row.active ? 'ACTIVE' : 'DISABLED')} />,
    },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button
            size="small"
            onClick={() => {
              setRoleTarget(row)
              setNewRole(row.roles?.[0] || 'RECEPTION')
            }}
          >
            Role
          </Button>
          <Button
            size="small"
            color={row.active ? 'error' : 'primary'}
            disabled={row.username === user?.username}
            onClick={() => setToggling(row)}
          >
            {row.active ? 'Deactivate' : 'Activate'}
          </Button>
        </Stack>
      ),
    },
  ]

  const pendingColumns = [
    {
      key: 'username',
      header: 'Applicant',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.fullName}</Typography>
          <Typography variant="caption">
            {row.username} · {row.email} · {row.phone || 'no phone'}
          </Typography>
        </Stack>
      ),
    },
    {
      key: 'role',
      header: 'Requested role',
      render: (row) => (row.roles || []).map((name) => ROLE_LABELS[name] || name).join(', '),
    },
    { key: 'createdAt', header: 'Requested', render: (row) => formatDateTime(row.createdAt) },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button size="small" variant="contained" disabled={busy} onClick={() => approve(row)}>
            Approve
          </Button>
          <Button size="small" color="error" disabled={busy} onClick={() => setRejecting(row)}>
            Reject
          </Button>
        </Stack>
      ),
    },
  ]

  const showingPending = tab === 0

  return (
    <>
      <PageHeader
        eyebrow="Administration"
        title="User accounts"
        subtitle="Approve staff registrations and manage role-based access."
        actions={
          <Button variant="contained" startIcon={<PersonAddAltRoundedIcon />} onClick={() => setFormOpen(true)}>
            Create account
          </Button>
        }
      />

      <SectionCard
        title={showingPending ? 'Pending registrations' : 'Accounts'}
        subtitle={
          showingPending
            ? `${pending.data?.totalElements ?? 0} awaiting approval`
            : `${accounts.data?.totalElements ?? 0} account(s)`
        }
        action={
          showingPending ? null : (
            <SearchField
              value={search}
              onChange={(value) => {
                setSearch(value)
                setPage(0)
              }}
              placeholder="Search username, name or email"
            />
          )
        }
      >
        <Tabs
          value={tab}
          onChange={(_, value) => {
            setTab(value)
            setPage(0)
          }}
          sx={{ mb: 2, borderBottom: '1px solid', borderColor: 'divider' }}
        >
          <Tab label={`Pending${pending.data?.totalElements ? ` (${pending.data.totalElements})` : ''}`} />
          <Tab label="All accounts" />
        </Tabs>

        {showingPending ? (
          <DataTable
            columns={pendingColumns}
            rows={pending.data?.content || []}
            loading={pending.loading}
            error={pending.error}
            onRetry={pending.reload}
            page={page}
            size={size}
            totalElements={pending.data?.totalElements || 0}
            totalPages={pending.data?.totalPages || 1}
            onPageChange={setPage}
            emptyTitle="No pending registrations"
            emptyMessage="New staff signups appear here for approval."
          />
        ) : (
          <>
            <Stack direction="row" spacing={1.5} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
              <TextField
                select
                size="small"
                label="Role"
                value={role}
                onChange={(event) => {
                  setRole(event.target.value)
                  setPage(0)
                }}
                sx={{ minWidth: 180 }}
              >
                <MenuItem value="">All roles</MenuItem>
                {Object.entries(ROLE_LABELS).map(([value, label]) => (
                  <MenuItem key={value} value={value}>
                    {label}
                  </MenuItem>
                ))}
              </TextField>
              <TextField
                select
                size="small"
                label="Status"
                value={status}
                onChange={(event) => {
                  setStatus(event.target.value)
                  setPage(0)
                }}
                sx={{ minWidth: 170 }}
              >
                <MenuItem value="">All statuses</MenuItem>
                {ACCOUNT_STATUSES.map((value) => (
                  <MenuItem key={value} value={value}>
                    {value.charAt(0) + value.slice(1).toLowerCase()}
                  </MenuItem>
                ))}
              </TextField>
              <Button
                variant="text"
                onClick={() => {
                  setRole('')
                  setStatus('')
                  setSearch('')
                  setPage(0)
                }}
              >
                Reset filters
              </Button>
            </Stack>

            <DataTable
              columns={accountColumns}
              rows={accounts.data?.content || []}
              loading={accounts.loading}
              error={accounts.error}
              onRetry={accounts.reload}
              page={page}
              size={size}
              totalElements={accounts.data?.totalElements || 0}
              totalPages={accounts.data?.totalPages || 1}
              onPageChange={setPage}
              emptyTitle="No accounts found"
              emptyMessage="Adjust the filters or create the first user account."
            />
          </>
        )}
      </SectionCard>

      <UserForm open={formOpen} onClose={() => setFormOpen(false)} onSaved={accounts.reload} />

      <Dialog open={Boolean(roleTarget)} onClose={() => setRoleTarget(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Change role</DialogTitle>
        <DialogContent>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            {roleTarget?.fullName} ({roleTarget?.username}) will receive exactly the selected role.
          </Typography>
          <TextField
            select
            fullWidth
            label="Role"
            value={newRole}
            onChange={(event) => setNewRole(event.target.value)}
          >
            {Object.entries(ROLE_LABELS).map(([value, label]) => (
              <MenuItem key={value} value={value}>
                {label}
              </MenuItem>
            ))}
          </TextField>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setRoleTarget(null)}>Cancel</Button>
          <Button variant="contained" disabled={busy} onClick={changeRole}>
            Save role
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={Boolean(rejecting)}
        title="Reject registration"
        message={`${rejecting?.username} will not be able to sign in. The account stays on record as rejected.`}
        confirmLabel="Reject"
        destructive
        busy={busy}
        onClose={() => setRejecting(null)}
        onConfirm={() => reject(rejecting)}
      />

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
        onConfirm={() => toggle(toggling)}
      />
    </>
  )
}
