import { useState } from 'react'
import { MenuItem, Stack, TextField, Typography } from '@mui/material'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { auditService } from '../../services/reportService'
import { formatDateTime } from '../../utils/format'
import { humanize } from '../../constants'

const ACTIONS = [
  'LOGIN',
  'LOGOUT',
  'LOGIN_FAILED',
  'REGISTER',
  'CREATE',
  'UPDATE',
  'DELETE',
  'CANCEL',
  'CHECK_IN',
  'CHECK_OUT',
  'PAYMENT',
  'APPROVE',
  'RECEIVE',
  'PASSWORD_CHANGE',
  'STATUS_CHANGE',
]

export default function AuditLogsPage() {
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [action, setAction] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(15)

  const { data, loading, error, reload } = useApi(
    () =>
      auditService.list({
        search: debounced || undefined,
        action: action || undefined,
        from: from || undefined,
        to: to || undefined,
        page,
        size,
        sort: 'createdAt,desc',
      }),
    [debounced, action, from, to, page, size],
  )

  const columns = [
    { key: 'createdAt', header: 'When', render: (row) => formatDateTime(row.createdAt) },
    {
      key: 'username',
      header: 'User',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600, fontSize: '0.84rem' }}>{row.username || 'system'}</Typography>
          <Typography variant="caption">{row.ipAddress || '—'}</Typography>
        </Stack>
      ),
    },
    {
      key: 'action',
      header: 'Action',
      render: (row) => (
        <Typography sx={{ fontSize: '0.72rem', fontWeight: 700, letterSpacing: '0.04em', color: 'primary.main' }}>
          {humanize(row.action)}
        </Typography>
      ),
    },
    {
      key: 'entityType',
      header: 'Entity',
      render: (row) => (
        <Typography variant="body2">
          {row.entityType || '—'}
          {row.entityId ? ` #${row.entityId}` : ''}
        </Typography>
      ),
    },
    {
      key: 'details',
      header: 'Details',
      render: (row) => (
        <Typography variant="caption" sx={{ display: 'block', maxWidth: 420, whiteSpace: 'normal' }}>
          {row.details || '—'}
        </Typography>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Administration"
        title="Audit logs"
        subtitle="Append-only trail of authentication, booking, billing, inventory and approval activity."
      />

      <SectionCard
        title="Activity trail"
        subtitle={`${data?.totalElements ?? 0} event(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search user, action or detail" />}
      >
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} flexWrap="wrap" useFlexGap sx={{ mb: 2 }}>
          <TextField select size="small" label="Action" value={action} onChange={(event) => { setAction(event.target.value); setPage(0) }} sx={{ minWidth: 190 }}>
            <MenuItem value="">All actions</MenuItem>
            {ACTIONS.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
          </TextField>
          <TextField size="small" label="From" type="date" value={from} onChange={(event) => { setFrom(event.target.value); setPage(0) }} slotProps={{ inputLabel: { shrink: true } }} sx={{ minWidth: 160 }} />
          <TextField size="small" label="To" type="date" value={to} onChange={(event) => { setTo(event.target.value); setPage(0) }} slotProps={{ inputLabel: { shrink: true } }} sx={{ minWidth: 160 }} />
          <TextField
            size="small"
            label="Clear"
            value=""
            onClick={() => { setAction(''); setFrom(''); setTo(''); setSearch(''); setPage(0) }}
            sx={{ width: 100, cursor: 'pointer', '& input': { cursor: 'pointer' } }}
            slotProps={{ input: { readOnly: true }, inputLabel: { shrink: true } }}
          />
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
          emptyTitle="No audit events"
          emptyMessage="Activity is recorded automatically as users work in the system."
          minWidth={880}
        />
      </SectionCard>
    </>
  )
}
