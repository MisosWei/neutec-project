# Blog Admin System — Frontend

Blog Admin System 的前端應用，提供登入與文章管理介面。

> 系統整體架構與上層設計理念請見[根目錄 README](../README.md)。
>
> **開發時必須遵循 [API.md](../API.md)**：型別、yup 驗證規則、錯誤處理皆以該文件為準；API 有變更時先更新 API.md 再修改程式碼。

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
├── env/                          各環境的環境變數（Vite envDir）
│   ├── .env                      所有環境共用
│   ├── .env.dev-local
│   ├── .env.dev
│   ├── .env.sit
│   └── .env.prod
├── src/
│   ├── api/
│   │   ├── schema.d.ts           由後端 OpenAPI 自動產生的型別（不可手動修改）
│   │   └── types/                對應自動產生型別的別名（唯一引用 schema.d.ts 的地方）
│   ├── assets/styles/            theme.css（Element Plus 主題變數與品牌色）、main.css（全域樣式）
│   ├── components/
│   │   ├── common/               SideMenu.vue（側邊選單）、ListPagination.vue（分頁列）
│   │   └── article/              ArticleFormDialog.vue（新增 / 編輯）、
│   │                             ArticleSearchForm.vue（篩選條件）、ArticleViewDialog.vue（檢視）、ArticleStatusTag.vue、TagInput.vue
│   ├── composables/              可重用邏輯：use-paged-list.ts（分頁列表的共用機制）、use-article-list.ts（文章列表）、
│   │                             use-smooth-loading.ts（避免 loading 閃爍）
│   ├── consts/                   常數，如 localStorage 的 key、路由路徑、側邊選單、每頁筆數、Element Plus 的顯示文字
│   ├── enums/                    列舉，如 ErrorCode（錯誤代碼）、RouteName（路由名稱）、ArticleStatus 與其中文名稱、UserRole（使用者角色）
│   ├── router/
│   │   ├── static-routes.ts      路由定義
│   │   ├── main-routes.ts        建立 router、路由守衛，以及登入狀態改變時的導頁
│   │   └── route-meta.d.ts       路由 meta 的型別
│   ├── services/
│   │   ├── http/
│   │   │   ├── http-service.ts   建立 Axios 實例
│   │   │   ├── api-error.ts      API 錯誤
│   │   │   ├── axios-config.d.ts 請求設定的自訂欄位
│   │   │   ├── loading-adapter.ts  呼叫 API 期間顯示全域 loading
│   │   │   └── interceptors/     request-auth-interceptor.ts、token-refresh-interceptor.ts、
│   │   │                         response-error-interceptor.ts
│   │   ├── auth-service.ts
│   │   ├── article-service.ts
│   │   ├── menu-service.ts       取得選單（目前定義於前端）
│   │   └── tag-service.ts
│   ├── stores/                   auth.ts（Token 與登入使用者）、menu.ts（選單）、loading.ts（全域 loading）
│   ├── utils/                    logger.ts、datetime.ts、form-field.ts、http-header.ts、route-query.ts、safe-redirect.ts
│   ├── views/
│   │   ├── AdminLayout.vue       登入後的版面（頁首、側邊選單），作為父路由元件
│   │   ├── auth/                 LoginView.vue
│   │   ├── article/              ArticleListView.vue
│   │   └── error/                NotFoundView.vue
│   ├── App.vue
│   ├── main.ts                   進入點：建立 App、註冊 Pinia / Router
│   └── env.d.ts                  環境變數型別宣告
├── tests/                        測試，目錄結構對應 src/
├── index.html
├── vite.config.ts
├── tsconfig.json                 TypeScript 專案參照（app / node / vitest）
├── tsconfig.app.json             src/ 的設定
├── tsconfig.node.json            vite.config.ts 等 Node 端設定
├── tsconfig.vitest.json          tests/ 的設定
├── .prettierrc.json
├── .prettierignore
├── eslint.config.mjs
├── nginx/
│   └── default.conf.template     nginx 設定樣板，所有環境共用
├── .dockerignore
└── Dockerfile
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

| 路徑 | 頁面 | 需要登入 | 載入方式 |
|---|---|---|---|
| `/` | 首頁，導向選單的第一個頁面 | 是 | — |
| `/login` | 登入 | 否 | 立即載入 |
| `/articles` | 文章列表（新增、編輯以 Dialog 開啟） | 是 | 延遲載入 |
| `/:pathMatch(.*)*` | 找不到頁面 | — | 延遲載入 |

- 登入後的頁面以 `AdminLayout` 作為父路由，`meta.requiresAuth: true` 設定在**父路由**上，子路由自動繼承：之後新增的頁面即使忘了標註，也預設需要登入（安全預設）
- **路由守衛**（`main-routes.ts`）
  - 以 `to.matched.some(r => r.meta.requiresAuth)` 判斷（涵蓋父路由繼承），未登入導向登入頁，並以 `redirect` 參數記住原本要前往的頁面，登入後直接帶回
  - 已登入者進入 `/login` 時導向首頁
  - 進入需登入的頁面前先取得選單，每位使用者只取得一次；**首頁依選單導向第一個頁面**，不寫死特定頁面
  - **Token 是否過期只由後端判斷**：前端不以使用者的電腦時間檢查，避免時間不準造成誤判；API 回傳 `TOKEN_EXPIRED` 時才換發，無法換發時導向登入頁
- **登入狀態改變時的導頁**（`followSession`）：登出或登入失效時前往登入頁，並記住原本的頁面；其他分頁登入時離開登入頁

### 選單

- 選單由 `services/menu-service.ts` 的 `getMenus()` 提供，目前回傳 `consts/menu.ts` 的內容；後端提供選單 API 後，只需修改此函式
- 圖示以名稱表示（如 `document`），由 `SideMenu.vue` 對應至實際的圖示

### 延遲載入策略

依實際效益決定，而非每個頁面都延遲載入：

| 對象 | 方式 | 理由 |
|---|---|---|
| 登入頁、AdminLayout | 立即載入 | 使用者第一眼就會看到，延遲載入反而多一次下載 |
| 文章列表頁、404 頁 | 延遲載入（`() => import()`） | 登入後或少數情況才需要 |
| 文章表單 Dialog | 延遲載入（`defineAsyncComponent`） | 按下按鈕才需要，表單驗證套件一併延後載入 |
| Element Plus | 依需求自動載入（`unplugin-vue-components` + `ElementPlusResolver`） | 套件才是主要體積來源，效果最大 |

> 目前規模下延遲載入的效益有限，但這是功能變多時的標準做法，且成本幾乎為零。

---

## 頁面設計

### 登入頁

- Email 格式與必填驗證、密碼必填驗證；Email 自動去除頭尾空白：離開欄位時驗證，欄位有錯誤後改為輸入當下驗證
- 送出時按鈕顯示 loading，避免重複送出
- 登入失敗時於表單上方顯示「帳號或密碼錯誤」，直到下次送出
- 登入後回到原本要前往的頁面；`redirect` 參數只接受站內路徑，避免被用來導向外部網站

### 登入後的版面

- 上方為頁首（系統名稱、使用者名稱、登出），左側為側邊選單，選單內容見上方「選單」
- 手機寬度時側邊選單收合，由頁首的按鈕開啟
- 登出時呼叫 API 使伺服器端的登入失效；API 失敗時仍清除瀏覽器的登入狀態並回到登入頁

### 文章列表頁

- 顯示標題、作者、建立時間、發佈狀態
- 編輯、刪除按鈕**只在目前登入者為作者本人或 `ADMIN` 時顯示**（後端仍會再次檢查權限）
- 點選標題開啟檢視視窗；標題以主色顯示，滑鼠移過時加上底線
- 每頁筆數可選 10、20、50，預設 10；變更後從第一頁開始
- 篩選條件、頁碼與每頁筆數**同步至網址**（如 `/articles?keyword=vue&page=2&size=20`，預設值省略），重新整理或返回上一頁時狀態不會消失
- 刪除前顯示確認對話框
- 可依標題、狀態、建立日期篩選；按 Enter 或搜尋按鈕才執行，並從第一頁開始，「清除」會移除所有條件
- 建立日期只傳年月日，並附上瀏覽器的時區，由後端換算時差
- 檢視視窗可閱讀所有文章的內容
- 查詢中顯示 loading；查詢失敗顯示「文章載入失敗」，沒有資料顯示「找不到符合的文章」
- 只採用最後一次查詢的結果，避免較慢的舊查詢覆蓋新結果
- 目前頁碼沒有資料時（如刪除該頁最後一篇），自動前往最後一頁

### 分頁列表的共用機制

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

### 新增 / 編輯文章 Dialog

- 新增與編輯共用 `ArticleFormDialog`，以 `articleId` 是否為 `null` 區分
- 欄位與驗證規則依 [API.md — 欄位驗證規則](../API.md#欄位驗證規則)：標題、內容、標籤（自由輸入，並提示既有標籤）、發佈狀態（草稿 / 已發佈）
- **編輯時重新查詢文章**：列表不含內容與 `version`，開啟 Dialog 時呼叫 `GET /articles/{id}` 取得完整資料後帶入表單，查詢期間顯示 loading
- 送出時一併帶上 `version`；收到 409 時提示「文章已被其他人修改」，讓使用者選擇載入最新內容，或返回複製目前輸入的內容
- 標籤輸入：按 Enter 加入輸入的文字，或以方向鍵、滑鼠選擇建議；不會自動選取第一個建議，避免加入錯誤的標籤
- 輸入的標籤與既有標籤只有大小寫不同時，於加入當下換成既有標籤的寫法
- 後端回傳的欄位錯誤顯示於對應欄位
- 表單有修改時，關閉 Dialog 前詢問「確定放棄修改嗎？」
- 編輯時於表單最下方顯示作者與建立時間（唯讀）
- 標題與內容顯示目前字數；超過上限時顯示錯誤，不截斷輸入，避免貼上長文時內容遺失
- 儲存成功後關閉 Dialog 並顯示成功提示；新增後回到沒有篩選的第一頁，編輯後留在目前頁面

### 時間顯示

- API 回傳 UTC 時間（ISO-8601），一律以 dayjs 轉為使用者當地時間顯示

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

## 容器

**多階段建置**：

| 階段 | 映像檔 | 內容 |
|---|---|---|
| 建置 | `node:26-alpine` | 先複製 `package.json`、`package-lock.json` 執行 `npm ci`，再複製原始碼執行 `npm run build:${BUILD_MODE}` |
| 執行 | `nginxinc/nginx-unprivileged:stable-alpine` | 只放打包後的 `dist/` 與 nginx 樣板，以一般使用者執行並監聽 8080 |

- `BUILD_MODE` 由 Compose 傳入，值與根目錄 `.env` 的 `APP_ENV` 相同（`dev` / `sit` / `prod`），對應 `env/.env.[mode]`
- 先安裝套件再複製原始碼：只修改原始碼時，安裝套件的映像檔層可直接使用快取
- 映像檔只指定主版本（或 nginx 的 `stable` 通道），自動取得安全性修補
- `.dockerignore` 排除 `node_modules`、`dist`、`coverage` 等

nginx 負責：

- 提供 SPA 靜態檔：找不到的路徑回傳 `index.html`，交由前端路由處理
- 將 `/api/` 轉發至 backend
- **快取**：`assets/` 下的檔案名稱含 hash，設定長期快取（`immutable`）；`index.html` 設定 `no-cache`，部署新版本後立即生效
- 啟用 gzip 壓縮
- **CSP（Content-Security-Policy）**：只允許載入與連線至本站資源，降低 XSS 竊取 Token 的風險；`style-src-attr` 允許行內樣式，供 Element Plus 計算元件尺寸與位置使用

### nginx 設定樣板

各環境的 nginx 設定只有「後端位址」可能不同，因此使用 nginx 映像檔內建的**樣板機制**，只維護一份設定：

- 樣板 `nginx/default.conf.template` 複製至映像檔的 `/etc/nginx/templates/`
- 容器啟動時自動以環境變數代入樣板，產生實際的設定檔
  ```nginx
  location /api/ {
      proxy_pass ${BACKEND_URL};
  }
  ```
- `BACKEND_URL` 由 Compose（或其他部署環境）設定，Compose 中為 `http://backend:8080`
- **同一個映像檔可部署到不同環境**，後端位址改變時不需重新建置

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
