import { Box } from '@mui/material'

export default function StatGrid({ children, minWidth = 210 }) {
  return (
    <Box
      sx={{
        display: 'grid',
        gap: 1.75,
        gridTemplateColumns: { xs: '1fr', sm: `repeat(2, minmax(0, 1fr))`, lg: `repeat(3, minmax(0, 1fr))`, xl: `repeat(4, minmax(${minWidth}px, 1fr))` },
        mb: 3,
      }}
    >
      {children}
    </Box>
  )
}
