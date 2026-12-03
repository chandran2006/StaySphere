import { Box, Button, Stack, Typography } from '@mui/material'
import InboxRoundedIcon from '@mui/icons-material/InboxRounded'

export default function EmptyState({ title = 'Nothing here yet', message, actionLabel, onAction, icon, compact }) {
  return (
    <Stack
      alignItems="center"
      justifyContent="center"
      spacing={1.25}
      sx={{ py: compact ? 4 : 7, px: 2, textAlign: 'center', color: 'text.secondary' }}
    >
      <Box
        sx={{
          width: 48,
          height: 48,
          borderRadius: '50%',
          display: 'grid',
          placeItems: 'center',
          backgroundColor: 'rgba(11,31,58,0.06)',
          color: 'primary.main',
        }}
      >
        {icon || <InboxRoundedIcon />}
      </Box>
      <Typography variant="h5" color="text.primary">
        {title}
      </Typography>
      {message ? (
        <Typography variant="body2" sx={{ maxWidth: 420 }}>
          {message}
        </Typography>
      ) : null}
      {actionLabel && onAction ? (
        <Button variant="outlined" size="small" onClick={onAction} sx={{ mt: 1 }}>
          {actionLabel}
        </Button>
      ) : null}
    </Stack>
  )
}
