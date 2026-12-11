import { describe, expect, it } from 'vitest'

import { safeRedirect } from '@/utils/safe-redirect'

describe('safeRedirect', () => {
  it.each(['/articles', '/articles?keyword=vue&page=2', '/login-history'])('accepts %s', (path) => {
    expect(safeRedirect(path)).toBe(path)
  })

  it.each([
    undefined,
    null,
    ['/a'],
    '',
    'articles',
    'https://evil.com',
    '//evil.com',
    '/\\evil.com',
    'javascript:alert(1)',
    '/login',
    '/login?redirect=/login',
  ])('falls back to the article list for %j', (value) => {
    expect(safeRedirect(value)).toBe('/articles')
  })
})
