import { ROUTE_PATHS } from '@/consts/route-paths'

/** 登入後要前往的站內路徑；不是站內路徑時回傳文章列表 */
export const safeRedirect = (value: unknown): string => {
  const isInternal = typeof value === 'string' && /^\/(?![/\\])/.test(value)
  if (!isInternal || value.split(/[?#]/)[0] === ROUTE_PATHS.LOGIN) {
    return ROUTE_PATHS.ARTICLES
  }
  return value
}
