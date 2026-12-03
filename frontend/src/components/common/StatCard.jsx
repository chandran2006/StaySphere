import { Box, Card, CardContent, Stack, Typography } from '@mui/material'

const TONES = {
  navy: { bg: 'rgba(11,31,58,0.08)', fg: '#0B1F3A' },
  gold: { bg: 'rgba(201,162,39,0.14)', fg: '#8A6A12' },
  green: { bg: 'rgba(21,127,91,0.12)', fg: '#157F5B' },
  red: { bg: 'rgba(180,35,24,0.1)', fg: '#B42318' },
  blue: { bg: 'rgba(23,92,211,0.1)', fg: '#175CD3' },
  grey: { bg: 'rgba(102,112,133,0.12)', fg: '#475467' },
}

export default function StatCard({ icon, label, value, hint, tone = 'navy' }) {
  const palette = TONES[tone] || TONES.navy
  return (
    <Card sx={{ height: '100%' }}>
      <CardContent sx={{ p: 2.25, '&:last-child': { pb: 2.25 } }}>
        <Stack direction="row" spacing={1.5} alignItems="flex-start" justifyContent="space-between">
          <Box sx={{ minWidth: 0 }}>
            <Typography
              variant="caption"
              sx={{ fontWeight: 700, letterSpacing: '0.04em', textTransform: 'uppercase', color: 'text.secondary' }}
            >
              {label}
            </Typography>
            <Typography variant="h2" sx={{ fontSize: '1.55rem', mt: 0.75, lineHeight: 1.15 }}>
              {value}
            </Typography>
            {hint ? (
              <Typography variant="caption" sx={{ display: 'block', mt: 0.75 }}>
                {hint}
              </Typography>
            ) : null}
          </Box>
          {icon ? (
            <Box
              sx={{
                width: 40,
                height: 40,
                borderRadius: 2,
                display: 'grid',
                placeItems: 'center',
                backgroundColor: palette.bg,
                color: palette.fg,
                flexShrink: 0,
              }}
            >
              {icon}
            </Box>
          ) : null}
        </Stack>
      </CardContent>
    </Card>
  )
}
