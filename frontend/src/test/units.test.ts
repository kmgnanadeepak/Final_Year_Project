import { afterEach, describe, expect, it, vi } from 'vitest'
import { api, ApiError } from '@/lib/api'
import { replaceLines, fmtMs, pct } from '@/lib/utils'
import { groupRuns } from '@/pages/EvaluationPage'
import type { Experiment } from '@/types/api'

afterEach(() => vi.unstubAllGlobals())

describe('utils', () => {
  it('replaces an inclusive line range', () => { expect(replaceLines('a\nb\nc\nd', 2, 3, 'X\nY\nZ')).toBe('a\nX\nY\nZ\nd') })
  it('rejects invalid ranges', () => { expect(replaceLines('a\nb', 0, 1, 'x')).toBeNull(); expect(replaceLines('a\nb', 2, 5, 'x')).toBeNull() })
  it('formats durations and percentages', () => { expect(fmtMs(450)).toBe('450 ms'); expect(fmtMs(2500)).toBe('2.5 s'); expect(fmtMs(null)).toBe('—'); expect(pct(0.5)).toBe('50.0%') })
})

describe('api client', () => {
  it('maps backend error bodies to ApiError', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 400, json: async () => ({ code: 'INVALID_INPUT', message: 'bad', details: ['x'] }) }))
    await expect(api.review('1')).rejects.toMatchObject({ status: 400, code: 'INVALID_INPUT', message: 'bad', details: ['x'] })
  })
  it('reports unreachable backend as a network ApiError', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('fail')))
    const e = await api.health().catch((x) => x)
    expect(e).toBeInstanceOf(ApiError)
    expect(e.code).toBe('NETWORK')
  })
  it('tolerates non-JSON error responses', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 502, json: async () => { throw new Error('html') } }))
    await expect(api.health()).rejects.toMatchObject({ status: 502 })
  })
  it('sends the AI consent flag with the review request and never a source-retention flag', async () => {
    const f = vi.fn().mockResolvedValue({ ok: true, status: 202, json: async () => ({ id: 'x' }) })
    vi.stubGlobal('fetch', f)
    await api.submit({ fileName: 'A.java', language: 'java', sourceCode: 'class A {}', mode: 'HYBRID', externalAiConsent: true })
    const body = JSON.parse(f.mock.calls[0][1].body as string)
    expect(body).toMatchObject({ mode: 'HYBRID', externalAiConsent: true })
    expect(body).not.toHaveProperty('retainSource')
    expect(f.mock.calls[0][0]).toBe('/api/v1/reviews')
  })
})

describe('evaluation grouping', () => {
  it('groups by run and orders static, AI, hybrid', () => {
    const e = (m: string, g: string) => ({ reviewMode: m, runGroup: g }) as unknown as Experiment
    const g = groupRuns([e('HYBRID', 'a'), e('STATIC_ONLY', 'a'), e('AI_ONLY', 'a'), e('STATIC_ONLY', 'b')])
    expect(g).toHaveLength(2)
    expect(g[0].map((x) => x.reviewMode)).toEqual(['STATIC_ONLY', 'AI_ONLY', 'HYBRID'])
  })
})
