import { useEffect, useState } from 'react'
import {
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  Divider,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import PrintRoundedIcon from '@mui/icons-material/PrintRounded'
import PictureAsPdfRoundedIcon from '@mui/icons-material/PictureAsPdfRounded'
import { billingService } from '../../services/billingService'
import { apiMessage } from '../../services/api'
import { exportInvoicePdf } from '../../utils/pdf'
import { formatCurrency, formatDate, formatDateTime } from '../../utils/format'
import StatusChip from '../common/StatusChip'
import ErrorBanner from '../common/ErrorBanner'

const Row = ({ label, value, strong }) => (
  <Stack direction="row" justifyContent="space-between" sx={{ py: 0.4 }}>
    <Typography variant="body2" color={strong ? 'text.primary' : 'text.secondary'} fontWeight={strong ? 700 : 400}>
      {label}
    </Typography>
    <Typography variant="body2" fontWeight={strong ? 700 : 500}>
      {value}
    </Typography>
  </Stack>
)

export default function InvoiceView(props) {
  if (!props.open || !props.billId) return null
  return <InvoiceViewBody {...props} />
}

function InvoiceViewBody({ onClose, billId }) {
  const [invoice, setInvoice] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    billingService
      .invoice(billId)
      .then((data) => {
        if (active) setInvoice(data)
      })
      .catch((err) => {
        if (active) setError(apiMessage(err, 'Could not load the invoice'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [billId])

  const bill = invoice?.bill

  return (
    <Dialog open onClose={onClose} maxWidth="md" fullWidth PaperProps={{ className: 'ss-dialog-paper' }}>
      <DialogContent sx={{ p: { xs: 2.5, sm: 4 } }} className="ss-print-area">
        {loading ? (
          <Box sx={{ display: 'grid', placeItems: 'center', py: 6 }}>
            <CircularProgress size={26} />
          </Box>
        ) : error ? (
          <ErrorBanner message={error} />
        ) : bill ? (
          <>
            <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={2}>
              <Box>
                <Stack direction="row" spacing={1.25} alignItems="center">
                  <Box
                    sx={{
                      width: 38,
                      height: 38,
                      borderRadius: 2,
                      background: 'linear-gradient(135deg, #C9A227 0%, #E4C55B 100%)',
                      color: '#0B1F3A',
                      display: 'grid',
                      placeItems: 'center',
                      fontWeight: 800,
                    }}
                  >
                    S
                  </Box>
                  <Box>
                    <Typography sx={{ fontWeight: 800, fontSize: '1rem' }}>{invoice.hotelName}</Typography>
                    <Typography variant="caption">{invoice.hotelAddress}</Typography>
                  </Box>
                </Stack>
                <Typography variant="caption" sx={{ display: 'block', mt: 1 }}>
                  GSTIN {invoice.hotelGstin}
                </Typography>
              </Box>
              <Box sx={{ textAlign: { sm: 'right' } }}>
                <Typography variant="caption" sx={{ textTransform: 'uppercase', letterSpacing: '0.12em', fontWeight: 700 }}>
                  Tax invoice
                </Typography>
                <Typography sx={{ fontWeight: 800, fontSize: '1.1rem' }}>{bill.billNumber}</Typography>
                <Typography variant="caption" sx={{ display: 'block' }}>
                  {formatDateTime(bill.generatedAt)}
                </Typography>
                <Box sx={{ mt: 0.75 }}>
                  <StatusChip value={bill.paymentStatus} />
                </Box>
              </Box>
            </Stack>

            <Divider sx={{ my: 2.5 }} />

            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
              <Box>
                <Typography variant="caption" sx={{ fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.1em' }}>
                  Billed to
                </Typography>
                <Typography sx={{ fontWeight: 700, mt: 0.5 }}>{bill.guestName}</Typography>
                <Typography variant="body2" color="text.secondary">
                  Booking {bill.bookingRef} · Room {bill.roomNumber} ({bill.roomType})
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {formatDate(bill.checkInDate)} → {formatDate(bill.checkOutDate)} · {bill.nights} night(s)
                </Typography>
              </Box>
              <Box>
                <Typography variant="caption" sx={{ fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.1em' }}>
                  Settlement
                </Typography>
                <Row label="Grand total" value={formatCurrency(bill.grandTotal)} strong />
                <Row label="Amount paid" value={formatCurrency(bill.amountPaid)} />
                <Row label="Balance due" value={formatCurrency(bill.balanceDue)} strong />
              </Box>
            </Box>

            <Table size="small" sx={{ mt: 3 }}>
              <TableHead>
                <TableRow>
                  <TableCell>Description</TableCell>
                  <TableCell align="right">Qty</TableCell>
                  <TableCell align="right">Unit price</TableCell>
                  <TableCell align="right">Amount</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {bill.lines.map((line) => (
                  <TableRow key={line.id}>
                    <TableCell>{line.description}</TableCell>
                    <TableCell align="right">{line.quantity}</TableCell>
                    <TableCell align="right">{formatCurrency(line.unitPrice)}</TableCell>
                    <TableCell align="right">{formatCurrency(line.lineTotal)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>

            <Box sx={{ display: 'flex', justifyContent: 'flex-end', mt: 2 }}>
              <Box sx={{ width: { xs: '100%', sm: 300 } }}>
                <Row label="Room charges" value={formatCurrency(bill.roomCharges)} />
                <Row label="Food charges" value={formatCurrency(bill.foodCharges)} />
                <Row label="Additional services" value={formatCurrency(bill.additionalServices)} />
                <Divider sx={{ my: 0.75 }} />
                <Row label="Subtotal" value={formatCurrency(bill.subtotal)} />
                <Row label={`GST @ ${(Number(bill.taxRate) * 100).toFixed(0)}%`} value={formatCurrency(bill.taxAmount)} />
                <Row label="Discount" value={`- ${formatCurrency(bill.discount)}`} />
                <Divider sx={{ my: 0.75 }} />
                <Row label="Grand total" value={formatCurrency(bill.grandTotal)} strong />
                <Row label="Paid" value={formatCurrency(bill.amountPaid)} />
                <Row label="Balance due" value={formatCurrency(bill.balanceDue)} strong />
              </Box>
            </Box>

            {invoice.payments.length ? (
              <Box sx={{ mt: 3 }}>
                <Typography variant="h5" sx={{ mb: 1 }}>
                  Payments
                </Typography>
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Date</TableCell>
                      <TableCell>Method</TableCell>
                      <TableCell>Reference</TableCell>
                      <TableCell align="right">Amount</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {invoice.payments.map((payment) => (
                      <TableRow key={payment.id}>
                        <TableCell>{formatDateTime(payment.paidAt)}</TableCell>
                        <TableCell>{payment.method}</TableCell>
                        <TableCell>{payment.referenceNo || '—'}</TableCell>
                        <TableCell align="right">{formatCurrency(payment.amount)}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </Box>
            ) : null}

            <Typography variant="caption" sx={{ display: 'block', mt: 3, textAlign: 'center', color: 'text.secondary' }}>
              Thank you for staying with StaySphere. This is a computer-generated invoice.
            </Typography>
          </>
        ) : null}
      </DialogContent>
      <DialogActions sx={{ px: 3, py: 2 }} className="ss-no-print">
        <Button onClick={onClose}>Close</Button>
        <Button
          startIcon={<PrintRoundedIcon />}
          onClick={() => window.print()}
          disabled={!bill}
        >
          Print
        </Button>
        <Button
          variant="contained"
          startIcon={<PictureAsPdfRoundedIcon />}
          onClick={() => exportInvoicePdf(invoice)}
          disabled={!bill}
        >
          Download PDF
        </Button>
      </DialogActions>
    </Dialog>
  )
}
