import { Box, Stack, Typography } from '@mui/material'
import { passwordStrength } from '../../utils/password'

/** Four-segment strength meter shown under a new-password field. */
export default function PasswordStrength({ password = '' }) {
  if (!password) return null
  const { score, label, color } = passwordStrength(password)

  return (
    <Stack spacing={0.75} sx={{ mt: -1 }}>
      <Stack direction="row" spacing={0.5}>
        {[0, 1, 2, 3].map((index) => (
          <Box
            key={index}
            sx={{
              height: 5,
              flex: 1,
              borderRadius: 1,
              backgroundColor: index < score ? color : '#E4E7EC',
              transition: 'background-color 150ms ease',
            }}
          />
        ))}
      </Stack>
      <Typography variant="caption" sx={{ color }}>
        Password strength: {label}
      </Typography>
    </Stack>
  )
}
