# Blog Admin System — API 規格

> **本文件是前後端共同遵守的 API 約定。**
> 後端的 DTO、驗證規則、錯誤代碼，以及前端的型別、yup 驗證規則、錯誤處理，都必須與本文件一致。
> API 有任何變更時，**先更新本文件**，再修改前後端程式碼。
>
> 執行中的系統可於 Swagger UI 查看實際規格：`http://localhost:8081/swagger-ui.html`（僅 `local` / `dev` / `sit` 開啟）。

---

## 目錄

- [共通規則](#共通規則)
- [API 清單](#api-清單)
- [認證](#認證)
  - [Token 規則](#token-規則)
  - [POST /auth/login — 登入](#post-authlogin--登入)
  - [POST /auth/refresh — 換發 Token](#post-authrefresh--換發-token)
  - [POST /auth/logout — 登出](#post-authlogout--登出)
- [文章](#文章)
  - [GET /articles — 文章列表](#get-articles--文章列表)
  - [GET /articles/{id} — 文章詳細資料](#get-articlesid--文章詳細資料)
  - [POST /articles — 新增文章](#post-articles--新增文章)
  - [PUT /articles/{id} — 編輯文章](#put-articlesid--編輯文章)
  - [DELETE /articles/{id} — 刪除文章](#delete-articlesid--刪除文章)
- [標籤](#標籤)
  - [GET /tags — 既有標籤](#get-tags--既有標籤)
- [欄位驗證規則](#欄位驗證規則)
- [錯誤格式](#錯誤格式)
- [錯誤代碼](#錯誤代碼)

---

## 共通規則

| 項目 | 規則 |
|---|---|
| Base Path | `/api/v1` |
| 資源命名 | 名詞複數，如 `/articles`、`/tags` |
| 格式 | `Content-Type: application/json`，欄位名稱使用 camelCase |
| 時間 | ISO-8601 UTC 格式，如 `"2026-12-10T05:30:00Z"`；由前端轉為使用者當地時間顯示 |
| 列舉值 | 大寫字串，如 `"DRAFT"`、`"PUBLISHED"` |
| 認證 | 除登入、換發與登出外，所有 API 必須帶 `Authorization: Bearer <accessToken>` |
| 錯誤 | 一律使用 [ProblemDetail（RFC 9457）](#錯誤格式) 格式 |
| 錯誤訊息語系 | 繁體中文，前端可直接顯示 |
| 追蹤碼 | 所有回應（含成功）皆帶 `X-Trace-Id` header；後端 log 每一行記錄相同的值 |

### 共用物件

**AuthorSummary**

| 欄位 | 型別 | 說明 |
|---|---|---|
| `id` | number | 使用者 ID |
| `displayName` | string | 顯示名稱 |

**PageResponse\<T\>**

| 欄位 | 型別 | 說明 |
|---|---|---|
| `items` | T[] | 當頁資料 |
| `page` | number | 目前頁碼（**從 1 開始**） |
| `size` | number | 每頁筆數 |
| `totalElements` | number | 總筆數 |
| `totalPages` | number | 總頁數 |

---

## API 清單

| 方法 | 路徑 | operationId | 說明 | 認證 | 成功狀態碼 |
|---|---|---|---|---|---|
| POST | `/auth/login` | `login` | 登入 | 否 | 200 |
| POST | `/auth/refresh` | `refreshToken` | 換發 Token | Refresh Token cookie | 200 |
| POST | `/auth/logout` | `logout` | 登出 | 否 | 204 |
| GET | `/articles` | `searchArticles` | 文章列表（搜尋、分頁） | 是 | 200 |
| GET | `/articles/{id}` | `getArticle` | 文章詳細資料 | 是 | 200 |
| POST | `/articles` | `createArticle` | 新增文章 | 是 | 201 |
| PUT | `/articles/{id}` | `updateArticle` | 編輯文章 | 是 | 200 |
| DELETE | `/articles/{id}` | `deleteArticle` | 刪除文章 | 是 | 204 |
| GET | `/tags` | `searchTags` | 既有標籤（輸入建議） | 是 | 200 |

- **不需要「取得目前使用者」API**：登入回應已包含使用者資料，由前端保存於 localStorage

---

## 認證

### Token 規則

| | Access Token | Refresh Token |
|---|---|---|
| 用途 | 呼叫 API | 換發新的 Access Token |
| 格式 | JWT | 隨機字串 |
| 有效時間 | 30 分鐘 | **從登入起算 9 小時**，換發時不延長 |
| 傳遞方式 | `Authorization` header | `refresh_token` cookie，由瀏覽器自動帶上 |
| 伺服器端 | 不保存，只驗證簽章與有效時間 | 保存雜湊值，可撤銷 |

**Refresh Token cookie 的屬性**

| 屬性 | 值 | 說明 |
|---|---|---|
| `HttpOnly` | 開啟 | JavaScript 無法讀取 |
| `SameSite` | `Strict` | 其他網站發出的請求不會帶上 |
| `Path` | `/api/v1/auth` | 只有認證相關的 API 會收到 |
| `Max-Age` | 剩餘有效秒數 | 登入時為 `32400`（9 小時） |
| `Secure` | 僅 `prod` 開啟 | 只透過 HTTPS 傳送 |

- 登入、換發與登出一律忽略 `Authorization` header，Access Token 過期時仍可換發與登出
- 同一帳號可同時在多個瀏覽器登入，各自獨立
- 前端收到 `TOKEN_EXPIRED` 時呼叫 `/auth/refresh`，成功後重送原本的請求；每個請求最多重送一次

### POST /auth/login — 登入

**Request Body**

| 欄位 | 型別 | 必填 | 說明 |
|---|---|---|---|
| `email` | string | ✅ | 登入帳號 |
| `password` | string | ✅ | 密碼 |

```json
{
  "email": "alice@example.com",
  "password": "P@ssw0rd"
}
```

**Response `200 OK`**

| 欄位 | 型別 | 說明 |
|---|---|---|
| `accessToken` | string | JWT |
| `tokenType` | string | 固定為 `"Bearer"` |
| `expiresIn` | number | Token 有效秒數（30 分鐘 = `1800`） |
| `user.id` | number | 使用者 ID |
| `user.email` | string | Email |
| `user.displayName` | string | 顯示名稱 |
| `user.role` | string | 角色：`ADMIN`（可編輯、刪除所有文章）/ `USER`（只能編輯、刪除自己的文章） |

```json
{
  "accessToken": "eyJhbGciOi...",
  "tokenType": "Bearer",
  "expiresIn": 1800,
  "user": {
    "id": 1,
    "email": "alice@example.com",
    "displayName": "Alice",
    "role": "USER"
  }
}
```

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 欄位驗證失敗 |
| 401 | `INVALID_CREDENTIALS` | 帳號或密碼錯誤（不區分帳號不存在或密碼錯誤） |

- 成功時以 `Set-Cookie` 寫入 Refresh Token，不包含在 Response Body
- 瀏覽器已有 Refresh Token cookie 時，登入成功後原本那次登入的所有 Refresh Token 立即失效

### POST /auth/refresh — 換發 Token

沒有 Request Body，由 cookie 帶入 Refresh Token。

**Response `200 OK`** — 格式與[登入](#post-authlogin--登入)相同

- 每次換發都會以 `Set-Cookie` 寫入新的 Refresh Token，舊的隨即作廢
- 舊的 Refresh Token 在作廢後 **10 秒內**仍可換發，供多個分頁同時換發時使用
- 作廢超過 10 秒後再次使用時視為外洩，該次登入的所有 Refresh Token 立即失效

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 401 | `REFRESH_TOKEN_INVALID` | 沒有 cookie，或 Refresh Token 不存在、已過期、已失效、重複使用，或使用者已刪除 |

- 回傳此錯誤時不變更 cookie，前端導回登入頁，重新登入後會寫入新的 cookie

### POST /auth/logout — 登出

沒有 Request Body，由 cookie 帶入 Refresh Token。

**Response `204 No Content`**

- 該次登入的所有 Refresh Token 立即失效，並清除 cookie；不影響其他瀏覽器的登入
- 沒有 cookie 或 Refresh Token 已失效時同樣回傳 204
- 已發出的 Access Token 在過期前仍有效（最長 30 分鐘），前端須於登出時清除

---

## 文章

### GET /articles — 文章列表

**Query Parameters**

| 參數 | 型別 | 預設 | 規則 |
|---|---|---|---|
| `keyword` | string | 空 | 去除頭尾空白，最多 100 字；空字串視為不篩選；依標題模糊搜尋，不分大小寫；`%`、`_` 視為一般文字 |
| `status` | string | 空 | `DRAFT` / `PUBLISHED`；空值不篩選 |
| `createdFrom` | string | 空 | 建立日期的起始日（含），`YYYY-MM-DD`；空值不限制 |
| `createdTo` | string | 空 | 建立日期的結束日（含），`YYYY-MM-DD`；空值不限制 |
| `timeZone` | string | `UTC` | 建立日期所屬的時區，IANA 時區名稱，如 `Asia/Taipei` |
| `page` | number | `1` | 1 ~ 1,000,000 |
| `size` | number | `10` | 1 ~ 100 |

- 多個條件同時符合才會列出
- **建立日期依 `timeZone` 換算**：前端傳入使用者的時區，後端換算為 UTC 後查詢。如 `createdFrom=2026-12-10&createdTo=2026-12-10&timeZone=Asia/Taipei` 查詢台灣時間 12/10 整天，即 UTC 12/09 16:00 至 12/10 16:00
- **排序固定**：`createDatetime` 由新到舊；時間相同時依 `id` 由大到小，確保換頁時順序穩定
- 列出所有使用者的文章（含草稿）

**Response `200 OK`** — `PageResponse<ArticleListItem>`

**ArticleListItem**

| 欄位 | 型別 | 說明 |
|---|---|---|
| `id` | number | 文章 ID |
| `title` | string | 標題 |
| `status` | string | `DRAFT` / `PUBLISHED` |
| `author` | AuthorSummary | 作者 |
| `createDatetime` | string | 建立時間 |

```json
{
  "items": [
    {
      "id": 12,
      "title": "Vue 3 Composition API 入門",
      "status": "PUBLISHED",
      "author": { "id": 1, "displayName": "Alice" },
      "createDatetime": "2026-12-10T05:30:00Z"
    }
  ],
  "page": 1,
  "size": 10,
  "totalElements": 18,
  "totalPages": 2
}
```

- 列表**不回傳內容與標籤**：減少回應大小，並避免查詢標籤造成 N+1 問題
- 前端只在目前登入者為作者本人或 `ADMIN` 時，顯示編輯、刪除按鈕；後端仍會再次檢查權限

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 參數不合法（如 `size` 超過 100） |

---

### GET /articles/{id} — 文章詳細資料

**Response `200 OK`** — `ArticleDetail`

| 欄位 | 型別 | 說明 |
|---|---|---|
| `id` | number | 文章 ID |
| `title` | string | 標題 |
| `content` | string | 內容 |
| `status` | string | `DRAFT` / `PUBLISHED` |
| `tags` | string[] | 標籤名稱，依名稱排序 |
| `author` | AuthorSummary | 作者 |
| `version` | number | 樂觀鎖版本號，編輯時需帶回 |
| `createDatetime` | string | 建立時間 |
| `updateDatetime` | string | 最後異動時間 |

```json
{
  "id": 12,
  "title": "Vue 3 Composition API 入門",
  "content": "……",
  "status": "PUBLISHED",
  "tags": ["frontend", "vue"],
  "author": { "id": 1, "displayName": "Alice" },
  "version": 3,
  "createDatetime": "2026-12-10T05:30:00Z",
  "updateDatetime": "2026-12-11T02:10:00Z"
}
```

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 404 | `ARTICLE_NOT_FOUND` | 文章不存在 |

---

### POST /articles — 新增文章

**Request Body**

| 欄位 | 型別 | 必填 | 說明 |
|---|---|---|---|
| `title` | string | ✅ | 標題 |
| `content` | string | ✅ | 內容 |
| `tags` | string[] | | 標籤名稱，可省略或傳空陣列 |
| `status` | string | ✅ | `DRAFT` / `PUBLISHED` |

```json
{
  "title": "Vue 3 Composition API 入門",
  "content": "……",
  "tags": ["vue", "Frontend"],
  "status": "DRAFT"
}
```

- **作者由後端從 Token 取得**，請求中沒有作者欄位
- **標籤以名稱傳送**：後端去除頭尾空白、不分大小寫去除重複；已存在的標籤直接使用（保留第一次建立時的大小寫），不存在的自動建立

**Response `201 Created`**

- Header：`Location: /api/v1/articles/{id}`
- Body：`ArticleDetail`

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 欄位驗證失敗 |

---

### PUT /articles/{id} — 編輯文章

**Request Body**

| 欄位 | 型別 | 必填 | 說明 |
|---|---|---|---|
| `title` | string | ✅ | 標題 |
| `content` | string | ✅ | 內容 |
| `tags` | string[] | | 標籤名稱 |
| `status` | string | ✅ | `DRAFT` / `PUBLISHED` |
| `version` | number | ✅ | 取得文章時的 `version` |

```json
{
  "title": "Vue 3 Composition API 入門（修訂）",
  "content": "……",
  "tags": ["vue"],
  "status": "PUBLISHED",
  "version": 3
}
```

- **整筆取代**：標籤以本次傳送的清單為準，未傳送的標籤會被移除
- 只有作者本人或 `ADMIN` 可以編輯；由 `ADMIN` 編輯時，作者不變

**Response `200 OK`** — `ArticleDetail`（`version` 為更新後的新版本號）

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 欄位驗證失敗 |
| 403 | `ARTICLE_FORBIDDEN` | 不是作者本人，也不是 `ADMIN` |
| 404 | `ARTICLE_NOT_FOUND` | 文章不存在 |
| 409 | `ARTICLE_VERSION_CONFLICT` | `version` 與目前版本不同，文章已被其他人修改 |

---

### DELETE /articles/{id} — 刪除文章

- 只有作者本人或 `ADMIN` 可以刪除
- 不檢查 `version`：刪除是使用者確認後的明確操作，即使內容剛被修改，刪除的結果也相同

**Response `204 No Content`**

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 403 | `ARTICLE_FORBIDDEN` | 不是作者本人，也不是 `ADMIN` |
| 404 | `ARTICLE_NOT_FOUND` | 文章不存在 |

---

## 標籤

### GET /tags — 既有標籤

供前端輸入標籤時提示既有標籤。

**Query Parameters**

| 參數 | 型別 | 預設 | 規則 |
|---|---|---|---|
| `keyword` | string | 空 | 去除頭尾空白；名稱包含關鍵字，不分大小寫；空字串回傳全部（受 `limit` 限制） |
| `limit` | number | `10` | 1 ~ 50 |

**Response `200 OK`** — `TagItem[]`，依名稱排序

| 欄位 | 型別 | 說明 |
|---|---|---|
| `id` | number | 標籤 ID |
| `name` | string | 標籤名稱 |

```json
[
  { "id": 3, "name": "vue" },
  { "id": 8, "name": "vuex" }
]
```

**錯誤**

| 狀態碼 | code | 情境 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 參數不合法 |

---

## 欄位驗證規則

**前端 yup 驗證規則與後端 Bean Validation 必須與下表一致。**

| 欄位 | 規則 | 錯誤訊息範例 |
|---|---|---|
| `email` | 必填、Email 格式、最多 255 字 | 「請輸入 Email」、「Email 格式不正確」 |
| `password` | 必填 | 「請輸入密碼」 |
| `title` | 必填、去除頭尾空白後不可為空、最多 100 字 | 「請輸入標題」、「標題不可超過 100 字」 |
| `content` | 必填、去除頭尾空白後不可為空、最多 10,000 字 | 「請輸入內容」、「內容不可超過 10,000 字」 |
| `tags` | 選填、最多 10 個 | 「標籤最多 10 個」 |
| `tags[n]` | 去除頭尾空白後 1 ~ 50 字 | 「標籤不可為空」、「標籤不可超過 50 字」 |
| `status` | 必填，只能是 `DRAFT` 或 `PUBLISHED` | 「請選擇發佈狀態」 |
| `version` | 編輯時必填 | 「缺少版本資訊」 |

---

## 錯誤格式

所有錯誤回應皆使用 ProblemDetail（RFC 9457），`Content-Type: application/problem+json`。

| 欄位 | 來源 | 說明 |
|---|---|---|
| `type` | RFC 9457 | 錯誤類型 URI，固定為 `"about:blank"` |
| `title` | RFC 9457 | HTTP 狀態的簡短描述 |
| `status` | RFC 9457 | HTTP 狀態碼 |
| `detail` | RFC 9457 | 錯誤說明（繁體中文） |
| `instance` | RFC 9457 | 發生錯誤的請求路徑 |
| `code` | 擴充 | [錯誤代碼](#錯誤代碼)，前端依此判斷處理方式 |
| `errors` | 擴充 | 欄位驗證錯誤清單，僅 `VALIDATION_FAILED` 時出現 |
| `traceId` | 擴充 | 追蹤碼，僅 500 錯誤時出現於 body；值與 `X-Trace-Id` header 相同 |

**欄位驗證失敗（400）**

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "輸入資料驗證失敗",
  "instance": "/api/v1/articles",
  "code": "VALIDATION_FAILED",
  "errors": [
    { "field": "title", "message": "請輸入標題" },
    { "field": "tags[2]", "message": "標籤不可超過 50 字" }
  ]
}
```

**未預期錯誤（500）**

```json
{
  "type": "about:blank",
  "title": "Internal Server Error",
  "status": 500,
  "detail": "系統發生錯誤，請稍後再試",
  "instance": "/api/v1/articles/12",
  "code": "INTERNAL_ERROR",
  "traceId": "4f9c2a7e1b3d4c8a"
}
```

- 不回傳任何內部錯誤細節（如 stack trace、SQL 錯誤）
- Spring Security 在進入 Controller 前攔截的 401 / 403 也使用相同格式

---

## 錯誤代碼

| code | 狀態碼 | 情境 | 前端處理 |
|---|---|---|---|
| `VALIDATION_FAILED` | 400 | 欄位驗證失敗、參數型別錯誤 | 將 `errors` 顯示於對應欄位 |
| `MALFORMED_REQUEST` | 400 | 請求無法解析（JSON 格式錯誤、列舉值不正確、不支援的 Content-Type 等） | 顯示通用錯誤提示 |
| `INVALID_CREDENTIALS` | 401 | 帳號或密碼錯誤 | 登入頁顯示「帳號或密碼錯誤」 |
| `UNAUTHENTICATED` | 401 | 未帶 Token 或 Token 無效 | 清除登入狀態，導回登入頁 |
| `TOKEN_EXPIRED` | 401 | Access Token 已過期 | 呼叫 `/auth/refresh` 後重送請求 |
| `REFRESH_TOKEN_INVALID` | 401 | Refresh Token 無效或已過期 | 清除登入狀態，導回登入頁並提示「登入已逾時，請重新登入」 |
| `FORBIDDEN` | 403 | 沒有權限執行此操作 | 提示「沒有權限執行此操作」 |
| `ARTICLE_FORBIDDEN` | 403 | 不是作者本人，也不是 `ADMIN` | 提示「沒有權限操作此文章」 |
| `ARTICLE_NOT_FOUND` | 404 | 文章不存在 | 提示「文章不存在或已被刪除」，並重新查詢列表 |
| `RESOURCE_NOT_FOUND` | 404 | API 路徑不存在 | 顯示通用錯誤提示 |
| `METHOD_NOT_ALLOWED` | 405 | 不支援的 HTTP 方法 | 顯示通用錯誤提示 |
| `ARTICLE_VERSION_CONFLICT` | 409 | 文章已被其他人修改 | 提示並讓使用者選擇重新載入 |
| `INTERNAL_ERROR` | 500 | 未預期錯誤 | 顯示通用錯誤訊息與 `traceId` |
