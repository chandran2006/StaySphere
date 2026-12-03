import { Box, Stack, Typography } from '@mui/material'

export default function PageHeader({ title, subtitle, actions, eyebrow }) {
  return (
    <Stack
      className="ss-page-header"
      direction={{ xs: 'column', sm: 'row' }}
      justifyContent="space-between"
      alignItems={{ xs: 'flex-start', sm: 'center' }}
      spacing={2}
      sx={{ mb: 3 }}
    >
      <Box>
        {eyebrow ? (
          <Typography
            variant="caption"
            sx={{ textTransform: 'uppercase', letterSpacing: '0.14em', fontWeight: 700, color: 'secondary.dark' }}
          >
            {eyebrow}
          </Typography>
        ) : null}
        <Typography variant="h1" sx={{ fontSize: { xs: '1.5rem', md: '1.7rem' }, mt: eyebrow ? 0.5 : 0 }}>
          {title}
        </Typography>
        {subtitle ? (
          <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5, maxWidth: 720 }}>
            {subtitle}
          </Typography>
        ) : null}
      </Box>
      {actions ? (
        <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap sx={{ alignItems: 'center' }}>
          {actions}
        </Stack>
      ) : null}
    </Stack>
  )
}
