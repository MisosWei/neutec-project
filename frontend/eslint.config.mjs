// ESLint flat config：整合 Vue、TypeScript、Prettier 規則
import prettierRecommended from 'eslint-plugin-prettier/recommended'
import pluginVue from 'eslint-plugin-vue'
import { defineConfig } from 'eslint/config'
import tseslint from 'typescript-eslint'

export default defineConfig(
  {
    name: 'app/ignores',
    ignores: [
      'dist/',
      'coverage/',
      // 不檢查自動產生的檔案
      'src/api/schema.d.ts',
      'src/auto-imports.d.ts',
      'src/components.d.ts',
    ],
  },

  // TypeScript 建議規則
  tseslint.configs.recommended,

  // Vue 建議規則
  pluginVue.configs['flat/recommended'],
  {
    name: 'app/vue-typescript',
    files: ['**/*.vue'],
    languageOptions: {
      parserOptions: {
        // .vue 檔的 <script lang="ts"> 交給 typescript-eslint 解析
        parser: tseslint.parser,
      },
    },
  },

  {
    name: 'app/rules',
    rules: {
      // 禁止 console，輸出訊息使用 utils/logger.ts
      'no-console': 'error',
      // 函式一律使用 arrow function
      'func-style': ['error', 'expression'],
      'prefer-arrow-callback': 'error',
    },
  },

  // Prettier：以 ESLint 回報格式問題，並關閉與 Prettier 衝突的規則；需放在最後
  prettierRecommended,
)
