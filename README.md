# Blog Admin System

前後端分離的部落格文章管理系統，提供登入驗證與文章的新增、查詢、編輯、刪除（CRUD）、搜尋、分頁功能。

---

## 技術選型

| 面向 | 技術與版本 |
|---|---|
| 前端 | Vue 3.5、TypeScript 5.9、Vite 8.4、Element Plus 2.14 |
| 後端 | Java 21、Spring Boot 4.1.3、Spring Security 7.1、Hibernate 7.4 |
| 資料庫 | PostgreSQL 18 |
| Schema Migration | Flyway 12.4 |
| 建置工具 | Maven 3.9（Maven Wrapper）、Node.js 26 |
| 容器 | Podman 6.2 + podman-compose 1.6，或 Docker 29 + Docker Compose 5（兩者皆已實測） |

完整清單見 [backend/README.md](backend/README.md#技術選型)、[frontend/README.md](frontend/README.md#技術選型)。

---

## 設計理念

### 1. 前後端分離，以 RESTful API 溝通

- 前端只負責畫面與互動，後端負責商業邏輯與資料存取
- 雙方只透過 HTTP + JSON 溝通；API 以資源命名（如 `/articles`、`/articles/{id}`），並使用正確的 HTTP 方法與狀態碼
- 後端不使用 Session，API 請求只驗證 JWT，不需查詢登入狀態，方便日後水平擴展；只有換發 Token 與登出時才查詢資料庫
- **以 OpenAPI 規格作為前後端的約定**：前端由 OpenAPI 自動產生型別，只依賴 HTTP 介面（路徑、方法、資料格式），不依賴後端的類別或方法命名；後端重構程式碼不會影響前端

### 2. 分層架構

採用**先依照技術分層再依功能分類**的結構：

- **Controller**：接收請求、檢查參數格式、轉換回應，不寫商業邏輯
- **Service**：商業邏輯、交易控制、權限判斷（例如只能修改自己的文章）
- **Repository**：只負責存取資料庫
- 每一層只呼叫下一層，不跨層
- **DTO 與 Entity 分開**：API 格式與資料表結構各自獨立，修改其中一邊不會影響另一邊

### 3. 資料結構設計

- 資料表正規化：使用者、文章、標籤各自一張表，以外鍵建立關聯
- **資料庫本身也檢查資料**：以 NOT NULL、UNIQUE、外鍵、CHECK 等約束確保資料正確
- **稽核欄位**：每張表（關聯表除外）都有 `create_user`、`create_datetime`、`update_user`、`update_datetime`，由程式自動填寫，資料庫以 NOT NULL 保證不缺漏
- **重要資料軟刪除**：使用者資料以軟刪除保留紀錄，並以 CHECK 約束確保刪除狀態與刪除紀錄一致
- **樂觀鎖**：文章以版本號控制多人同時編輯，後儲存者會收到衝突提示，而不是直接覆蓋他人內容
- **時間統一以 UTC 儲存**：資料庫與 API 一律使用帶時區的時間，由前端依使用者所在時區顯示
- 資料表的建立與修改由 Flyway 做版本控管，可追蹤、可重現

### 4. 驗證邏輯

- **資料驗證有三道防線**
  1. 前端表單驗證：即時提示，改善使用者體驗
  2. 後端 Bean Validation（`@Valid`）：真正擋住錯誤資料，因為前端可以被繞過
  3. 資料庫約束：最後一道防線
- **身分驗證**：Spring Security + JWT，登入後核發短效期的 Access Token，過期時以 Refresh Token 自動換發
- **權限**：文章只有作者本人與 `ADMIN` 能修改或刪除，在 Service 層檢查
- **不洩漏帳號資訊**：登入失敗一律回傳「帳號或密碼錯誤」，不區分帳號不存在或密碼錯誤，避免被用來探測帳號是否存在

### 5. 錯誤處理

- **後端集中處理**：以 `@RestControllerAdvice` 統一處理所有例外，把自訂的業務例外對應到正確的狀態碼（400 / 401 / 403 / 404 / 409），並統一以 ProblemDetail（RFC 7807）格式回傳；欄位驗證錯誤會列出是哪個欄位、錯在哪裡
- **前端集中處理**：以 Axios 攔截器統一處理錯誤回應
  - 401 → Token 過期時自動換發並重送請求；無法換發時清除登入狀態，導回登入頁
  - 403 → 提示沒有權限
  - 欄位錯誤 → 把錯誤訊息顯示在對應欄位上
  - 其他 → 顯示通用錯誤提示
- 不把內部錯誤細節（如 stack trace）回傳給前端

### 6. 環境與設定管理

- **同一套程式碼，透過設定切換環境**：以 Spring Profile 區分 `local` / `dev` / `sit` / `prod`，不需修改程式碼
- **單一變數統一環境**：Compose 以 `APP_ENV` 同時決定後端的 Spring Profile 與前端的打包模式，前後端不會使用不同的環境設定
- **敏感資料不進版控**：DB 帳號密碼、JWT 金鑰等透過環境變數注入；版控中的 `.env` 只含本機使用的預設值，其他環境的設定檔不提交
- **開發工具預設關閉**：Swagger 預設關閉，只在 `local` / `dev` / `sit` 開啟，避免在正式環境暴露 API 細節
- **測試資料與正式結構分開**：資料表結構的 migration 所有環境都會執行；測試帳號與範例文章只在 `local` / `dev` / `sit` 載入，正式環境不會有測試資料
- **最小暴露**：容器之間透過 Compose 內部網路溝通；backend 與 db 的埠只綁定 `127.0.0.1`，僅供本機開發與除錯使用

---

## 系統架構

### 架構圖

```
                 ┌──────────────── Compose 內部網路 ────────────────┐
                 │                                                 │
瀏覽器 ──:8080──► │  frontend (nginx)                               │
                 │   ├─ /         → Vue 靜態檔（SPA）               │
                 │   └─ /api/**   → 轉發至 backend:8080             │
                 │                      │                          │
127.0.0.1:8081 ─►│  backend (Spring Boot)  ← Swagger UI（依環境開關）│
                 │                      │ JDBC                     │
127.0.0.1:5432 ─►│  db (PostgreSQL)                                │
                 │                      │                          │
                 │  volume: pgdata（資料保存）                      │
                 └─────────────────────────────────────────────────┘
```

- 前端透過 nginx 反向代理呼叫後端，瀏覽器看到的是同一個來源，不需處理 CORS
- Swagger UI 不經過 nginx，直接連到 backend 的 `8081` 埠

### 埠號配置

| 服務 | 容器內 | Host | 用途 |
|---|---|---|---|
| frontend | 8080 | `8080` | 瀏覽器開啟系統 |
| backend | 8080 | `127.0.0.1:8081` | Swagger UI、直接測試 API |
| db | 5432 | `127.0.0.1:5432` | 以資料庫工具查看資料 |

> nginx 在容器內使用 8080 而非 80：Podman 預設以 rootless 模式執行，在 Linux 上一般使用者無法使用 1024 以下的埠。

### 請求流程（以查詢文章列表為例）

1. 瀏覽器發出 `GET /api/v1/articles?keyword=vue&page=1`，Axios 自動在 header 加上 `Authorization: Bearer <token>`
2. nginx 將請求轉發給 backend
3. Spring Security 驗證 Token 的簽章與有效時間，通過後將目前使用者放入 SecurityContext
4. Controller → Service → Repository → PostgreSQL
5. 成功回傳分頁結果；失敗回傳 ProblemDetail 格式的錯誤

### 登入流程

```
登入頁 ─ POST /api/v1/auth/login {email, password} ─► backend
       ◄─ 200 { accessToken, user } + Set-Cookie: refresh_token ─ 以 BCrypt 比對密碼，成功即簽發
Access Token 存入 localStorage → 之後每次請求都帶上
Access Token 過期 → 後端回 401 TOKEN_EXPIRED
       → 前端自動呼叫 POST /api/v1/auth/refresh → 取得新的 Token → 重送原本的請求
無法換發 → 前端清除登入狀態，導回登入頁並提示「登入已逾時，請重新登入」
登出 ─ POST /api/v1/auth/logout ─► 該次登入的 Refresh Token 立即失效，並清除 cookie
```

| | Access Token | Refresh Token |
|---|---|---|
| 有效時間 | 30 分鐘 | 從登入起算 9 小時，換發時不延長 |
| 存放位置 | localStorage | `HttpOnly` cookie，JavaScript 無法讀取 |
| 伺服器端 | 不保存 | 資料庫保存雜湊值 |

- 有效時間可於設定檔調整（`app.jwt.expiration`、`app.refresh-token.expiration`）
- Refresh Token 每次使用都會換新，舊的再被使用時視為外洩，該次登入立即失效
- 詳細規則見 [API.md — Token 規則](API.md#token-規則)

### API 規範

- 路徑統一以 `/api/v1` 開頭

### 執行模式

| 模式 | 用途 | 方式 |
|---|---|---|
| 開發模式 | 日常開發，修改即時生效 | Compose 只啟動 db；後端 `mvn spring-boot:run`、前端 `npm run dev`（Vite proxy 將 `/api` 轉給後端） |
| 完整模式 | 交付、測試、展示 | `podman compose up --build -d`，三個服務一次啟動 |

兩種模式下前端都以相對路徑 `/api` 呼叫後端，程式碼不需修改。

### 環境設定（Spring Profile）

| Profile | 用途 | Swagger |
|---|---|---|
| `local` | 本機以 IDE 或 `mvn` 執行 | 開啟 |
| `dev` | 開發環境（Compose 完整模式預設） | 開啟 |
| `sit` | 系統整合測試環境 | 開啟 |
| `prod` | 正式環境 | 關閉 |
| `test` | 自動化測試專用 | — |

## 後端架構

Spring Boot 4.1 + Maven，採用 Controller / Service / Repository 分層架構。

專案結構、程式設計規範、錯誤處理與測試策略詳見 [backend/README.md](backend/README.md)。

## 資料庫設計

PostgreSQL，資料表結構由 Flyway 管理。

### ER 關係

```
users 1 ──── N articles N ──── M tags
  │               （透過 article_tags 關聯）
  └── 1 ──── N refresh_tokens
```

| 資料表 | 說明 | 刪除方式 |
|---|---|---|
| `users` | 使用者 | 軟刪除 |
| `articles` | 文章 | 硬刪除 |
| `tags` | 標籤 | 硬刪除 |
| `article_tags` | 文章與標籤的關聯 | 隨文章一併刪除 |
| `refresh_tokens` | Refresh Token 的雜湊值 | 硬刪除（登出、外洩、過期時） |

### 設計重點

- 主鍵使用 `BIGINT GENERATED ALWAYS AS IDENTITY`（SQL 標準寫法）
- 稽核欄位記錄使用者 ID；由系統（migration、seed）建立的資料以 `0` 代表 SYSTEM
- Email、標籤名稱不分大小寫且不可重複；使用者軟刪除後，其 Email 可重新使用
- 刪除文章時自動刪除其標籤關聯；使用者採軟刪除，文章的作者關聯不受影響

完整資料表定義與 migration 規劃詳見 [backend/README.md](backend/README.md#資料庫設計)。

## 前端架構

Vue 3 + TypeScript + Vite，搭配 Element Plus，採用先依技術分層、層內再依功能分的目錄結構。

- **環境設定**：使用 Vite env，依 mode 載入各環境的設定，並與後端 Spring Profile 對應
- **API 型別自動產生**：由後端 OpenAPI 產生型別，只依賴 HTTP 介面，不依賴後端的程式命名
- **新增 / 編輯文章以 Dialog 呈現**，列表狀態同步至網址

目錄結構、路由、頁面設計、API 串接、測試策略詳見 [frontend/README.md](frontend/README.md)。

## 本地執行方式

### 事前準備

| 工具 | 用途 |
|---|---|
| Podman + podman-compose（或 Docker + Docker Compose） | 完整模式：以容器啟動全部服務 |
| JDK 21 | 開發模式：本機執行後端 |
| Node.js 26 | 開發模式：本機執行前端 |

> 完整模式只需要容器工具，不需安裝 JDK 與 Node.js。以下指令以 Podman 為例，使用 Docker 時將 `podman compose` 替換為 `docker compose` 即可。

### 環境變數

根目錄的 `.env` 已包含本機使用的預設值，**clone 後可直接啟動，不需另外設定**。

| 變數 | 說明 |
|---|---|
| `APP_ENV` | 執行環境（`dev` / `sit` / `prod`），同時決定後端 Spring Profile 與前端打包模式 |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | 資料庫名稱、帳號、密碼 |
| `JWT_SECRET` | JWT 簽章金鑰，至少 32 bytes；`prod` 不可使用 `.env` 的預設值 |

- `APP_ENV` 由 `dev` / `sit` 改為 `prod` 時，須使用全新的資料庫（先執行 `podman compose down -v`，資料會一併刪除）：資料庫已含測試資料時，`prod` 會啟動失敗
- 修改 `POSTGRES_PASSWORD` 後，以開發模式啟動後端時須以環境變數 `SPRING_DATASOURCE_PASSWORD` 帶入相同的密碼；資料庫已建立時，密碼不會隨 `.env` 變更，須先執行 `podman compose down -v`（資料會一併刪除）
- **部署至其他環境時不可使用預設的密碼與金鑰**：另建 `.env.<環境>`（如 `.env.prod`，不進版控），啟動時指定該檔案

  ```sh
  podman compose --env-file .env.prod up --build -d
  ```

- 未設定必要變數時，Compose 會直接報錯並停止

### 完整模式（一次啟動全部服務）

```sh
podman compose up --build -d
```

| 服務 | 網址 |
|---|---|
| 前端 | http://localhost:8080 |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| PostgreSQL | `127.0.0.1:5432` |

- 啟動順序：db 健康檢查通過後啟動 backend，backend 健康檢查通過後再啟動 frontend
- 停止：`podman compose down`；連同資料一併刪除：`podman compose down -v`
- 修改程式碼後重新建置：`podman compose up --build -d --force-recreate`（podman-compose 重新建置映像檔後，需加上 `--force-recreate` 才會以新映像檔重建容器）

### 開發模式（前後端在本機執行）

```sh
# 1. 只啟動資料庫
podman compose up -d db

# 2. 啟動後端（local profile，http://localhost:8081）
cd backend
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 3. 另開終端機，啟動前端（http://localhost:9080）
cd frontend
npm ci
npm run dev
```

- 以 IntelliJ 啟動後端時，於 Run Configuration 設定 `Active profiles: local`（或 VM options `-Dspring.profiles.active=local`），JDK 選擇 21
- `JAVA_HOME=$(/usr/libexec/java_home -v 21)` 為 macOS 寫法；其他系統請將 `JAVA_HOME` 指向 JDK 21，Windows 使用 `mvnw.cmd`

### 正式環境（HTTPS）

`APP_ENV=prod` 時**必須透過 HTTPS 使用**：Compose 中的 nginx 只提供 HTTP，前面需有負責 HTTPS 的反向代理或負載平衡器。

- 登入的密碼與 Token 由 HTTPS 加密傳輸，前端不另外加密密碼
- Refresh Token 的 cookie 在 `prod` 設為 `Secure`，瀏覽器不會在 HTTP 連線保存，Access Token 過期後無法自動換發

## API 文件

- **API 規格：[API.md](API.md)** — 前後端共同遵守的約定，包含所有 API 的請求與回應格式、欄位驗證規則、錯誤代碼。API 有任何變更時，先更新此文件再修改程式碼。
- **Swagger UI**：`http://localhost:8081/swagger-ui.html`（僅 `local` / `dev` / `sit` 開啟）

## 測試帳號

| Email | 密碼 | 顯示名稱 | 角色 | 可編輯、刪除的文章 |
|---|---|---|---|---|
| `admin@example.com` | `admin` | Admin | `ADMIN` | 所有文章 |
| `user1@example.com` | `user1` | 小明 | `USER` | 自己的文章（範例 8 篇） |
| `user2@example.com` | `user2` | 小華 | `USER` | 自己的文章（範例 7 篇） |

- 所有帳號都可以檢視全部文章與新增文章
- 僅於 `local` / `dev` / `sit` 載入；`prod` 不載入測試資料，啟動後沒有可登入的帳號

## 補充說明

### 困難點與解決方式

- **多人同時操作同一篇文章**：只用版本號時，編輯與刪除同時發生可能出現死結。改為編輯與刪除前先鎖定文章，依序執行；版本號則處理開啟編輯畫面一段時間後才儲存的衝突，提示使用者載入最新內容，或返回複製目前的輸入。
- **自動換發 Token 的同步問題**：多個請求、多個分頁同時過期時，容易重複換發，或被誤判為 Token 外洩而登出。前端讓同時過期的請求共用一次換發，後端允許舊的 Refresh Token 在 10 秒內再次使用，前端的逾時與重試也配合此時間。
- **日期篩選的時差**：資料庫以 UTC 儲存，使用者選的是當地日期，直接比對會差到一天。API 同時接收日期與時區，由後端換算為 UTC 範圍後查詢，並涵蓋日光節約時間。
- **Spring Boot 4 的改版**：自動設定拆分為多個模組，許多 3.x 的寫法不能直接使用，例如只加入 `flyway-core` 時不會執行 migration。逐一確認新的 starter 與套件路徑，整理於 [backend/README.md](backend/README.md#spring-boot-4-注意事項)。

### 額外功能

以下為題目要求以外的功能：

| 類別 | 功能 |
|---|---|
| 登入 | Refresh Token 自動換發、登出使伺服器端的登入失效、多個分頁同步登入狀態 |
| 文章 | 依狀態與日期篩選、調整每頁筆數、檢視文章、多人編輯的衝突提示、放棄修改前確認 |
| 標籤 | 輸入時提示既有標籤，不分大小寫 |
| 權限 | 角色區分：`ADMIN` 可編輯、刪除所有文章，`USER` 只能操作自己的文章 |
| 使用體驗 | 篩選條件同步至網址、全域 loading、支援手機版面 |
| 維運 | 請求追蹤碼、健康檢查、多環境設定、CSP |
| API 文件 | Swagger UI，前端型別由 OpenAPI 自動產生 |

### 取捨說明

- **標題搜尋未建立專用索引**：標題搜尋使用 `ILIKE '%keyword%'`，前後都有萬用字元時一般 B-tree 索引無法使用，資料量大時會掃描全表。可考慮的方案：
  - `pg_trgm` 三字元索引：英文效果佳，但中文關鍵字少於 3 個字時無法使用索引
  - 全文檢索搭配中文斷詞（如 zhparser）或 Elasticsearch
  
  目前資料量小，PostgreSQL 也會選擇直接掃描全表，因此暫不建立。
- **前端開發套件的 moderate 安全性警告**：`npm audit` 有 5 項 moderate 等級的警告，皆來自僅於開發與測試使用的套件（`@vue/test-utils` 的相依套件），不會打包進正式程式碼；唯一的修正方式是降版 `@vue/test-utils`，因此暫不處理。正式相依套件（`npm audit --omit=dev`）為 0 項。
- **Token 的存放位置**：localStorage 可被 JavaScript 讀取，網頁若遭植入惡意程式（XSS），其中的 Token 可能外洩；cookie 則需防範其他網站冒用（CSRF）。本專案依效期分開存放：
  - Access Token 放在 localStorage：效期只有 30 分鐘，實作單純，重新整理後仍保持登入；由 `Authorization` header 傳送，文章 API 不受 CSRF 影響
  - Refresh Token 放在 `HttpOnly` cookie：效期較長，不讓 JavaScript 讀取；以 `SameSite=Strict` 防範 CSRF，並以 `Path` 限制只傳送至認證 API
  - 另以 CSP 限制只能載入與連線至本站資源，降低 XSS 的風險
- **登出或刪除使用者後，既有的 Access Token 在過期前仍有效**：驗證 Access Token 時不查詢資料庫，影響時間最長 30 分鐘；Refresh Token 則立即失效，無法再換發。若需立即撤銷，可加入 Token 黑名單（如 Redis）。
- **Refresh Token 使用後 10 秒內仍可再次使用**：讓多個分頁同時換發、或換發的回應遺失時不會被登出；代價是 Token 若在這 10 秒內被盜用，無法偵測。
- **登出時無法連線至伺服器**：仍會清除瀏覽器的登入狀態並回到登入頁，但 cookie 無法由 JavaScript 清除，伺服器端的登入會保留至期滿。

### 未來可擴充

- **選單 API**：側邊選單目前定義於前端；未來可由後端依使用者權限提供
- **閒置登出**：目前登入後 9 小時內不需重新登入；未來可在閒置超過一段時間後自動登出
- **登入嘗試次數限制**：目前不限制登入失敗次數，僅於 log 記錄失敗的來源 IP；未來可在連續失敗達上限時暫時鎖定帳號或限制來源 IP
- **列表排序**：目前固定依建立時間由新到舊；未來可開放依標題、更新時間等欄位排序
- **標籤管理**：標籤顯示第一次建立時的寫法，目前無法修改名稱；未來可加入修改、合併標籤的功能
- **E2E 測試**：目前後端以整合測試涵蓋完整流程；未來可加入 Playwright 驗證瀏覽器端的完整操作
