import { Box, Skeleton, Stack } from '@mui/material'

export default function LoadingBlock({ rows = 5, height = 40 }) {
  return (
    <Stack spacing={1.25} sx={{ py: 1 }} aria-label="Loading content">
      {Array.from({ length: rows }).map((_, index) => (
        <Box key={index} sx={{ display: 'flex', gap: 2 }}>
          <Skeleton variant="rounded" height={height} sx={{ flex: 2 }} />
          <Skeleton variant="rounded" height={height} sx={{ flex: 1 }} />
          <Skeleton variant="rounded" height={height} sx={{ flex: 1 }} />
        </Box>
      ))}
    </Stack>
  )
}
