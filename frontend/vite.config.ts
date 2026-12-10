/// <reference types="vitest/config" />
import { fileURLToPath, URL } from 'node:url'

import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import Components from 'unplugin-vue-components/vite'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  plugins: [
    vue(),
    // 自動載入 ElMessage、ElMessageBox 等 Element Plus API 及其樣式
    AutoImport({
      resolvers: [ElementPlusResolver()],
      dts: 'src/auto-imports.d.ts',
    }),
    // 自動載入模板中的 <el-xxx> 元件及其樣式
    Components({
      resolvers: [ElementPlusResolver()],
      dts: 'src/components.d.ts',
    }),
  ],

  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },

  // 從 env/ 載入環境變數檔，依 --mode 載入 env/.env.[mode]
  envDir: 'env',

  server: {
    port: 9080,
    // 埠被占用時直接結束，不自動換埠
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
    },
  },

  build: {
    // 正式環境不產生 sourcemap
    sourcemap: mode !== 'prod',
    rolldownOptions: {
      output: {
        // 第三方套件拆為 vendor-element-plus（element-plus）與 vendor（其餘），priority 高者優先比對
        codeSplitting: {
          groups: [
            {
              name: 'vendor-element-plus',
              test: /[\\/]node_modules[\\/]element-plus[\\/]/,
              priority: 20,
            },
            {
              name: 'vendor',
              test: /[\\/]node_modules[\\/]/,
              priority: 10,
            },
          ],
        },
      },
    },
  },

  test: {
    environment: 'jsdom',
    include: ['tests/**/*.{test,spec}.ts'],
    server: {
      deps: {
        // element-plus 及其 import 的 .css 樣式檔交由 Vite 轉換
        inline: ['element-plus'],
      },
    },
    coverage: {
      provider: 'v8',
      include: ['src/**/*.{ts,vue}'],
      exclude: ['src/**/*.d.ts'],
      reporter: ['text', 'html'],
      // 不設定覆蓋率門檻
    },
  },
}))
