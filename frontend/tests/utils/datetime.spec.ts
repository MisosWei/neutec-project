import { describe, expect, it, vi } from 'vitest'

import { formatDateTime, isDate } from '@/utils/datetime'

describe('formatDateTime', () => {
  it('converts utc time to the local time zone', () => {
    vi.stubEnv('TZ', 'Asia/Taipei')
    expect(formatDateTime('2026-12-10T20:30:00Z')).toBe('2026-12-11 04:30:00')

    vi.stubEnv('TZ', 'UTC')
    expect(formatDateTime('2026-12-10T20:30:00Z')).toBe('2026-12-10 20:30:00')
    vi.unstubAllEnvs()
  })
})

describe('isDate', () => {
  it.each([
    ['2026-12-10', true],
    ['2026-02-30', false],
    ['2026-1-1', false],
    ['abc', false],
    ['', false],
  ])('checks whether %j is a date', (value, expected) => {
    expect(isDate(value)).toBe(expected)
  })
})
