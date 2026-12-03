import { Chip } from '@mui/material'
import { humanize, statusColor } from '../../constants'

export default function StatusChip({ value, size = 'small', label }) {
  if (!value) return null
  const color = statusColor(value)
  return (
    <Chip
      size={size}
      label={label ?? humanize(value)}
      sx={{
        backgroundColor: color.bg,
        color: color.fg,
        border: `1px solid ${color.border}`,
        fontWeight: 700,
      }}
    />
  )
}
