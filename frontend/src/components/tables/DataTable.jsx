import {
  Box,
  IconButton,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TableSortLabel,
  Tooltip,
  Typography,
} from '@mui/material'
import ChevronLeftRoundedIcon from '@mui/icons-material/ChevronLeftRounded'
import ChevronRightRoundedIcon from '@mui/icons-material/ChevronRightRounded'
import EmptyState from '../common/EmptyState'
import ErrorBanner from '../common/ErrorBanner'

const SKELETON_ROWS = 6

export default function DataTable({
  columns,
  rows = [],
  loading = false,
  error,
  onRetry,
  emptyTitle = 'No records found',
  emptyMessage = 'Try adjusting the filters or add a new record.',
  emptyAction,
  onRowClick,
  page = 0,
  size = 10,
  totalElements = 0,
  totalPages = 1,
  onPageChange,
  sortBy,
  sortDir,
  onSortChange,
  maxHeight = 560,
  dense = false,
  minWidth = 760,
}) {
  const first = totalElements === 0 ? 0 : page * size + 1
  const last = Math.min((page + 1) * size, totalElements)

  const handleSort = (column) => {
    if (!onSortChange || !column.sortKey) return
    const nextDir = sortBy === column.sortKey && sortDir === 'asc' ? 'desc' : 'asc'
    onSortChange(column.sortKey, nextDir)
  }

  return (
    <Box>
      <ErrorBanner message={error} onRetry={onRetry} />
      <TableContainer sx={{ maxHeight, border: '1px solid', borderColor: 'divider', borderRadius: 2 }}>
        <Table stickyHeader size={dense ? 'small' : 'medium'} sx={{ minWidth }}>
          <TableHead>
            <TableRow>
              {columns.map((column) => (
                <TableCell
                  key={column.key}
                  align={column.align || 'left'}
                  sx={{ width: column.width, py: dense ? 1 : 1.25 }}
                >
                  {column.sortKey && onSortChange ? (
                    <TableSortLabel
                      active={sortBy === column.sortKey}
                      direction={sortBy === column.sortKey ? sortDir : 'asc'}
                      onClick={() => handleSort(column)}
                    >
                      {column.header}
                    </TableSortLabel>
                  ) : (
                    column.header
                  )}
                </TableCell>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {loading
              ? Array.from({ length: SKELETON_ROWS }).map((_, rowIndex) => (
                  <TableRow key={`skeleton-${rowIndex}`}>
                    {columns.map((column) => (
                      <TableCell key={column.key}>
                        <Skeleton variant="text" width="80%" />
                      </TableCell>
                    ))}
                  </TableRow>
                ))
              : rows.map((row, index) => (
                  <TableRow
                    key={row.id ?? row.billNumber ?? index}
                    hover={Boolean(onRowClick)}
                    onClick={onRowClick ? () => onRowClick(row) : undefined}
                    sx={{ cursor: onRowClick ? 'pointer' : 'default' }}
                  >
                    {columns.map((column) => (
                      <TableCell key={column.key} align={column.align || 'left'}>
                        {column.render ? column.render(row) : row[column.key] ?? '—'}
                      </TableCell>
                    ))}
                  </TableRow>
                ))}
            {!loading && !error && rows.length === 0 ? (
              <TableRow>
                <TableCell colSpan={columns.length} sx={{ borderBottom: 'none' }}>
                  <EmptyState
                    title={emptyTitle}
                    message={emptyMessage}
                    compact
                    actionLabel={emptyAction?.label}
                    onAction={emptyAction?.onClick}
                  />
                </TableCell>
              </TableRow>
            ) : null}
          </TableBody>
        </Table>
      </TableContainer>

      {onPageChange ? (
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          spacing={1.5}
          alignItems={{ xs: 'flex-start', sm: 'center' }}
          justifyContent="space-between"
          sx={{ mt: 1.5 }}
        >
          <Typography variant="caption">
            Showing {first}–{last} of {totalElements} record{totalElements === 1 ? '' : 's'}
          </Typography>
          <Stack direction="row" spacing={0.5} alignItems="center">
            <Tooltip title="Previous page">
              <span>
                <IconButton
                  size="small"
                  onClick={() => onPageChange(Math.max(0, page - 1))}
                  disabled={page <= 0 || loading}
                >
                  <ChevronLeftRoundedIcon fontSize="small" />
                </IconButton>
              </span>
            </Tooltip>
            <Typography variant="caption" sx={{ px: 1, fontWeight: 600 }}>
              Page {Math.min(page + 1, Math.max(totalPages, 1))} of {Math.max(totalPages, 1)}
            </Typography>
            <Tooltip title="Next page">
              <span>
                <IconButton
                  size="small"
                  onClick={() => onPageChange(page + 1)}
                  disabled={page + 1 >= totalPages || loading}
                >
                  <ChevronRightRoundedIcon fontSize="small" />
                </IconButton>
              </span>
            </Tooltip>
          </Stack>
        </Stack>
      ) : null}
    </Box>
  )
}
