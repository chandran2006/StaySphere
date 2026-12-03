import { Box } from '@mui/material'
import SectionCard from '../common/SectionCard'

export default function ChartCard({ title, subtitle, action, children, height = 280, sx }) {
  return (
    <SectionCard title={title} subtitle={subtitle} action={action} sx={sx} contentSx={{ pt: 0.5 }}>
      <Box sx={{ width: '100%', height, minWidth: 0 }}>{children}</Box>
    </SectionCard>
  )
}
