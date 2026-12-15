# Blog Admin System — Frontend

Blog Admin System 的前端應用，提供登入與文章管理介面。

> 系統整體架構與上層設計理念請見[根目錄 README](../README.md)。
>
> **開發時必須遵循 [API.md](../API.md)**：型別、yup 驗證規則、錯誤處理皆以該文件為準；API 有變更時先更新 API.md 再修改程式碼。

---

## 本機快速啟動

需要 Node.js 26，並先啟動後端（`http://localhost:8081`，見 [backend/README.md](../backend/README.md#本機快速啟動)）：

```sh
cd frontend
npm ci
npm run dev
```

開啟 http://localhost:9080，`/api` 的請求會轉發至後端。測試帳號見[根目錄 README](../README.md#快速開始)。

---

## 技術選型

| 項目 | 技術 | 版本 |
|---|---|---|
| 框架 | Vue 3 + TypeScript | Vue 3.5、TypeScript 5.9 |
| 建置工具 | Vite | 8.4 |
| 路由 | Vue Router | 4.6 |
| 狀態管理 | Pinia | 4.1 |
| HTTP | Axios | 1.22 |
| UI 元件庫 | Element Plus（依需求自動載入元件） | 2.14 |
| 樣式 | Element Plus 內建樣式與 CSS 變數 + Vue Scoped CSS | — |
| 表單驗證 | VeeValidate + yup（`@vee-validate/yup`） | VeeValidate 4.15、yup 1.7 |
| 時間處理 | dayjs | 1.11 |
| API 型別產生 | openapi-typescript | 7.13 |
| 程式碼品質 | ESLint（flat config）+ Prettier | ESLint 10、Prettier 3.10 |
| 測試 | Vitest、Vue Test Utils、MSW、@vitest/coverage-v8 | Vitest 5.1 |

> Node.js 需求：`^22.12.0 || ^24.0.0 || >=26.0.0`（見 `package.json` 的 `engines`）。完整版本以 `package-lock.json` 為準。
>
> TypeScript 維持 5.x：typescript-eslint 與 openapi-typescript 目前尚不支援 6 以上版本。

---

## 目錄結構

採用**先依技術分層、層內再依功能分**的結構，與後端一致。

```
frontend/
├── env/              各環境的環境變數（Vite envDir）
├── nginx/            nginx 設定樣板
├── src/
│   ├── api/          由後端 OpenAPI 產生的型別，以及對應的別名
│   ├── assets/       全域樣式與主題變數
│   ├── components/   元件，依功能分資料夾；common/ 為共用元件
│   ├── composables/  可重用的邏輯
│   ├── consts/       常數
│   ├── enums/        列舉
│   ├── router/       路由定義與路由守衛
│   ├── services/     呼叫 API 的函式；http/ 為 Axios 實例、攔截器與錯誤處理
│   ├── stores/       Pinia store
│   ├── utils/        工具函式
│   └── views/        頁面，依功能分資料夾
└── tests/            測試，目錄結構對應 src/
```

---

## 環境設定（Vite env）

使用 Vite 內建的環境變數機制，依 `--mode` 載入對應的 `.env.[mode]` 檔案。環境變數檔統一放在 `env/` 資料夾，於 `vite.config.ts` 設定 `envDir: 'env'`。

| 檔案 | Mode | 用途 | 對應後端 Profile |
|---|---|---|---|
| `env/.env` | — | 所有環境共用的預設值 | — |
| `env/.env.dev-local` | `dev-local` | 本機開發伺服器 | `local` |
| `env/.env.dev` | `dev` | 開發環境（Compose 完整模式預設） | `dev` |
| `env/.env.sit` | `sit` | 系統整合測試環境 | `sit` |
| `env/.env.prod` | `prod` | 正式環境 | `prod` |

- **本機模式命名為 `dev-local` 而非 `local`**：Vite 會在所有模式下載入 `.env.local`（本機覆寫用，且通常不進版控），若 mode 命名為 `local`，其設定檔會與這個特殊檔案同名而互相干擾
- 只有 `VITE_` 開頭的變數會被打包進前端程式碼，且**任何人都看得到**，因此不可放入任何機密資訊
- 以 `env.d.ts` 宣告 `ImportMetaEnv` 型別，讀取環境變數時有型別檢查
- 環境變數在**打包時寫入**程式碼，每個環境需分別打包；容器建置時以 build arg 指定 mode

變數項目：

| 變數 | 說明 |
|---|---|
| `VITE_API_BASE_URL` | API 路徑前綴，預設 `/api/v1` |
| `VITE_LOG_LEVEL` | logger 輸出層級（`DEBUG` / `INFO` / `WARN` / `ERROR`） |

---

## 路由

- **需要登入的頁面都放在同一個父路由下**：`meta.requiresAuth` 設定在父路由，子路由自動繼承，之後新增的頁面即使忘了標註，也預設需要登入
- **路由守衛**（`router/main-routes.ts`）
  - 未登入時導向登入頁，並以 `redirect` 參數記住原本要前往的頁面，登入後帶回；`redirect` 只接受站內路徑
  - 已登入者進入登入頁時導向首頁
  - 進入需登入的頁面前先取得選單，每位使用者只取得一次；**首頁依選單導向第一個頁面**，不寫死特定頁面
  - **Token 是否過期只由後端判斷**，前端不以使用者的電腦時間檢查
- **登入狀態改變時的導頁**：登出或登入失效時前往登入頁，其他分頁登入時離開登入頁
- 頁面元件以 `() => import()` 延遲載入；登入頁與登入後的版面立即載入
- 換頁時顯示全域 loading

### 選單

- 選單由 `services/menu-service.ts` 的 `getMenus()` 提供，目前回傳前端定義的內容；後端提供選單 API 後，只需修改此函式
- 圖示以名稱表示（如 `document`），由側邊選單元件對應至實際的圖示

---

## 共用機制

### 分頁列表

新的查詢頁面只需提供路由名稱、篩選條件的解析與查詢函式，即具備與文章列表相同的行為（網址同步、換頁、調整筆數、只採用最後一次查詢、超出範圍時前往最後一頁）：

```ts
const list = usePagedList<UserFilters, UserItem>({
  routeName: RouteName.USER_LIST,
  parseFilters: (query) => ({ keyword: parseText(query.keyword) }),
  fetchPage: (filters, params) => searchUsers({ ...filters, ...params }),
})
```

- 分頁列使用 `ListPagination.vue`；網址參數的解析函式位於 `utils/route-query.ts`

### Loading

- **全域 loading**：換頁與呼叫 API 期間，於頁面頂端顯示線條；多個請求同時進行時，全部完成後才結束
- **避免快速閃爍**（`useSmoothLoading`）：超過 200 毫秒才顯示；結束後持續顯示 300 毫秒，期間有新的請求時不中斷。列表與 Dialog 的 loading 使用相同機制
- 不需顯示的請求加上 `skipLoading: true`，如輸入標籤時的建議查詢
- 送出按鈕於送出當下立即顯示 loading，避免重複送出

### 表單

- 以 VeeValidate + yup 定義驗證規則，規則寫在使用該表單的元件中，須與 [API.md — 欄位驗證規則](../API.md#欄位驗證規則) 一致
- 離開欄位時驗證；欄位有錯誤後，改為輸入當下即重新驗證（`utils/form-field.ts`）
- 後端回傳的欄位錯誤（`VALIDATION_FAILED` 的 `errors`）顯示於對應欄位
- 輸入有字數上限時顯示目前字數；超過上限時顯示錯誤，不截斷輸入，避免貼上長文時內容遺失
- 表單有修改時，關閉前詢問是否放棄修改

### 權限顯示

- 依登入者的角色與資料的擁有者，隱藏沒有權限的操作按鈕；後端仍會再次檢查權限

### 時間顯示

- API 回傳 UTC 時間（ISO-8601），一律以 dayjs 轉為使用者當地時間顯示
- 依日期篩選時只傳年月日，並附上瀏覽器的時區，由後端換算時差

---

## API 串接

### 分層與解耦

```
後端 DTO / 網址路徑
     ↓ （npm run gen:api 自動產生）
api/schema.d.ts          ← 只有型別，只依賴 HTTP 介面（路徑 + 方法 + 資料格式）
     ↓
api/types/*.ts           ← 唯一對應後端 DTO 名稱的地方
     ↓
services/*.ts            ← 以 Axios 呼叫 API，函式依功能命名
     ↓
components / views       ← 不知道後端的任何命名
```

- 使用 **openapi-typescript 只產生型別**，不產生 API 呼叫類別與方法，因此**不依賴後端的 Controller 名稱、`@Tag` 與 Java 方法名稱**
- 後端修改 DTO 名稱時，前端只需修改 `api/types/` 中的對應
- 元件只呼叫 `services/` 中依功能命名的函式（如 `searchArticles()`、`updateArticle()`），API 的變動只影響服務層
- 產生的 `schema.d.ts` **提交至版控**：不必啟動後端即可打包；後端修改 API 時，可從 diff 看出對前端的影響

產生指令（需先啟動後端並開啟 Swagger）：

```sh
npm run gen:api
```

### HTTP 統一處理

- `http-service.ts` 建立 Axios 實例，攔截器拆分為獨立檔案
- **request-auth-interceptor**：自動在 header 加上 `Authorization: Bearer <token>`
- **token-refresh-interceptor**：收到 `TOKEN_EXPIRED` 時換發 Token 並重送請求，規則見下方「自動換發 Token」
- **response-error-interceptor**：依 ProblemDetail 的 `code` 統一處理，對應方式以 [API.md — 錯誤代碼](../API.md#錯誤代碼) 為準
  - `REFRESH_TOKEN_INVALID`，或重送後仍為 `TOKEN_EXPIRED` → 清除登入狀態，導回登入頁並提示「登入已逾時，請重新登入」
  - `UNAUTHENTICATED` → 清除登入狀態，導回登入頁
  - `VALIDATION_FAILED` → 交由表單將 `errors` 顯示於對應欄位
  - `ARTICLE_VERSION_CONFLICT` → 交由表單處理
  - `ARTICLE_FORBIDDEN`、`ARTICLE_NOT_FOUND` → 顯示對應提示
  - `INTERNAL_ERROR` 與其他 → 顯示通用錯誤提示，500 時一併顯示 `traceId`

### 自動換發 Token

- **使用者不會察覺 Token 過期**：換發成功後重送原本的請求，填寫到一半的表單不會遺失
- **同時過期的請求只換發一次**：其他請求等待同一次換發的結果；其他分頁已換發時直接採用，不再換發
- **每個請求最多換發一次**，不會無限循環
- **換發的逾時為 5 秒，沒有收到回應時自動重試一次**：後端允許舊的 Refresh Token 在使用後 10 秒內再次換發，重試須在此時間內送達；兩邊的設定須一併調整
- **網路錯誤造成換發失敗時不登出**，只顯示錯誤，可再次操作
- **換發期間已登出或改為其他帳號登入時，不採用換發結果，也不重送**，避免以另一個使用者的身分送出請求
- Refresh Token 存於 `HttpOnly` cookie，由瀏覽器自動帶上，前端程式碼不會接觸

### 登入狀態

- 以 Pinia 管理 Access Token 與登入使用者，並同步存入 localStorage，重新整理後仍保持登入；localStorage 的資料損壞時視為未登入
- **多個分頁同步登入狀態**：以瀏覽器的 `storage` 事件偵測，一個分頁登入或登出時，其他分頁跟著導頁
- **不清除較新的登入狀態**：重新登入後才收到的舊請求 401 會被忽略；收到 401 時若其他分頁已重新登入，直接採用新的登入狀態
- **HTTP 層不直接操作路由**：攔截器只清除登入狀態，由 `main-routes.ts` 監看登入狀態並導頁，避免模組循環引用

---

## 與 Angular 的對照

題目部分要求以 Angular 用語描述，本專案以 Vue 3 實作，對應方式如下：

| 題目要求（Angular） | Vue 的對應做法 |
|---|---|
| Reactive Form | VeeValidate + yup：以 schema 定義表單結構與驗證規則 |
| `ChangeDetectionStrategy.OnPush` | Vue 的響應式系統只更新有變動的部分，不需手動設定變更偵測；衍生的資料以 `computed` 快取，相依的資料改變時才重新計算 |
| Lazy Loading 與功能模組分離 | Vue Router 的 `() => import()`、`defineAsyncComponent`，以及依功能劃分的目錄 |

---

## 開發設定

### Vite

- `@` 路徑別名指向 `src/`
- 開發伺服器使用 **9080** 埠，並啟用 `strictPort`（埠被占用時直接結束，不會自動換埠）
- Proxy：`/api` 轉發至後端 `http://localhost:8081`
- 打包時將第三方套件拆分為獨立檔案（`vendor`、`vendor-element-plus`），提升瀏覽器快取效率；Vite 8 改用 Rolldown 打包，以 `build.rolldownOptions.output.codeSplitting.groups` 設定（取代已標示淘汰的 `manualChunks`）
- 正式環境（`prod`）不產生 sourcemap

### 樣式

- 元件外觀使用 Element Plus 內建樣式；版面排列使用 CSS 的 Grid 與 Flexbox
- 主題色與品牌色集中於 `assets/styles/theme.css`：主色為寶藍色，搭配天藍漸層線條與黃色點綴；狀態色較 Element Plus 預設值深，確保文字清晰
- 登入頁使用漸層背景，登入後的頁面維持素色背景，以閱讀與操作為主
- 頁面自訂樣式寫在元件內的 Scoped CSS，顏色、間距等盡量引用 Element Plus 的 CSS 變數，保持風格一致

### 程式碼品質

- **ESLint flat config**：整合 Vue、TypeScript、Prettier 規則
  - **所有環境使用同一套標準**，違規一律視為錯誤，避免本機與正式檢查結果不一致
  - 函式一律使用 arrow function（`func-style`、`prefer-arrow-callback`）
  - 啟用 `no-console`（錯誤等級），統一使用 `utils/logger.ts`
  - 自動產生的檔案（`src/api/schema.d.ts`、`auto-imports.d.ts`、`components.d.ts`）不做檢查；手寫的 `src/api/types/` 仍需檢查
- **tsconfig**：啟用 `strict` 模式，各設定附註解說明

### Logger

- `utils/logger.ts` 依環境變數 `VITE_LOG_LEVEL` 決定輸出層級，正式環境只輸出 `WARN` 以上

---

## 測試策略

| 測試類型 | 工具 | 測試重點 |
|---|---|---|
| 單元測試 | Vitest | 工具函式、Pinia store、路由守衛與導頁、HTTP 攔截器（錯誤處理、自動換發 Token）、loading 的顯示時機 |
| 元件測試 | Vitest + Vue Test Utils | 登入表單、文章表單 Dialog（驗證訊息、送出行為、版本衝突）、標籤輸入、列表的搜尋與換頁、登出 |
| API 模擬 | MSW（Mock Service Worker） | 在 HTTP 層模擬後端回應，元件程式碼不需為測試修改 |

### 覆蓋率

- 使用 `@vitest/coverage-v8` 產生覆蓋率報表
- **不設定門檻**：畫面元件難以達到高覆蓋率，以報表作為參考

---

## 可用指令

所有指令皆可在 macOS、Linux、Windows 執行。

### 開發

| 指令 | 說明 |
|---|---|
| `npm run dev` | 以 `dev-local` 模式啟動開發伺服器（`http://localhost:9080`，`/api` 轉發至 `http://localhost:8081`） |
| `npm run gen:api` | 由後端 OpenAPI 產生型別至 `src/api/schema.d.ts`（需先啟動後端） |

### 打包與預覽

| 指令 | 說明 |
|---|---|
| `npm run build:dev` | 型別檢查後以 `dev` 模式打包 |
| `npm run build:sit` | 型別檢查後以 `sit` 模式打包 |
| `npm run build:prod` | 型別檢查後以 `prod` 模式打包（不產生 sourcemap） |
| `npm run preview` | 預覽已打包的 `dist/` |

### 程式碼品質

| 指令 | 說明 |
|---|---|
| `npm run type-check` | 以 `vue-tsc` 進行型別檢查 |
| `npm run lint` | ESLint 檢查 |
| `npm run lint:fix` | ESLint 檢查並自動修正 |
| `npm run format` | Prettier 格式化 |
| `npm run format:check` | 檢查格式是否符合 Prettier 規則 |

### 測試

| 指令 | 說明 |
|---|---|
| `npm test` | 執行所有測試 |
| `npm run test:watch` | 監看模式執行測試 |
| `npm run test:coverage` | 執行測試並產生覆蓋率報表（`coverage/`） |
