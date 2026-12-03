import { useState } from 'react'
import {
  Box,
  Button,
  Card,
  Divider,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import GridViewRoundedIcon from '@mui/icons-material/GridViewRounded'
import ViewListRoundedIcon from '@mui/icons-material/ViewListRounded'
import EditRoundedIcon from '@mui/icons-material/EditRounded'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import SearchField from '../../components/common/SearchField'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import FieldGrid from '../../components/common/FieldGrid'
import RoomForm from '../../components/forms/RoomForm'
import { useApi } from '../../hooks/useApi'
import { useDebounce } from '../../hooks/useDebounce'
import { useAuth } from '../../context/auth'
import { roomService } from '../../services/roomService'
import { apiMessage } from '../../services/api'
import { useToast } from '../../context/toast'
import { ROOM_STATUSES, humanize, statusColor } from '../../constants'
import { addDaysISO, formatCurrency, formatDate, todayISO } from '../../utils/format'

const STATUS_TONE = {
  AVAILABLE: '#157F5B',
  OCCUPIED: '#175CD3',
  RESERVED: '#C9A227',
  CLEANING: '#7A5AF8',
  MAINTENANCE: '#B42318',
  OUT_OF_SERVICE: '#667085',
}

export default function RoomsPage() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const canManage = hasRole('ADMIN')
  const canChangeStatus = hasRole('ADMIN', 'HOUSEKEEPING')
  const [view, setView] = useState('grid')
  const [search, setSearch] = useState('')
  const debounced = useDebounce(search)
  const [status, setStatus] = useState('')
  const [typeId, setTypeId] = useState('')
  const [floor, setFloor] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(12)
  const [sortBy] = useState('roomNumber')
  const [sortDir] = useState('asc')
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [selected, setSelected] = useState(null)
  const [availability, setAvailability] = useState(null)
  const [dates, setDates] = useState({ checkIn: todayISO(), checkOut: addDaysISO(2) })
  const [checking, setChecking] = useState(false)

  const types = useApi(() => roomService.types(), [])
  const summary = useApi(() => roomService.summary(), [])

  const { data, loading, error, reload } = useApi(
    () =>
      roomService.list({
        search: debounced || undefined,
        status: status || undefined,
        roomTypeId: typeId || undefined,
        floor: floor || undefined,
        page,
        size,
        sort: `${sortBy},${sortDir}`,
      }),
    [debounced, status, typeId, floor, page, size, sortBy, sortDir],
  )

  const refreshAll = () => {
    reload()
    summary.reload({ silent: true })
  }

  const changeStatus = async (room, nextStatus) => {
    try {
      await roomService.setStatus(room.id, nextStatus)
      toast.success(`Room ${room.roomNumber} set to ${humanize(nextStatus)}`)
      setSelected(null)
      refreshAll()
    } catch (err) {
      toast.error(apiMessage(err, 'Could not change the room status'))
    }
  }

  const checkAvailability = async () => {
    setChecking(true)
    try {
      const result = await roomService.availability({
        checkIn: dates.checkIn,
        checkOut: dates.checkOut,
        roomTypeId: typeId || undefined,
      })
      setAvailability(result)
    } catch (err) {
      toast.error(apiMessage(err, 'Could not check availability'))
      setAvailability(null)
    } finally {
      setChecking(false)
    }
  }

  const columns = [
    { key: 'roomNumber', header: 'Room', sortKey: 'roomNumber', render: (row) => <Typography sx={{ fontWeight: 700 }}>{row.roomNumber}</Typography> },
    { key: 'roomType', header: 'Type', render: (row) => row.roomType },
    { key: 'floorNumber', header: 'Floor', sortKey: 'floorNumber', align: 'center' },
    { key: 'maxCapacity', header: 'Capacity', align: 'center' },
    { key: 'tariff', header: 'Tariff', sortKey: 'tariff', align: 'right', render: (row) => formatCurrency(row.tariff) },
    { key: 'status', header: 'Status', sortKey: 'status', render: (row) => <StatusChip value={row.status} /> },
    {
      key: 'actions',
      header: '',
      align: 'right',
      render: (row) => (
        <Stack direction="row" spacing={0.5} justifyContent="flex-end">
          <Button size="small" onClick={() => setSelected(row)}>
            Details
          </Button>
          {canManage ? (
            <Button
              size="small"
              startIcon={<EditRoundedIcon fontSize="small" />}
              onClick={() => {
                setEditing(row)
                setFormOpen(true)
              }}
            >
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
        eyebrow="Rooms"
        title="Room board"
        subtitle="120 rooms across six floors. Availability is always confirmed by the server."
        actions={
          <>
            <ToggleButtonGroup
              size="small"
              exclusive
              value={view}
              onChange={(_, value) => value && setView(value)}
              sx={{ backgroundColor: '#fff' }}
            >
              <ToggleButton value="grid" aria-label="Grid view">
                <GridViewRoundedIcon fontSize="small" />
              </ToggleButton>
              <ToggleButton value="table" aria-label="Table view">
                <ViewListRoundedIcon fontSize="small" />
              </ToggleButton>
            </ToggleButtonGroup>
            {canManage ? (
              <Button
                variant="contained"
                startIcon={<AddRoundedIcon />}
                onClick={() => {
                  setEditing(null)
                  setFormOpen(true)
                }}
              >
                Add room
              </Button>
            ) : null}
          </>
        }
      />

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', xl: '1fr 340px' }, mb: 2 }}>
        <SectionCard
          title="Filters"
          subtitle={`${data?.totalElements ?? 0} room(s) match`}
          action={<SearchField value={search} onChange={(value) => { setSearch(value); setPage(0) }} placeholder="Search room number" />}
        >
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} flexWrap="wrap" useFlexGap>
            <TextField select label="Status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(0) }} sx={{ minWidth: 170 }}>
              <MenuItem value="">All statuses</MenuItem>
              {ROOM_STATUSES.map((option) => (
                <MenuItem key={option} value={option}>
                  {humanize(option)}
                </MenuItem>
              ))}
            </TextField>
            <TextField select label="Room type" value={typeId} onChange={(event) => { setTypeId(event.target.value); setPage(0) }} sx={{ minWidth: 170 }}>
              <MenuItem value="">All types</MenuItem>
              {(types.data || []).map((type) => (
                <MenuItem key={type.id} value={String(type.id)}>
                  {type.typeName}
                </MenuItem>
              ))}
            </TextField>
            <TextField select label="Floor" value={floor} onChange={(event) => { setFloor(event.target.value); setPage(0) }} sx={{ minWidth: 130 }}>
              <MenuItem value="">All floors</MenuItem>
              {[1, 2, 3, 4, 5, 6].map((number) => (
                <MenuItem key={number} value={String(number)}>
                  Floor {number}
                </MenuItem>
              ))}
            </TextField>
            <Button
              variant="text"
              onClick={() => {
                setSearch('')
                setStatus('')
                setTypeId('')
                setFloor('')
                setPage(0)
              }}
            >
              Reset filters
            </Button>
          </Stack>
          <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap sx={{ mt: 2 }}>
            {Object.entries(summary.data?.byStatus || {}).map(([key, count]) => (
              <Stack
                key={key}
                direction="row"
                spacing={1}
                alignItems="center"
                sx={{ px: 1.25, py: 0.6, borderRadius: 2, backgroundColor: statusColor(key).bg }}
              >
                <Box sx={{ width: 7, height: 7, borderRadius: '50%', backgroundColor: STATUS_TONE[key] }} />
                <Typography sx={{ fontSize: '0.75rem', fontWeight: 600, color: statusColor(key).fg }}>
                  {humanize(key)}: {count}
                </Typography>
              </Stack>
            ))}
          </Stack>
        </SectionCard>

        <SectionCard title="Check availability" subtitle="Rooms free for a date range">
          <FieldGrid columns={1}>
            <TextField label="Check-in" type="date" value={dates.checkIn} onChange={(event) => setDates((current) => ({ ...current, checkIn: event.target.value }))} slotProps={{ inputLabel: { shrink: true } }} />
            <TextField label="Check-out" type="date" value={dates.checkOut} onChange={(event) => setDates((current) => ({ ...current, checkOut: event.target.value }))} slotProps={{ inputLabel: { shrink: true } }} />
            <Button variant="outlined" onClick={checkAvailability} disabled={checking}>
              {checking ? 'Checking…' : 'Search availability'}
            </Button>
          </FieldGrid>
          {availability ? (
            <Box sx={{ mt: 2 }}>
              <Typography variant="h3">{availability.totalAvailable} rooms free</Typography>
              <Typography variant="caption">
                {formatDate(availability.checkIn)} → {formatDate(availability.checkOut)}
              </Typography>
              <Stack spacing={0.75} sx={{ mt: 1.5, maxHeight: 180, overflowY: 'auto' }}>
                {availability.rooms.slice(0, 20).map((room) => (
                  <Stack key={room.id} direction="row" justifyContent="space-between">
                    <Typography variant="body2">Room {room.roomNumber}</Typography>
                    <Typography variant="caption">{room.roomType}</Typography>
                  </Stack>
                ))}
                {availability.rooms.length > 20 ? (
                  <Typography variant="caption">+{availability.rooms.length - 20} more</Typography>
                ) : null}
              </Stack>
            </Box>
          ) : null}
        </SectionCard>
      </Box>

      <SectionCard title={view === 'grid' ? 'Room grid' : 'Room list'} subtitle="Updated from live room status">
        {view === 'grid' ? (
          loading ? (
            <Box sx={{ display: 'grid', gap: 1.5, gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(3, 1fr)', lg: 'repeat(4, 1fr)', xl: 'repeat(6, 1fr)' } }}>
              {Array.from({ length: 12 }).map((_, index) => (
                <Box key={index} sx={{ height: 108, borderRadius: 2, backgroundColor: '#F2F4F7' }} />
              ))}
            </Box>
          ) : (data?.content || []).length ? (
            <Box sx={{ display: 'grid', gap: 1.5, gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(3, 1fr)', lg: 'repeat(4, 1fr)', xl: 'repeat(6, 1fr)' } }}>
              {data.content.map((room) => {
                const tone = statusColor(room.status)
                return (
                  <Card
                    key={room.id}
                    onClick={() => setSelected(room)}
                    sx={{
                      p: 1.75,
                      cursor: 'pointer',
                      borderLeft: `4px solid ${STATUS_TONE[room.status]}`,
                      transition: 'transform 120ms ease, box-shadow 120ms ease',
                      '&:hover': { transform: 'translateY(-2px)', boxShadow: '0 8px 20px rgba(16,24,40,0.10)' },
                    }}
                  >
                    <Stack direction="row" justifyContent="space-between" alignItems="flex-start">
                      <Typography sx={{ fontWeight: 800, fontSize: '1.05rem' }}>{room.roomNumber}</Typography>
                      <Box sx={{ width: 8, height: 8, borderRadius: '50%', backgroundColor: STATUS_TONE[room.status], mt: 0.75 }} />
                    </Stack>
                    <Typography variant="caption" sx={{ display: 'block', mt: 0.25 }}>
                      {room.roomType} · Floor {room.floorNumber}
                    </Typography>
                    <Box sx={{ px: 0.75, py: 0.2, mt: 1, borderRadius: 1, backgroundColor: tone.bg, width: 'fit-content' }}>
                      <Typography sx={{ fontSize: '0.68rem', fontWeight: 700, color: tone.fg }}>{humanize(room.status)}</Typography>
                    </Box>
                  </Card>
                )
              })}
            </Box>
          ) : (
            <EmptyState title="No rooms match the filters" message="Reset the filters to see the full board." />
          )
        ) : (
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
            emptyTitle="No rooms found"
          />
        )}

        {view === 'grid' ? (
          <Stack direction="row" justifyContent="flex-end" spacing={1} sx={{ mt: 2 }}>
            <Button disabled={page === 0} onClick={() => setPage((current) => Math.max(0, current - 1))}>
              Previous
            </Button>
            <Typography variant="caption" sx={{ alignSelf: 'center' }}>
              Page {page + 1} of {Math.max(data?.totalPages || 1, 1)}
            </Typography>
            <Button disabled={page + 1 >= (data?.totalPages || 1)} onClick={() => setPage((current) => current + 1)}>
              Next
            </Button>
          </Stack>
        ) : null}
      </SectionCard>

      <RoomForm
        open={formOpen}
        room={editing}
        onClose={() => {
          setFormOpen(false)
          setEditing(null)
        }}
        onSaved={refreshAll}
      />

      <Dialog open={Boolean(selected)} onClose={() => setSelected(null)} maxWidth="xs" fullWidth>
        <DialogTitle sx={{ fontWeight: 700 }}>Room {selected?.roomNumber}</DialogTitle>
        <DialogContent dividers>
          {selected ? (
            <>
              <Stack spacing={1}>
                <Stack direction="row" justifyContent="space-between">
                  <Typography variant="body2" color="text.secondary">Room type</Typography>
                  <Typography variant="body2" fontWeight={600}>{selected.roomType}</Typography>
                </Stack>
                <Stack direction="row" justifyContent="space-between">
                  <Typography variant="body2" color="text.secondary">Floor</Typography>
                  <Typography variant="body2" fontWeight={600}>{selected.floorNumber}</Typography>
                </Stack>
                <Stack direction="row" justifyContent="space-between">
                  <Typography variant="body2" color="text.secondary">Capacity</Typography>
                  <Typography variant="body2" fontWeight={600}>{selected.maxCapacity} guests</Typography>
                </Stack>
                <Stack direction="row" justifyContent="space-between">
                  <Typography variant="body2" color="text.secondary">Tariff</Typography>
                  <Typography variant="body2" fontWeight={600}>{formatCurrency(selected.tariff)}</Typography>
                </Stack>
                <Stack direction="row" justifyContent="space-between" alignItems="center">
                  <Typography variant="body2" color="text.secondary">Status</Typography>
                  <StatusChip value={selected.status} />
                </Stack>
              </Stack>
              <Divider sx={{ my: 2 }} />
              {canChangeStatus ? (
                <TextField
                  select
                  fullWidth
                  label="Change status"
                  value=""
                  onChange={(event) => changeStatus(selected, event.target.value)}
                  helperText="A room cannot become available while cleaning tasks are open."
                >
                  {ROOM_STATUSES.filter((option) => option !== 'OCCUPIED').map((option) => (
                    <MenuItem key={option} value={option}>
                      {humanize(option)}
                    </MenuItem>
                  ))}
                </TextField>
              ) : (
                <Typography variant="caption">Your role can view room status but not change it.</Typography>
              )}
            </>
          ) : null}
        </DialogContent>
        <DialogActions>
          {canManage && selected ? (
            <Button
              onClick={() => {
                setEditing(selected)
                setSelected(null)
                setFormOpen(true)
              }}
            >
              Edit room
            </Button>
          ) : null}
          <Button variant="contained" onClick={() => setSelected(null)}>
            Close
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}
