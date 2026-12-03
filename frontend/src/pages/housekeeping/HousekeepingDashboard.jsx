import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Box,
  Button,
  Divider,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import CleaningServicesRoundedIcon from '@mui/icons-material/CleaningServicesRounded'
import AssignmentTurnedInRoundedIcon from '@mui/icons-material/AssignmentTurnedInRounded'
import AutorenewRoundedIcon from '@mui/icons-material/AutorenewRounded'
import HandymanRoundedIcon from '@mui/icons-material/HandymanRounded'
import BedRoundedIcon from '@mui/icons-material/BedRounded'
import PlayArrowRoundedIcon from '@mui/icons-material/PlayArrowRounded'
import CheckRoundedIcon from '@mui/icons-material/CheckRounded'
import PageHeader from '../../components/common/PageHeader'
import StatCard from '../../components/common/StatCard'
import StatGrid from '../../components/common/StatGrid'
import SectionCard from '../../components/common/SectionCard'
import ErrorBanner from '../../components/common/ErrorBanner'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import MaintenanceForm from '../../components/forms/MaintenanceForm'
import { useApi } from '../../hooks/useApi'
import { housekeepingService } from '../../services/housekeepingService'
import { dashboardService } from '../../services/dashboardService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { formatDateTime, formatNumber } from '../../utils/format'
import { humanize } from '../../constants'

export default function HousekeepingDashboard() {
  const navigate = useNavigate()
  const toast = useToast()
  const { data, loading, error, reload } = useApi(() => dashboardService.housekeeping(), [])
  const [maintenanceOpen, setMaintenanceOpen] = useState(false)
  const [busyId, setBusyId] = useState(null)

  const act = async (task, action) => {
    setBusyId(task.id)
    try {
      if (action === 'start') {
        await housekeepingService.startTask(task.id)
        toast.success(`Started cleaning room ${task.roomNumber}`)
      } else {
        await housekeepingService.completeTask(task.id)
        toast.success(`Room ${task.roomNumber} marked clean`)
      }
      reload({ silent: true })
    } catch (err) {
      toast.error(apiMessage(err))
    } finally {
      setBusyId(null)
    }
  }

  if (error) return <ErrorBanner message={error} onRetry={reload} />

  if (loading && !data) {
    return (
      <>
        <PageHeader eyebrow="Housekeeping" title="Cleaning board" subtitle="Loading tasks…" />
        <StatGrid>
          {Array.from({ length: 6 }).map((_, index) => (
            <Skeleton key={index} variant="rounded" height={110} />
          ))}
        </StatGrid>
        <Skeleton variant="rounded" height={340} />
      </>
    )
  }

  if (!data) return null

  return (
    <>
      <PageHeader
        eyebrow="Housekeeping"
        title="Cleaning board"
        subtitle="Complete cleaning tasks to return rooms to sale; report maintenance issues as they appear."
        actions={
          <>
            <Button variant="outlined" onClick={() => navigate('/housekeeping/tasks')}>
              All tasks
            </Button>
            <Button variant="contained" startIcon={<HandymanRoundedIcon />} onClick={() => setMaintenanceOpen(true)}>
              Report issue
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCard icon={<CleaningServicesRoundedIcon />} label="Total assigned" value={formatNumber(data.totalTasks)} hint="All cleaning tasks" />
        <StatCard icon={<CleaningServicesRoundedIcon />} label="Pending" value={formatNumber(data.pendingTasks)} hint="Waiting to be picked up" tone="gold" />
        <StatCard icon={<AutorenewRoundedIcon />} label="In progress" value={formatNumber(data.inProgressTasks)} hint="Being cleaned now" tone="blue" />
        <StatCard icon={<AssignmentTurnedInRoundedIcon />} label="Completed" value={formatNumber(data.completedTasks)} hint="Cleaned and verified" tone="green" />
        <StatCard icon={<BedRoundedIcon />} label="Awaiting cleaning" value={formatNumber(data.roomsAwaitingCleaning)} hint="Rooms not sellable yet" tone="grey" />
        <StatCard icon={<HandymanRoundedIcon />} label="Maintenance open" value={formatNumber(data.openMaintenanceRequests)} hint="Reported issues" tone="red" />
      </StatGrid>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', xl: '1.5fr 1fr' } }}>
        <SectionCard
          title="My tasks"
          subtitle="Assignments for your shift plus unassigned work"
          action={<Button size="small" onClick={() => navigate('/housekeeping/tasks')}>Open board</Button>}
        >
          {data.tasks.length ? (
            <Stack divider={<Divider flexItem />}>
              {data.tasks.map((task) => (
                <Stack
                  key={task.id}
                  direction={{ xs: 'column', sm: 'row' }}
                  spacing={1.5}
                  justifyContent="space-between"
                  alignItems={{ xs: 'flex-start', sm: 'center' }}
                  sx={{ py: 1.4 }}
                >
                  <Box>
                    <Stack direction="row" spacing={1} alignItems="center">
                      <Typography sx={{ fontWeight: 700 }}>Room {task.roomNumber}</Typography>
                      <StatusChip value={task.status} />
                      <StatusChip value={task.priority} />
                    </Stack>
                    <Typography variant="body2" color="text.secondary" sx={{ mt: 0.35 }}>
                      {task.taskDescription}
                    </Typography>
                    <Typography variant="caption">
                      {task.staffName ? `Assigned to ${task.staffName}` : 'Unassigned'} · Due {task.dueDate || 'today'}
                    </Typography>
                  </Box>
                  <Stack direction="row" spacing={1}>
                    {task.status === 'ASSIGNED' || task.status === 'PENDING' ? (
                      <Button
                        size="small"
                        variant="outlined"
                        startIcon={<PlayArrowRoundedIcon />}
                        disabled={busyId === task.id}
                        onClick={() => act(task, 'start')}
                      >
                        Start
                      </Button>
                    ) : null}
                    {task.status === 'IN_PROGRESS' ? (
                      <Button
                        size="small"
                        variant="contained"
                        startIcon={<CheckRoundedIcon />}
                        disabled={busyId === task.id}
                        onClick={() => act(task, 'complete')}
                      >
                        Mark clean
                      </Button>
                    ) : null}
                  </Stack>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState title="No tasks assigned" message="New tasks appear here as guests check out." />
          )}
        </SectionCard>

        <Stack spacing={2}>
          <SectionCard title="Maintenance requests" subtitle="Blocked rooms need a technician" dense>
            {data.maintenanceRequests.length ? (
              <Stack divider={<Divider flexItem />}>
                {data.maintenanceRequests.map((request) => (
                  <Box key={request.id} sx={{ py: 1.1 }}>
                    <Stack direction="row" justifyContent="space-between" alignItems="center">
                      <Typography sx={{ fontWeight: 700, fontSize: '0.84rem' }}>Room {request.roomNumber}</Typography>
                      <StatusChip value={request.status} />
                    </Stack>
                    <Typography variant="body2" sx={{ mt: 0.35 }}>
                      {request.issueDescription}
                    </Typography>
                    <Typography variant="caption">
                      {humanize(request.priority)} · {formatDateTime(request.reportedAt)}
                    </Typography>
                  </Box>
                ))}
              </Stack>
            ) : (
              <EmptyState compact title="No open maintenance issues" />
            )}
            <Button size="small" sx={{ mt: 1 }} onClick={() => navigate('/housekeeping/maintenance')}>
              Manage maintenance
            </Button>
          </SectionCard>

          <SectionCard title="Room status" subtitle="Live readiness across the property" dense>
            <Stack spacing={1.1}>
              {Object.entries(data.roomSummary?.byStatus || {}).map(([status, count]) => (
                <Stack key={status} direction="row" justifyContent="space-between">
                  <Typography variant="body2">{humanize(status)}</Typography>
                  <Typography sx={{ fontWeight: 700, fontSize: '0.84rem' }}>{count}</Typography>
                </Stack>
              ))}
            </Stack>
            <Button size="small" sx={{ mt: 1.5 }} onClick={() => navigate('/housekeeping/rooms')}>
              Room board
            </Button>
          </SectionCard>
        </Stack>
      </Box>

      <MaintenanceForm open={maintenanceOpen} onClose={() => setMaintenanceOpen(false)} onSaved={reload} />
    </>
  )
}
