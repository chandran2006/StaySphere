import { useState } from 'react'
import { IconButton, InputAdornment, TextField } from '@mui/material'
import VisibilityRoundedIcon from '@mui/icons-material/VisibilityRounded'
import VisibilityOffRoundedIcon from '@mui/icons-material/VisibilityOffRounded'

/**
 * Password input with a show/hide toggle.
 *
 * The field stays controlled so MUI's floating label reflects the value; an
 * uncontrolled input leaves the label sitting on top of the entered text.
 */
export default function PasswordField({ value, onChange, label = 'Password', error, helperText, ...rest }) {
  const [visible, setVisible] = useState(false)

  return (
    <TextField
      {...rest}
      label={label}
      type={visible ? 'text' : 'password'}
      value={value ?? ''}
      onChange={onChange}
      fullWidth
      error={Boolean(error)}
      helperText={helperText}
      slotProps={{
        input: {
          endAdornment: (
            <InputAdornment position="end">
              <IconButton
                size="small"
                edge="end"
                onClick={() => setVisible((current) => !current)}
                aria-label={visible ? 'Hide password' : 'Show password'}
              >
                {visible ? (
                  <VisibilityOffRoundedIcon fontSize="small" />
                ) : (
                  <VisibilityRoundedIcon fontSize="small" />
                )}
              </IconButton>
            </InputAdornment>
          ),
        },
      }}
    />
  )
}
