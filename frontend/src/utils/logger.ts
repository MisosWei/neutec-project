/* eslint-disable no-console */

const LEVELS = ['DEBUG', 'INFO', 'WARN', 'ERROR'] as const

type Level = (typeof LEVELS)[number]

/** 是否輸出該層級，依環境變數 VITE_LOG_LEVEL 決定 */
const isEnabled = (level: Level): boolean => {
  return LEVELS.indexOf(level) >= LEVELS.indexOf(import.meta.env.VITE_LOG_LEVEL)
}

/** 依層級輸出訊息至瀏覽器的 console */
export const logger = {
  debug: (...args: unknown[]) => isEnabled('DEBUG') && console.debug(...args),
  info: (...args: unknown[]) => isEnabled('INFO') && console.info(...args),
  warn: (...args: unknown[]) => isEnabled('WARN') && console.warn(...args),
  error: (...args: unknown[]) => isEnabled('ERROR') && console.error(...args),
}
