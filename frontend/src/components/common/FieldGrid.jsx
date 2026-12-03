import { Box } from '@mui/material'

export default function FieldGrid({ children, columns = 2, gap = 2 }) {
  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: {
          xs: '1fr',
          sm: columns >= 2 ? 'repeat(2, minmax(0, 1fr))' : '1fr',
          md: `repeat(${columns}, minmax(0, 1fr))`,
        },
        gap,
      }}
    >
      {children}
    </Box>
  )
}
