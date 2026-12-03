import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'

const NAVY = [11, 31, 58]
const GOLD = [201, 162, 39]
const MUTED = [102, 112, 133]

const money = (value) =>
  `Rs. ${Number(value ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

function decorate(doc, title, subtitle) {
  const width = doc.internal.pageSize.getWidth()
  doc.setFillColor(...NAVY)
  doc.rect(0, 0, width, 26, 'F')
  doc.setTextColor(255, 255, 255)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.text('StaySphere Residency, Ooty', 14, 11)
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(8)
  doc.text('Charing Cross, Ooty, The Nilgiris, Tamil Nadu 643001  |  GSTIN 33STAYS1234F1Z5', 14, 17)
  doc.setFillColor(...GOLD)
  doc.rect(0, 26, width, 1.2, 'F')

  doc.setTextColor(...NAVY)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(13)
  doc.text(title, 14, 38)
  if (subtitle) {
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(9)
    doc.setTextColor(...MUTED)
    doc.text(subtitle, 14, 44)
  }
}

function addFooters(doc, generatedAt) {
  const pages = doc.internal.getNumberOfPages()
  const width = doc.internal.pageSize.getWidth()
  const height = doc.internal.pageSize.getHeight()
  for (let page = 1; page <= pages; page += 1) {
    doc.setPage(page)
    doc.setDrawColor(228, 231, 236)
    doc.line(14, height - 14, width - 14, height - 14)
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(7.5)
    doc.setTextColor(...MUTED)
    doc.text(`StaySphere · Hotel Booking, Housekeeping & Purchase Management · Generated ${generatedAt}`, 14, height - 9)
    doc.text(`Page ${page} of ${pages}`, width - 14, height - 9, { align: 'right' })
  }
}

/**
 * Export a tabular report. This is a browser-generated PDF, not an
 * Oracle Reports / BI Publisher output.
 */
export function exportTablePdf({ title, subtitle, columns, rows, filename, summary }) {
  const doc = new jsPDF({ orientation: columns.length > 5 ? 'landscape' : 'portrait', unit: 'mm' })
  const generatedAt = new Date().toLocaleString('en-IN')
  decorate(doc, title, subtitle)

  let startY = subtitle ? 50 : 44
  if (summary?.length) {
    doc.setFontSize(8.5)
    doc.setTextColor(...NAVY)
    doc.setFont('helvetica', 'bold')
    doc.text(summary.map((item) => `${item.label}: ${item.value}`).join('     |     '), 14, startY)
    startY += 6
  }

  autoTable(doc, {
    startY,
    head: [columns.map((column) => column.header)],
    body: rows.map((row) => columns.map((column) => column.value(row) ?? '')),
    styles: { fontSize: 7.6, cellPadding: 2, textColor: [28, 36, 52] },
    headStyles: { fillColor: NAVY, textColor: [255, 255, 255], fontStyle: 'bold', fontSize: 7.6 },
    alternateRowStyles: { fillColor: [248, 249, 251] },
    margin: { left: 14, right: 14, bottom: 20 },
  })
  addFooters(doc, generatedAt)
  doc.save(`${filename || 'staysphere-report'}.pdf`)
}

/** Printable guest invoice generated in the browser. */
export function exportInvoicePdf(invoice) {
  const { bill, payments } = invoice
  const doc = new jsPDF({ unit: 'mm' })
  const generatedAt = new Date().toLocaleString('en-IN')
  decorate(doc, `Tax Invoice ${invoice.invoiceNumber}`, `Issued ${new Date(bill.generatedAt).toLocaleString('en-IN')}`)

  doc.setFontSize(9)
  doc.setTextColor(...NAVY)
  doc.setFont('helvetica', 'bold')
  doc.text('Billed to', 14, 54)
  doc.setFont('helvetica', 'normal')
  doc.setTextColor(...MUTED)
  doc.text(
    [
      bill.guestName,
      `Booking ${bill.bookingRef}`,
      `Room ${bill.roomNumber} · ${bill.roomType}`,
      `${bill.checkInDate} to ${bill.checkOutDate} · ${bill.nights} night(s)`,
    ],
    14,
    59,
  )

  doc.setFont('helvetica', 'bold')
  doc.setTextColor(...NAVY)
  doc.text('Invoice summary', 120, 54)
  doc.setFont('helvetica', 'normal')
  doc.setTextColor(...MUTED)
  doc.text(
    [
      `Status: ${bill.paymentStatus}`,
      `Grand total: ${money(bill.grandTotal)}`,
      `Paid: ${money(bill.amountPaid)}`,
      `Balance: ${money(bill.balanceDue)}`,
    ],
    120,
    59,
  )

  autoTable(doc, {
    startY: 82,
    head: [['Description', 'Qty', 'Unit price', 'Line total']],
    body: bill.lines.map((line) => [
      line.description,
      line.quantity,
      money(line.unitPrice),
      money(line.lineTotal),
    ]),
    styles: { fontSize: 8.5, cellPadding: 2.5 },
    headStyles: { fillColor: NAVY, textColor: [255, 255, 255] },
    columnStyles: { 1: { halign: 'right' }, 2: { halign: 'right' }, 3: { halign: 'right' } },
    margin: { left: 14, right: 14 },
  })

  const afterTable = doc.lastAutoTable.finalY + 8
  const rows = [
    ['Room charges', money(bill.roomCharges)],
    ['Food charges', money(bill.foodCharges)],
    ['Additional services', money(bill.additionalServices)],
    ['Subtotal', money(bill.subtotal)],
    [`GST @ ${(Number(bill.taxRate) * 100).toFixed(0)}%`, money(bill.taxAmount)],
    ['Discount', `- ${money(bill.discount)}`],
    ['Grand total', money(bill.grandTotal)],
    ['Amount paid', money(bill.amountPaid)],
    ['Balance due', money(bill.balanceDue)],
  ]
  autoTable(doc, {
    startY: afterTable,
    body: rows,
    theme: 'plain',
    styles: { fontSize: 8.5, cellPadding: 1.6 },
    columnStyles: { 0: { halign: 'left' }, 1: { halign: 'right', fontStyle: 'bold' } },
    margin: { left: 120, right: 14 },
  })

  if (payments?.length) {
    autoTable(doc, {
      startY: afterTable + 4,
      head: [['Payment date', 'Method', 'Reference', 'Amount']],
      body: payments.map((payment) => [
        new Date(payment.paidAt).toLocaleString('en-IN'),
        payment.method,
        payment.referenceNo || '—',
        money(payment.amount),
      ]),
      styles: { fontSize: 8, cellPadding: 2 },
      headStyles: { fillColor: [244, 245, 247], textColor: NAVY },
      margin: { left: 14, right: 80 },
      tableWidth: 78,
    })
  }

  addFooters(doc, generatedAt)
  doc.save(`${invoice.invoiceNumber}.pdf`)
}
