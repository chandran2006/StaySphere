/** Mirrors the server-side password policy in AuthDtos.PASSWORD_PATTERN. */
export const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,72}$/

export const PASSWORD_MESSAGE =
  'Use at least 8 characters including upper case, lower case and a number'

/** 0-4 score with a label, used only to guide the user (the API is authoritative). */
export function passwordStrength(password = '') {
  let score = 0
  if (password.length >= 8) score += 1
  if (/[a-z]/.test(password) && /[A-Z]/.test(password)) score += 1
  if (/\d/.test(password)) score += 1
  if (/[^A-Za-z0-9]/.test(password) || password.length >= 14) score += 1

  const labels = ['Too short', 'Weak', 'Fair', 'Good', 'Strong']
  const colors = ['#B42318', '#B42318', '#B54708', '#175CD3', '#157F5B']
  return { score, label: labels[score], color: colors[score] }
}
