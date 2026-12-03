import { useState } from 'react'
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
import HandymanRoundedIcon from '@mui/icons-material/HandymanRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import MaintenanceForm from '../../components/forms/MaintenanceForm'
import { useApi } from '../../hooks/useApi'
import { housekeepingService } from '../../services/housekeepingService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { MAINTENANCE_STATUSES, humanize } from '../../constants'
import { formatDateTime } from '../../utils/format'

function UpdateMaintenanceDialog(props) {
  if (!props.open || !props.request) return null
  return <UpdateMaintenanceDialogBody {...props} />
}

function UpdateMaintenanceDialogBody({ request, onClose, onSaved }) {
  const toast = useToast()
  const [status, setStatus] = useState('RESOLVED')
  const [notes, setNotes] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async () => {
    setBusy(true)
    try {
      await housekeepingService.updateMaintenance(request.id, { status, resolutionNotes: notes || null })
      toast.success('Maintenance request updated')
      onSaved?.()
      onClose()
    } catch (error) {
      toast.error(apiMessage(error, 'Could not update the request'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open onClose={busy ? undefined : onClose} maxWidth="xs" fullWidth>
      <DialogTitle>Room {request.roomNumber} maintenance</DialogTitle>
      <DialogContent dividers>
        <Alert severity="info" sx={{ mb: 2 }}>
          Resolving an issue queues a post-maintenance cleaning before the room is sellable.
        </Alert>
        <Stack spacing={2}>
          <TextField select label="Status" value={status} onChange={(event) => setStatus(event.target.value)} fullWidth>
            {MAINTENANCE_STATUSES.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
          </TextField>
          <TextField label="Resolution notes" value={notes} onChange={(event) => setNotes(event.target.value)} multiline minRows={2} fullWidth />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={busy}>{busy ? 'Saving…' : 'Save'}</Button>
      </DialogActions>
    </Dialog>
  )
}

export default function MaintenancePage() {
  const [status, setStatus] = useState('')
  const [reportOpen, setReportOpen] = useState(false)
  const [updating, setUpdating] = useState(null)

  const { data, loading, error, reload } = useApi(
    () => housekeepingService.maintenance({ status: status || undefined }),
    [status],
  )

  const columns = [
    {
      key: 'roomNumber',
      header: 'Room',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 700 }}>{row.roomNumber}</Typography>
          <Typography variant="caption">{formatDateTime(row.reportedAt)}</Typography>
        </Stack>
      ),
    },
    { key: 'issueDescription', header: 'Issue' },
    { key: 'priority', header: 'Priority', render: (row) => <StatusChip value={row.priority} /> },
    { key: 'status', header: 'Status', render: (row) => <StatusChip value={row.status} /> },
    { key: 'reportedBy', header: 'Reported by', render: (row) => row.reportedBy || '—' },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Button size="small" onClick={() => setUpdating(row)}>
          Update
        </Button>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Housekeeping"
        title="Maintenance"
        subtitle="Issues reported against rooms. A repaired room is cleaned before it returns to sale."
        actions={<Button variant="contained" startIcon={<HandymanRoundedIcon />} onClick={() => setReportOpen(true)}>Report issue</Button>}
      />

      <SectionCard
        title="Maintenance requests"
        subtitle={`${data?.length || 0} request(s)`}
        action={
          <TextField select size="small" label="Status" value={status} onChange={(event) => setStatus(event.target.value)} sx={{ minWidth: 170 }}>
            <MenuItem value="">All statuses</MenuItem>
            {MAINTENANCE_STATUSES.map((option) => <MenuItem key={option} value={option}>{humanize(option)}</MenuItem>)}
          </TextField>
        }
      >
        <DataTable
          columns={columns}
          rows={data || []}
          loading={loading}
          error={error}
          onRetry={reload}
          emptyTitle="No maintenance requests"
          emptyMessage="Report an issue when a room needs repair."
        />
        {!loading && (!data || data.length === 0) ? <EmptyState compact title="All rooms operational" /> : null}
      </SectionCard>

      <MaintenanceForm open={reportOpen} onClose={() => setReportOpen(false)} onSaved={reload} />
      <UpdateMaintenanceDialog open={Boolean(updating)} request={updating} onClose={() => setUpdating(null)} onSaved={reload} />
    </>
  )
}
