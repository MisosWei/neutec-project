import dayjs from 'dayjs'

/** 將 API 的 UTC 時間轉為使用者當地時間 */
export const formatDateTime = (value: string): string => dayjs(value).format('YYYY-MM-DD HH:mm:ss')

const DATE_FORMAT = 'YYYY-MM-DD'

/** 是否為有效的 YYYY-MM-DD 日期 */
export const isDate = (value: string): boolean =>
  /^\d{4}-\d{2}-\d{2}$/.test(value) && dayjs(value).format(DATE_FORMAT) === value

/** 使用者的時區，如 Asia/Taipei */
export const getTimeZone = (): string => Intl.DateTimeFormat().resolvedOptions().timeZone
