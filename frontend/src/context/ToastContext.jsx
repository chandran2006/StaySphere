import { useCallback, useMemo, useRef, useState } from 'react'
import { Alert, Snackbar } from '@mui/material'
import { ToastContext } from './toast'

export function ToastProvider({ children }) {
  const [toast, setToast] = useState(null)
  const sequence = useRef(0)

  const show = useCallback((message, severity = 'success') => {
    sequence.current += 1
    setToast({ id: sequence.current, message, severity })
  }, [])

  const value = useMemo(
    () => ({
      show,
      success: (message) => show(message, 'success'),
      error: (message) => show(message, 'error'),
      info: (message) => show(message, 'info'),
      warning: (message) => show(message, 'warning'),
    }),
    [show],
  )

  return (
    <ToastContext.Provider value={value}>
      {children}
      <Snackbar
        key={toast?.id}
        open={Boolean(toast)}
        autoHideDuration={4500}
        onClose={() => setToast(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
      >
        {toast ? (
          <Alert
            severity={toast.severity}
            variant="filled"
            onClose={() => setToast(null)}
            sx={{ minWidth: 260, borderRadius: 2 }}
          >
            {toast.message}
          </Alert>
        ) : undefined}
      </Snackbar>
    </ToastContext.Provider>
  )
}
