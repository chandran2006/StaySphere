import { useState } from 'react'
import { Box, MenuItem, Stack, TextField, Typography } from '@mui/material'
import PageHeader from '../../components/common/PageHeader'
import SectionCard from '../../components/common/SectionCard'
import DataTable from '../../components/tables/DataTable'
import { useApi } from '../../hooks/useApi'
import { inventoryService } from '../../services/inventoryService'
import { formatCurrency, formatDateTime } from '../../utils/format'
import { humanize } from '../../constants'

const TXN_COLOR = {
  STOCK_IN: { bg: '#ECFDF3', fg: '#067647', border: '#ABEFC6' },
  PO_RECEIPT: { bg: '#EFF8FF', fg: '#175CD3', border: '#B2DDFF' },
  STOCK_OUT: { bg: '#FFFAEB', fg: '#B54708', border: '#FEDF89' },
  ISSUE_TO_ROOM: { bg: '#F4F3FF', fg: '#5925DC', border: '#D9D6FE' },
  ADJUSTMENT: { bg: '#F2F4F7', fg: '#475467', border: '#E4E7EC' },
}

export default function StockTransactionsPage() {
  const [amenityId, setAmenityId] = useState('')
  const [page, setPage] = useState(0)
  const [size] = useState(15)

  const amenities = useApi(() => inventoryService.amenities({ size: 200, sort: 'amenityName,asc' }), [])
  const { data, loading, error, reload } = useApi(
    () => inventoryService.transactions({ amenityId: amenityId || undefined, page, size, sort: 'createdAt,desc' }),
    [amenityId, page, size],
  )

  const columns = [
    { key: 'createdAt', header: 'When', render: (row) => formatDateTime(row.createdAt) },
    {
      key: 'amenityName',
      header: 'Amenity',
      render: (row) => (
        <Stack>
          <Typography sx={{ fontWeight: 600 }}>{row.amenityName}</Typography>
          <Typography variant="caption">{humanize(row.txnType)}</Typography>
        </Stack>
      ),
    },
    {
      key: 'txnType',
      header: 'Movement',
      render: (row) => {
        const tone = TXN_COLOR[row.txnType] || TXN_COLOR.ADJUSTMENT
        return (
          <Box sx={{ display: 'inline-block', px: 1, py: 0.25, borderRadius: 1, border: `1px solid ${tone.border}`, backgroundColor: tone.bg }}>
            <Typography sx={{ fontSize: '0.7rem', fontWeight: 700, color: tone.fg }}>{humanize(row.txnType)}</Typography>
          </Box>
        )
      },
    },
    { key: 'quantity', header: 'Quantity', align: 'right' },
    { key: 'balanceAfter', header: 'Balance', align: 'right' },
    { key: 'unitCost', header: 'Unit cost', align: 'right', render: (row) => formatCurrency(row.unitCost) },
    { key: 'reference', header: 'Reference', render: (row) => (row.referenceType ? `${humanize(row.referenceType)} #${row.referenceId ?? '—'}` : '—') },
    { key: 'createdBy', header: 'Recorded by', render: (row) => row.createdBy || '—' },
  ]

  return (
    <>
      <PageHeader
        eyebrow="Procurement"
        title="Stock ledger"
        subtitle="Immutable history of every stock movement, including purchase order receipts."
      />

      <SectionCard
        title="Inventory transactions"
        subtitle={`${data?.totalElements ?? 0} movement(s)`}
        action={
          <TextField select size="small" label="Amenity" value={amenityId} onChange={(event) => { setAmenityId(event.target.value); setPage(0) }} sx={{ minWidth: 220 }}>
            <MenuItem value="">All amenities</MenuItem>
            {(amenities.data?.content || []).map((amenity) => (
              <MenuItem key={amenity.id} value={amenity.id}>{amenity.amenityName}</MenuItem>
            ))}
          </TextField>
        }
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
          emptyTitle="No stock movements"
          emptyMessage="Stock-in, stock-out and purchase receipts appear here."
        />
      </SectionCard>
    </>
  )
}
