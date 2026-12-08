import { useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'
import type { ReviewStatus } from '@/types/api'

export const isTerminal = (s?: ReviewStatus) => s === 'COMPLETED' || s === 'PARTIALLY_COMPLETED' || s === 'FAILED'

/** Polls the real status endpoint every second until the review finishes, then loads the full report. */
export function useReviewResult(id: string | null) {
  const status = useQuery({ queryKey: ['status', id], queryFn: () => api.status(id as string), enabled: !!id, refetchInterval: (q) => (isTerminal(q.state.data?.status) ? false : 1000) })
  const done = isTerminal(status.data?.status)
  const detail = useQuery({ queryKey: ['review', id], queryFn: () => api.review(id as string), enabled: !!id && done })
  return { status, detail, done }
}

export const useCapabilities = () => useQuery({ queryKey: ['capabilities'], queryFn: api.capabilities, staleTime: 60_000 })
export const useHealth = () => useQuery({ queryKey: ['health'], queryFn: api.health, refetchInterval: 15_000, retry: false })
