import { useState } from 'react'
import { Button, MenuItem, Stack, TextField, Typography } from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import EditRoundedIcon from '@mui/icons-material/EditRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import StaffForm from '../../components/forms/StaffForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { staffService } from '../../services/staffService'
import { formatDate } from '../../utils/format'

const DEPARTMENTS = ['Front Office', 'Housekeeping', 'Maintenance', 'Purchase', 'Food & Beverage']

export default function StaffPage() {
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [department, setDepartment] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('staffCode')
  const [sortDir, setSortDir] = useState('asc')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)

  const { data, loading, error, reload } = useApi(
    () => staffService.list({ search: debounced || undefined, department: department || undefined, page, size, sort: `${sortBy},${sortDir}` }),
    [debounced, department, page, size, sortBy, sortDir],
  )

  const columns = [
    {
      key: 'staffCode',
      header: 'Staff',
      sortKey: 'staffCode',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.firstName} {row.lastName}</Typography>
          <Typography variant="caption">{row.staffCode} · {row.designation}</Typography>
        </Stack>
      ),
    },
    { key: 'department', header: 'Department', sortKey: 'department' },
    { key: 'shift', header: 'Shift', render: (row) => row.shift || '—' },
    { key: 'phone', header: 'Phone', render: (row) => <Stack><Typography variant="body2">{row.phone}</Typography><Typography variant="caption">{row.email || '—'}</Typography></Stack> },
    { key: 'joinedOn', header: 'Joined', sortKey: 'joinedOn', render: (row) => formatDate(row.joinedOn) },
    { key: 'active', header: 'Status', render: (row) => <StatusChip value={row.active ? 'ACTIVE' : 'INACTIVE'} /> },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Button size="small" startIcon={<EditRoundedIcon fontSize="small" />} onClick={() => { setEditing(row); setFormOpen(true) }}>
          Edit
        </Button>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Administration"
        title="Staff"
        subtitle="Housekeeping and front-office employees available for task assignment."
        actions={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => { setEditing(null); setFormOpen(true) }}>Add staff</Button>}
      />

      <SectionCard
        title="Employee directory"
        subtitle={`${data?.totalElements ?? 0} employee(s)`}
        action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search name, code or designation" />}
      >
        <Stack direction="row" spacing={1.5} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
          <TextField select size="small" label="Department" value={department} onChange={(event) => { setDepartment(event.target.value); setPage(0) }} sx={{ minWidth: 200 }}>
            <MenuItem value="">All departments</MenuItem>
            {DEPARTMENTS.map((option) => <MenuItem key={option} value={option}>{option}</MenuItem>)}
          </TextField>
          <Button variant="text" onClick={() => { setDepartment(''); setSearch(''); setPage(0) }}>Reset filters</Button>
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
          emptyTitle="No staff records"
          emptyMessage="Add housekeeping and front-office employees."
        />
      </SectionCard>

      <StaffForm open={formOpen} member={editing} onClose={() => { setFormOpen(false); setEditing(null) }} onSaved={reload} />
    </>
  )
}
