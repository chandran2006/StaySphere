import { Box, Card, Stack, Typography } from '@mui/material'

export default function SectionCard({ title, subtitle, action, children, contentSx, dense, sx }) {
  return (
    <Card sx={{ height: '100%', display: 'flex', flexDirection: 'column', ...sx }}>
      {title ? (
        <Stack
          direction="row"
          alignItems="flex-start"
          justifyContent="space-between"
          spacing={2}
          sx={{ px: dense ? 2 : 2.5, pt: dense ? 1.75 : 2.25, pb: dense ? 1 : 1.25 }}
        >
          <Box>
            <Typography variant="h4">{title}</Typography>
            {subtitle ? (
              <Typography variant="caption" sx={{ display: 'block', mt: 0.35 }}>
                {subtitle}
              </Typography>
            ) : null}
          </Box>
          {action}
        </Stack>
      ) : null}
      <Box sx={{ px: dense ? 2 : 2.5, pb: dense ? 1.75 : 2.5, flex: 1, minWidth: 0, ...contentSx }}>
        {children}
      </Box>
    </Card>
  )
}
