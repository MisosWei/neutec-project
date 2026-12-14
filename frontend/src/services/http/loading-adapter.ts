import axios, { type AxiosAdapter } from 'axios'

import { useLoadingStore } from '@/stores/loading'

const send = axios.getAdapter(axios.defaults.adapter)

/** 送出請求，期間顯示全域 loading；skipLoading 的請求除外 */
export const loadingAdapter: AxiosAdapter = async (config) => {
  if (config.skipLoading) {
    return send(config)
  }
  const finish = useLoadingStore().start()
  try {
    return await send(config)
  } finally {
    finish()
  }
}
