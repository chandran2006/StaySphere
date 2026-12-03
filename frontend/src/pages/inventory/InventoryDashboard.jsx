import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Box,
  Button,
  Divider,
  Skeleton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import Inventory2RoundedIcon from '@mui/icons-material/Inventory2Rounded'
import PaymentsRoundedIcon from '@mui/icons-material/PaymentsRounded'
import WarningAmberRoundedIcon from '@mui/icons-material/WarningAmberRounded'
import RemoveShoppingCartRoundedIcon from '@mui/icons-material/RemoveShoppingCartRounded'
import ShoppingCartRoundedIcon from '@mui/icons-material/ShoppingCartRounded'
import TaskAltRoundedIcon from '@mui/icons-material/TaskAltRounded'
import AddRoundedIcon from '@mui/icons-material/AddRounded'
import StorefrontRoundedIcon from '@mui/icons-material/StorefrontRounded'
import PageHeader from '../../components/common/PageHeader'
import StatCard from '../../components/common/StatCard'
import StatGrid from '../../components/common/StatGrid'
import SectionCard from '../../components/common/SectionCard'
import ErrorBanner from '../../components/common/ErrorBanner'
import StatusChip from '../../components/common/StatusChip'
import EmptyState from '../../components/common/EmptyState'
import AmenityForm from '../../components/forms/AmenityForm'
import { useApi } from '../../hooks/useApi'
import { dashboardService } from '../../services/dashboardService'
import { formatCurrency, formatDateTime, formatNumber } from '../../utils/format'
import { humanize } from '../../constants'

export default function InventoryDashboard() {
  const navigate = useNavigate()
  const { data, loading, error, reload } = useApi(() => dashboardService.purchase(), [])
  const [amenityOpen, setAmenityOpen] = useState(false)

  if (error) return <ErrorBanner message={error} onRetry={reload} />

  if (loading && !data) {
    return (
      <>
        <PageHeader eyebrow="Purchase" title="Inventory overview" subtitle="Loading stock and orders…" />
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
        eyebrow="Purchase & inventory"
        title="Inventory overview"
        subtitle="Amenity stock, reorder alerts and purchase orders for the property."
        actions={
          <>
            <Button variant="outlined" startIcon={<StorefrontRoundedIcon />} onClick={() => navigate('/purchase/vendors')}>
              Vendors
            </Button>
            <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setAmenityOpen(true)}>
              Add amenity
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCard icon={<Inventory2RoundedIcon />} label="Amenities tracked" value={formatNumber(data.totalAmenities)} hint="Active stock items" />
        <StatCard icon={<PaymentsRoundedIcon />} label="Stock value" value={formatCurrency(data.totalStockValue)} hint="Quantity × unit cost" tone="green" />
        <StatCard icon={<WarningAmberRoundedIcon />} label="Low stock" value={formatNumber(data.lowStockItems)} hint="At or below reorder level" tone="gold" />
        <StatCard icon={<RemoveShoppingCartRoundedIcon />} label="Out of stock" value={formatNumber(data.outOfStockItems)} hint="Needs immediate order" tone="red" />
        <StatCard icon={<ShoppingCartRoundedIcon />} label="Pending orders" value={formatNumber(data.pendingPurchaseOrders)} hint="Approval, approved or ordered" tone="blue" />
        <StatCard icon={<TaskAltRoundedIcon />} label="Received orders" value={formatNumber(data.receivedOrders)} hint="Fully delivered" tone="green" />
      </StatGrid>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', xl: '1.4fr 1fr' }, mb: 2 }}>
        <SectionCard
          title="Reorder alerts"
          subtitle="Items at or below their reorder level"
          action={<Button size="small" onClick={() => navigate('/purchase/amenities')}>Manage stock</Button>}
        >
          {data.lowStockAlerts.length ? (
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Amenity</TableCell>
                  <TableCell align="right">In stock</TableCell>
                  <TableCell align="right">Reorder at</TableCell>
                  <TableCell align="right">Unit cost</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {data.lowStockAlerts.map((item) => (
                  <TableRow key={item.id} hover>
                    <TableCell>
                      <Typography sx={{ fontWeight: 600, fontSize: '0.82rem' }}>{item.amenityName}</Typography>
                      <Typography variant="caption">{item.unit}</Typography>
                    </TableCell>
                    <TableCell align="right">
                      <Stack direction="row" spacing={1} justifyContent="flex-end" alignItems="center">
                        <Typography variant="body2">{item.stockQuantity}</Typography>
                        <StatusChip value={item.outOfStock ? 'URGENT' : 'HIGH'} label={item.outOfStock ? 'Out' : 'Low'} />
                      </Stack>
                    </TableCell>
                    <TableCell align="right">{item.reorderLevel}</TableCell>
                    <TableCell align="right">{formatCurrency(item.unitCost)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <EmptyState compact title="Everything is stocked" message="No amenity is below its reorder level." />
          )}
        </SectionCard>

        <SectionCard
          title="Purchase orders in flight"
          subtitle="Pending approval, approved or ordered"
          action={<Button size="small" onClick={() => navigate('/purchase/purchase-orders')}>Open</Button>}
        >
          {data.pendingOrders.length ? (
            <Stack divider={<Divider flexItem />}>
              {data.pendingOrders.map((order) => (
                <Stack key={order.id} direction="row" justifyContent="space-between" alignItems="center" sx={{ py: 1.15 }}>
                  <Box>
                    <Typography sx={{ fontWeight: 700, fontSize: '0.82rem' }}>{order.poNumber}</Typography>
                    <Typography variant="caption">{order.vendorName}</Typography>
                  </Box>
                  <Stack alignItems="flex-end">
                    <StatusChip value={order.status} />
                    <Typography variant="caption">{formatCurrency(order.totalAmount)}</Typography>
                  </Stack>
                </Stack>
              ))}
            </Stack>
          ) : (
            <EmptyState compact title="No open purchase orders" />
          )}
        </SectionCard>
      </Box>

      <SectionCard title="Recent stock movements" subtitle="Every stock change is recorded in the ledger">
        {data.recentTransactions.length ? (
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Amenity</TableCell>
                <TableCell>Movement</TableCell>
                <TableCell align="right">Quantity</TableCell>
                <TableCell align="right">Balance</TableCell>
                <TableCell>Recorded</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {data.recentTransactions.map((txn) => (
                <TableRow key={txn.id} hover>
                  <TableCell>{txn.amenityName}</TableCell>
                  <TableCell>
                    <StatusChip value={txn.txnType === 'STOCK_OUT' ? 'PARTIALLY_PAID' : 'RECEIVED'} label={humanize(txn.txnType)} />
                  </TableCell>
                  <TableCell align="right">{txn.quantity}</TableCell>
                  <TableCell align="right">{txn.balanceAfter}</TableCell>
                  <TableCell>{formatDateTime(txn.createdAt)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        ) : (
          <EmptyState compact title="No stock movements yet" />
        )}
      </SectionCard>

      <AmenityForm open={amenityOpen} onClose={() => setAmenityOpen(false)} onSaved={reload} />
    </>
  )
}
