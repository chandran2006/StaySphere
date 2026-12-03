import { createTheme } from '@mui/material/styles'

export const NAVY = '#0B1F3A'
export const GOLD = '#C9A227'
export const CANVAS = '#F5F6F8'

const theme = createTheme({
  palette: {
    mode: 'light',
    primary: { main: NAVY, light: '#1E3A5F', dark: '#061224', contrastText: '#FFFFFF' },
    secondary: { main: GOLD, light: '#D4AF37', dark: '#A8821B', contrastText: '#0B1F3A' },
    background: { default: CANVAS, paper: '#FFFFFF' },
    text: { primary: '#1C2434', secondary: '#667085' },
    divider: '#E4E7EC',
    success: { main: '#157F5B' },
    warning: { main: '#B54708' },
    error: { main: '#B42318' },
    info: { main: '#175CD3' },
  },
  shape: { borderRadius: 12 },
  typography: {
    fontFamily: '"Plus Jakarta Sans", "Segoe UI", system-ui, -apple-system, sans-serif',
    h1: { fontSize: '1.9rem', fontWeight: 800, letterSpacing: '-0.02em' },
    h2: { fontSize: '1.5rem', fontWeight: 800, letterSpacing: '-0.01em' },
    h3: { fontSize: '1.2rem', fontWeight: 700 },
    h4: { fontSize: '1.05rem', fontWeight: 700 },
    h5: { fontSize: '0.95rem', fontWeight: 700 },
    h6: { fontSize: '0.875rem', fontWeight: 700 },
    body1: { fontSize: '0.9rem' },
    body2: { fontSize: '0.83rem' },
    button: { textTransform: 'none', fontWeight: 600, fontSize: '0.85rem' },
    caption: { fontSize: '0.75rem', color: '#667085' },
  },
  components: {
    MuiCssBaseline: {
      styleOverrides: {
        body: { backgroundColor: CANVAS },
      },
    },
    MuiPaper: {
      styleOverrides: {
        root: { backgroundImage: 'none' },
      },
    },
    MuiCard: {
      defaultProps: { elevation: 0 },
      styleOverrides: {
        root: {
          border: '1px solid #E4E7EC',
          borderRadius: 16,
          boxShadow: '0 1px 2px rgba(16,24,40,0.04), 0 6px 18px rgba(16,24,40,0.04)',
        },
      },
    },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: {
        root: { borderRadius: 10, paddingInline: 16, minHeight: 38 },
        containedPrimary: { '&:hover': { backgroundColor: '#1E3A5F' } },
      },
    },
    MuiTextField: {
      defaultProps: { size: 'small' },
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: { borderRadius: 10, backgroundColor: '#fff' },
      },
    },
    MuiTableCell: {
      styleOverrides: {
        head: {
          fontSize: '0.72rem',
          fontWeight: 700,
          letterSpacing: '0.06em',
          textTransform: 'uppercase',
          color: '#475467',
          backgroundColor: '#F9FAFB',
          borderBottom: '1px solid #E4E7EC',
          whiteSpace: 'nowrap',
        },
        body: { fontSize: '0.83rem', borderBottom: '1px solid #F0F2F5' },
      },
    },
    MuiChip: {
      styleOverrides: {
        root: { fontWeight: 600, borderRadius: 8 },
        sizeSmall: { height: 24, fontSize: '0.72rem' },
      },
    },
    MuiDialog: {
      styleOverrides: {
        paper: { borderRadius: 16 },
      },
    },
    MuiTooltip: {
      defaultProps: { arrow: true },
    },
    MuiTab: {
      styleOverrides: { root: { textTransform: 'none', fontWeight: 600, minHeight: 44 } },
    },
    MuiListItemButton: {
      styleOverrides: { root: { borderRadius: 10, marginInline: 8 } },
    },
  },
})

export default theme
