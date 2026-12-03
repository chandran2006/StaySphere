import { useState } from 'react'
import {
  Button,
  Checkbox,
  FormControlLabel,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import PlayArrowRoundedIcon from '@mui/icons-material/PlayArrowRounded'
import CheckRoundedIcon from '@mui/icons-material/CheckRounded'
import EditRoundedIcon from '@mui/icons-material/EditRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import TaskForm from '../../components/forms/TaskForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { housekeepingService } from '../../services/housekeepingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { PRIORITIES, TASK_STATUSES, humanize } from '../../constants'
import { formatDate, formatDateTime } from '../../utils/format'

export default function TasksPage() {
  const toast = useToast()
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [status, setStatus] = useState('')
  const [priority, setPriority] = useState('')
  const [mineOnly, setMineOnly] = useState(false)
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const [sortBy, setSortBy] = useState('createdAt')
  const [sortDir, setSortDir] = useState('desc')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const { data, loading, error, reload } = useApi(
    () =>
      housekeepingService.tasks({
        status: status || undefined,
        priority: priority || undefined,
        mineOnly: mineOnly || undefined,
        page,
        size,
        sort: `${sortBy},${sortDir}`,
      }),
    [status, priority, mineOnly, page, size, sortBy, sortDir],
  )

  const filtered = (data?.content || []).filter((task) =>
    debounced ? `${task.roomNumber} ${task.taskDescription} ${task.staffName || ''}`.toLowerCase().includes(debounced.toLowerCase()) : true,
  )

  const act = async (task, action) => {
    setBusyId(task.id)
    try {
      if (action === 'start') {
        await housekeepingService.startTask(task.id)
        toast.success(`Started room ${task.roomNumber}`)
      } else {
        await housekeepingService.completeTask(task.id)
        toast.success(`Room ${task.roomNumber} marked clean`)
      }
      reload()
    } catch (err) {
      toast.error(apiMessage(err))
    } finally {
      setBusyId(null)
    }
  }

  const columns = [
    {
      key: 'room',
      header: 'Room',
      sortKey: 'room',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 700 }}>{row.roomNumber}</Typography>
          <Typography variant="caption">{row.roomType}</Typography>
        </Stack>
      ),
    },
    {
      key: 'taskDescription',
      header: 'Task',
      render: (row) => (
        <Stack>
          <Typography variant="body2">{row.taskDescription}</Typography>
          <Typography variant="caption">{row.staffName || 'Unassigned'} · due {row.dueDate ? formatDate(row.dueDate) : '—'}</Typography>
        </Stack>
      ),
    },
    { key: 'priority', header: 'Priority', sortKey: 'priority', render: (row) => <StatusChip value={row.priority} /> },
    { key: 'status', header: 'Status', sortKey: 'status', render: (row) => <StatusChip value={row.status} /> },
    { key: 'assignedDate', header: 'Assigned', sortKey: 'assignedDate', render: (row) => formatDate(row.assignedDate) },
    { key: 'completionDate', header: 'Completed', render: (row) => (row.completionDate ? formatDateTime(row.completionDate) : '—') },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          {row.status === 'PENDING' || row.status === 'ASSIGNED' ? (
            <Button size="small" startIcon={<PlayArrowRoundedIcon fontSize="small" />} disabled={busyId === row.id} onClick={() => act(row, 'start')}>
              Start
            </Button>
          ) : null}
          {row.status === 'IN_PROGRESS' ? (
            <Button size="small" variant="contained" startIcon={<CheckRoundedIcon fontSize="small" />} disabled={busyId === row.id} onClick={() => act(row, 'complete')}>
              Complete
            </Button>
          ) : null}
          {row.status !== 'COMPLETED' && row.status !== 'CANCELLED' ? (
            <Button size="small" startIcon={<EditRoundedIcon fontSize="small" />} onClick={() => { setEditing(row); setFormOpen(true) }}>
              Edit
            </Button>
          ) : null}
        </Stack>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Housekeeping"
        title="Cleaning tasks"
        subtitle="Track cleaning from assignment to completion. Rooms return to sale only after completion."
        actions={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => { setEditing(null); setFormOpen(true) }}>New task</Button>}
      />

      <SectionCard
        title="Task board"
        subtitle={`${data?.totalElements ?? 0} task(s)`}
        action={<SearchField value={search} onChange={setSearch} placeholder="Search room or task" />}
      >
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} flexWrap="wrap" useFlexGap sx={{ mb: 2 }} alignItems={{ md: 'center' }}>
          <TextField select size="small" label="Status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0) }} sx={{ minWidth: 160 }}>
            <MenuItem value="">All statuses</MenuItem>
            {TASK_STATUSES.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
          </TextField>
          <TextField select size="small" label="Priority" value={priority} onChange={(event) => { setPriority(event.target.value); setPage(0) }} sx={{ minWidth: 150 }}>
            <MenuItem value="">All priorities</MenuItem>
            {PRIORITIES.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
          </TextField>
          <FormControlLabel
            control={<Checkbox checked={mineOnly} onChange={(event) => { setMineOnly(event.target.checked); setPage(0) }} />}
            label={<Typography variant="body2">Only my tasks</Typography>}
          />
          <Button variant="text" onClick={() => { setStatus(''); setPriority(''); setMineOnly(false); setPage(0) }}>Reset filters</Button>
        </Stack>

        <DataTable
          columns={columns}
          rows={filtered}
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
          emptyTitle="No tasks found"
          emptyMessage="Create a cleaning task or wait for a check-out to generate one."
        />
      </SectionCard>

      <TaskForm
        open={formOpen}
        task={editing}
        onClose={() => { setFormOpen(false); setEditing(null) }}
        onSaved={reload}
      />
    </>
  )
}
