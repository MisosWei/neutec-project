import type { LocationQueryValue } from 'vue-router'

import { PAGE_SIZES } from '@/consts/pagination'
import { isDate } from '@/utils/datetime'

const MAX_PAGE = 1_000_000

export type QueryValue = LocationQueryValue | LocationQueryValue[] | undefined

/** 文字，去除頭尾空白；沒有值時為空字串 */
export const parseText = (value: QueryValue): string =>
  typeof value === 'string' ? value.trim() : ''

/** YYYY-MM-DD 日期；格式不正確時為空字串 */
export const parseDate = (value: QueryValue): string => {
  const date = parseText(value)
  return isDate(date) ? date : ''
}

/** 選項之一；不在選項中時為空字串 */
export const parseOption = <T extends string>(value: QueryValue, options: readonly T[]): T | '' =>
  options.find((option) => option === value) ?? ''

/** 頁碼；不正確時為第一頁 */
export const parsePage = (value: QueryValue): number => {
  const page = Number(value)
  return Number.isInteger(page) && page >= 1 && page <= MAX_PAGE ? page : 1
}

/** 每頁筆數；不在選項中時為預設值 */
export const parseSize = (value: QueryValue): number =>
  PAGE_SIZES.find((size) => size === Number(value)) ?? PAGE_SIZES[0]!
