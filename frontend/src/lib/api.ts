import type { Capabilities, ErrorBody, EvaluationStatus, Experiment, ReviewDetail, ReviewListPage, ReviewMode, ReviewRequest, ReviewStatusInfo, SubmitResult } from '@/types/api'

export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string, public details: string[] = []) { super(message) }
}

export const BASE = (import.meta.env.VITE_API_BASE as string | undefined) ?? ''

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let res: Response
  try {
    res = await fetch(`${BASE}/api/v1${path}`, { ...init, headers: { ...(init?.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }), ...(init?.headers ?? {}) } })
  } catch {
    throw new ApiError(0, 'NETWORK', 'Cannot reach the backend. Check that the server is running and try again.')
  }
  if (!res.ok) {
    let body: Partial<ErrorBody> = {}
    try { body = (await res.json()) as ErrorBody } catch { /* non-JSON error body */ }
    throw new ApiError(res.status, body.code ?? 'ERROR', body.message ?? `Request failed (${res.status}).`, body.details ?? [])
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T)
}

export const api = {
  health: () => request<{ status: string }>('/health'),
  capabilities: () => request<Capabilities>('/system/capabilities'),
  submit: (r: ReviewRequest) => request<SubmitResult>('/reviews', { method: 'POST', body: JSON.stringify(r) }),
  status: (id: string) => request<ReviewStatusInfo>(`/reviews/${id}/status`),
  review: (id: string) => request<ReviewDetail>(`/reviews/${id}`),
  reviews: (filters: { q?: string; status?: string; mode?: string; sort?: string; dir?: string; page?: number; size?: number } = {}) => {
    const params = new URLSearchParams(Object.entries(filters).map(([key, value]) => [key, String(value)]))
    return request<ReviewListPage>(`/reviews?${params}`)
  },
  deleteReview: (id: string) => request<void>(`/reviews/${id}`, { method: 'DELETE' }),
  clearHistory: () => request<{ deleted: number }>('/reviews', { method: 'DELETE' }),
  summary: () => request<{ completedReviews: number; totalIssues: number; criticalIssues: number; highIssues: number; averageDurationMs: number | null }>('/dashboard/summary'),
  stats: () => request<{ severityDistribution: Record<string, number>; categoryDistribution: Record<string, number>; modeDistribution: Record<string, number>; trend: { date: string; reviews: number }[] }>('/dashboard/statistics'),
  experiments: () => request<Experiment[]>('/evaluation/experiments'),
  evaluationStatus: () => request<EvaluationStatus>('/evaluation/status'),
  runEvaluation: (b: { name: string; repeats: number; modes: ReviewMode[]; externalAiConsent: boolean }) => request<{ status: string }>('/evaluation/experiments', { method: 'POST', body: JSON.stringify(b) }),
  saveRubric: (id: string, b: { explanationQuality: number | null; correctionCorrectness: number | null; notes: string }) => request<Experiment>(`/evaluation/experiments/${id}/rubric`, { method: 'PATCH', body: JSON.stringify(b) }),
}

export const exportUrl = (id: string, fmt: 'json' | 'pdf') => `${BASE}/api/v1/reviews/${id}/export/${fmt}`
