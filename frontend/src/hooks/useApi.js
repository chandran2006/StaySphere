import { useCallback, useEffect, useRef, useState } from 'react'
import { apiMessage } from '../services/api'

/**
 * Fetch data with loading/error state. `fetcher` is kept in a ref so callers can
 * pass an inline arrow function and control refetching with `deps`.
 */
export function useApi(fetcher, deps = [], { immediate = true, initialData = null } = {}) {
  const fetcherRef = useRef(fetcher)

  const [data, setData] = useState(initialData)
  const [loading, setLoading] = useState(immediate)
  const [error, setError] = useState(null)
  const mounted = useRef(true)

  useEffect(() => {
    fetcherRef.current = fetcher
  })

  useEffect(() => {
    mounted.current = true
    return () => {
      mounted.current = false
    }
  }, [])

  const load = useCallback(async ({ silent = false } = {}) => {
    if (!silent) setLoading(true)
    setError(null)
    try {
      const result = await fetcherRef.current()
      if (mounted.current) setData(result)
      return result
    } catch (err) {
      if (mounted.current) setError(apiMessage(err))
      return null
    } finally {
      if (mounted.current) setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (!immediate) return undefined
    let cancelled = false
    // Run the initial load on a microtask so React commits first and the
    // fetch never sets state synchronously during the effect.
    Promise.resolve().then(() => {
      if (!cancelled) load()
    })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)

  return { data, setData, loading, error, reload: load }
}
