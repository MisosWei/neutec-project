/// <reference types="vite/client" />

/** 環境變數型別宣告，對應 env/.env* 檔案 */
interface ImportMetaEnv {
  /** API 路徑前綴，預設 /api/v1 */
  readonly VITE_API_BASE_URL: string
  /** logger 輸出層級 */
  readonly VITE_LOG_LEVEL: 'DEBUG' | 'INFO' | 'WARN' | 'ERROR'
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
