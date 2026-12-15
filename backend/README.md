# Blog Admin System — Backend

Blog Admin System 的後端服務，提供登入驗證與文章管理的 RESTful API。

> 系統整體架構與上層設計理念請見[根目錄 README](../README.md)。
>
> **開發時必須遵循 [API.md](../API.md)**：DTO 欄位、驗證規則、錯誤代碼皆以該文件為準；API 有變更時先更新 API.md 再修改程式碼。

---

## 技術選型

| 項目 | 技術 | 版本 |
|---|---|---|
| 語言 | Java | 21 |
| 框架 | Spring Boot | 4.1.3 |
| 建置工具 | Maven（Maven Wrapper） | 3.9.16 |
| 資料存取 | Spring Data JPA（Hibernate） | Hibernate 7.4 |
| 資料庫 | PostgreSQL | 18 |
| Schema Migration | Flyway | 12.4 |
| 安全 | Spring Security + JWT（OAuth2 Resource Server） | Spring Security 7.1 |
| JSON | Jackson | 3.1 |
| API 文件 | springdoc-openapi（Swagger UI） | 3.2.0 |
| 物件轉換 | MapStruct | 1.6.3 |
| 樣板程式碼 | Lombok | 1.18.48 |
| 測試 | JUnit、Mockito、AssertJ、Testcontainers、JaCoCo | JUnit 6.0、Testcontainers 2.0、JaCoCo 0.8.16 |

> 除 springdoc、MapStruct、JaCoCo 外，版本皆由 Spring Boot 管理。

### Spring Boot 4 注意事項

Spring Boot 4 將自動設定拆分為多個模組，與 3.x 的常見寫法有以下差異：

- Web 使用 `spring-boot-starter-webmvc`（取代 `spring-boot-starter-web`）
- Flyway 需使用 `spring-boot-starter-flyway`，只加入 `flyway-core` 啟動時**不會**執行 migration
- `@WebMvcTest`、`@DataJpaTest` 等切片測試移至獨立的 `-test` starter（如 `spring-boot-starter-webmvc-test`、`spring-boot-starter-data-jpa-test`），套件路徑也隨之改變
- `@EntityScan` 移至 `org.springframework.boot.persistence.autoconfigure`
- 測試中模擬 Bean 使用 `@MockitoBean`（`@MockBean` 已移除）
- JSON 預設使用 Jackson 3（套件名稱為 `tools.jackson`）

---

## 專案結構

```
backend/
├── src/
│   ├── main/
│   │   ├── java/com/neutec/blog/admin/      Java 程式碼（套件結構見下方）
│   │   └── resources/
│   │       ├── application.yml              共用設定
│   │       ├── application-local.yml        本機開發（server.port: 8081）
│   │       ├── application-dev.yml
│   │       ├── application-sit.yml
│   │       ├── application-prod.yml
│   │       └── db/
│   │           ├── migration/               資料表結構（所有環境）
│   │           └── seed/                    測試資料（local / dev / sit）
│   └── test/
│       ├── java/com/neutec/blog/admin/      測試，套件結構對應 main
│       └── resources/
│           └── application-test.yml
├── .mvn/wrapper/                            Maven Wrapper 設定
├── mvnw / mvnw.cmd                          Maven Wrapper（macOS、Linux / Windows），不需另外安裝 Maven
├── pom.xml
├── .dockerignore
└── Dockerfile
```

### 套件結構

採用**先依技術分層、層內再依功能分**的結構。

```
com.neutec.blog.admin
├── app/
│   └── BlogAdminApplication.java   啟動類別
├── controller/
│   ├── auth/        AuthController
│   ├── article/     ArticleController
│   └── tag/         TagController（提供既有標籤清單，供前端輸入時選擇）
├── service/
│   ├── auth/        IAuthService、AuthServiceImpl、IRefreshTokenService、RefreshTokenServiceImpl
│   ├── article/     IArticleService、ArticleServiceImpl
│   └── tag/         ITagService、TagServiceImpl
├── repository/
│   ├── ContainsSpecification   （共用的模糊搜尋條件）
│   ├── auth/        IRefreshTokenRepository
│   ├── user/        IUserRepository
│   ├── article/     IArticleRepository、ArticleSpecifications（查詢條件）
│   └── tag/         ITagRepository
├── entity/
│   ├── BaseEntity   （共用的 id 與稽核欄位）
│   ├── auth/        RefreshToken
│   ├── user/        User
│   ├── article/     Article
│   └── tag/         Tag
├── dto/
│   ├── common/      PageResponseDto
│   ├── auth/        LoginRequestDto、LoginResponseDto、LoginUserDto、AuthResultDto、RefreshTokenDto
│   ├── article/     ArticleCreateRequestDto、ArticleUpdateRequestDto、ArticleSearchRequestDto、
│   │                ArticleListItemDto、ArticleDetailDto、AuthorSummaryDto
│   └── tag/         TagSearchRequestDto、TagItemDto
├── mapper/
│   ├── user/        IUserMapper
│   ├── article/     IArticleMapper
│   └── tag/         ITagMapper
├── exception/       GlobalExceptionHandler、BusinessException、FieldErrorItem
├── security/        SecurityConfig、SecurityErrorHandler（401 / 403 回應）、SecurityAuditorAware、
│                    JwtTokenService（簽發 Token）、JwtExpiryValidator（檢查過期）、
│                    RefreshTokenCookie（產生 Refresh Token 的 cookie）
├── filter/          TraceIdFilter（請求追蹤碼）
├── enums/           ErrorCode（錯誤代碼）、ArticleStatus（文章狀態）、UserRole（使用者角色）
├── annotation/      CurrentUserId（注入目前登入者的 ID）
├── util/            TextUtils（文字處理）、ValidationUtils（資料驗證的共用處理）
└── config/          JpaConfig、OpenApiConfig、JwtProperties、RefreshTokenProperties、ProdJwtSecretCheck
```

- `exception`、`security`、`filter`、`enums`、`annotation`、`util`、`config` 為所有功能共用，不再依功能細分

### 啟動類別放在 `app/` 的配套設定

Spring Boot 預設只掃描**啟動類別所在的套件及其子套件**。啟動類別放在 `com.neutec.blog.admin.app` 後，`controller`、`service` 等是它的「兄弟」套件而非子套件，因此需明確指定掃描範圍：

```java
@SpringBootApplication(scanBasePackages = "com.neutec.blog.admin")
@ConfigurationPropertiesScan(basePackages = "com.neutec.blog.admin.config")
public class BlogAdminApplication { ... }

@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackages = "com.neutec.blog.admin.repository")
@EntityScan(basePackages = "com.neutec.blog.admin.entity")
@EnableJpaAuditing(...)
public class JpaConfig { ... }
```

- **JPA 相關的掃描與 Auditing 放在獨立的 `config/JpaConfig`，不放在啟動類別上**：切片測試會載入啟動類別上的所有註解，若 `@EnableJpaRepositories` 寫在啟動類別上，`@WebMvcTest` 也會嘗試建立 JPA 元件而失敗；獨立的 `@Configuration` 類別則會被切片測試自動排除

測試同樣受影響：`@WebMvcTest`、`@DataJpaTest` 等切片測試會從測試類別所在的套件**往上層**尋找啟動類別，找不到 `app` 底下的 `BlogAdminApplication`，因此切片測試需以 `@ContextConfiguration(classes = BlogAdminApplication.class)` 明確指定。

- **JPA 切片測試（`@DataJpaTest`）需另外 `@Import({JpaConfig.class, SecurityAuditorAware.class})`**：切片測試會排除掃描到的 `@Configuration` 與 `@Component` 類別；缺少 `JpaConfig` 時找不到 Repository 與 Entity，缺少 `SecurityAuditorAware` 時無法取得稽核使用者（稽核欄位為 NOT NULL，寫入會失敗）

---

## 分層職責

| 層 | 負責 | 不做 |
|---|---|---|
| Controller | 接收請求、`@Valid` 驗證、呼叫 Service、回傳 DTO | 不寫商業邏輯，不直接接觸 Entity |
| Service | 商業邏輯、`@Transactional`、權限檢查（是否為作者本人或 `ADMIN`） | 不處理 HTTP 相關細節 |
| Repository | 資料存取 | 不寫商業判斷 |
| Mapper | Entity 與 DTO 之間的轉換 | — |

---

## 程式設計規範

- **Service 介面與實作分離**：每個 Service 定義 interface，實作類別以 `Impl` 結尾（如 `IArticleService` / `ArticleServiceImpl`）
- **命名規則**：所有 interface 以大寫 `I` 開頭（Service、Repository、Mapper）；`dto/` 下的類別以 `Dto` 結尾
- **物件轉換使用 MapStruct**：編譯時期產生轉換程式碼，避免手寫轉換的重複與遺漏；於 `pom.xml` 統一設定 `-Amapstruct.defaultComponentModel=spring`，產生的 Mapper 皆為 Spring Bean，各 Mapper 不需重複指定 `componentModel`
- **Entity 不覆寫 `equals` / `hashCode`**：使用 Java 預設的物件相等判斷
- **Lombok 使用原則**
  - Entity 只使用 `@Getter`、`@Setter`、`@NoArgsConstructor` 等，**不使用 `@Data`**，避免 `equals` / `hashCode` / `toString` 與 JPA 延遲載入、雙向關聯產生問題
  - DTO 使用 `@Value`，欄位建立後不可修改；需要處理輸入值（如去除空白、預設值）時自行撰寫建構子
  - 含有密碼、Token 等機密的欄位加上 `@ToString.Exclude`，避免寫入 log
  - 依賴注入使用建構子注入（`@RequiredArgsConstructor`）
- **查詢實作（Spring Data JPA）**
  - 簡單、固定條件的查詢使用**方法名稱查詢**，如 `findById`、`findByEmail`
  - 其餘查詢（尤其是條件可選、可組合的搜尋）一律使用 **Specification**，條件拆成可重用的小單元，空值條件自動忽略，方便未來擴充篩選條件
- **N+1 查詢**：依功能實際情況評估，遇到時再選擇合適的解法（如 `@EntityGraph`、fetch join、批次載入）
- **軟刪除不自動排除**：查詢 `users` 時必須**自行加上** `is_deleted = false` 條件（如 `IUserRepository.findActiveByEmail`），不使用 `@SQLRestriction` 等自動過濾機制
- **稽核欄位自動填寫**：使用 Spring Data JPA Auditing（`@CreatedBy`、`@CreatedDate`、`@LastModifiedBy`、`@LastModifiedDate`），由 `AuditorAware` 從 SecurityContext 取得目前登入的使用者 ID；無登入者時使用常數 `SYSTEM_USER_ID = 0`；已登入但無法取得數值 ID 時拋出例外，不會記為 SYSTEM
- **樂觀鎖**：`Article` 以 `@Version` 控制版本，更新時版本不符則回傳 409
- **API 文件命名**：每個 Controller 明確標註 `@Tag`，每支 API 明確指定 `@Operation(operationId = ...)`，API 名稱不隨 Java 類別或方法名稱變動，Swagger UI 也較易閱讀
  ```java
  @Tag(name = "Articles", description = "文章管理")
  @Operation(operationId = "searchArticles", summary = "查詢文章列表")
  ```
- **時間型別**：一律使用 `Instant` / `OffsetDateTime`，不使用 `LocalDateTime`；設定 `hibernate.jdbc.time_zone=UTC`，API 回傳 ISO-8601 格式（如 `2026-12-10T05:30:00Z`）

---

## 登入與驗證

- **JWT 使用 Spring Security 內建的 OAuth2 Resource Server**：Token 的解析與驗證由框架的 Filter 負責，只需自行實作簽發（`JwtTokenService`），減少自行撰寫安全相關程式碼的風險
- **演算法**：HS256；`sub` 為使用者 ID，`exp` 為簽發時間加上 `app.jwt.expiration`，不容許時間誤差
- **不使用 Session**：停用 Session、表單登入與 HTTP Basic；以 JWT 的簽章與有效時間驗證身分，不需查詢資料庫
- **CSRF**：停用 Spring Security 的 CSRF Token。Access Token 由 `Authorization` header 傳送，瀏覽器不會自動帶上；使用 cookie 的換發與登出 API 以 `SameSite=Strict` 防範
- **不需登入的路徑**：`POST /api/v1/auth/login`、`/refresh`、`/logout`、`GET /actuator/health`，以及 Swagger（僅 `springdoc.api-docs.enabled=true` 時）；其他路徑一律需要登入
- **登入、換發與登出 API 忽略請求帶來的 Access Token**：帶著過期的 Token 仍可使用
- **降低以回應時間探測帳號的風險**：帳號不存在時仍執行一次 BCrypt 比對
- **登入紀錄**：成功寫入 INFO log（使用者 ID 與來源 IP），失敗寫入 WARN log（來源 IP），不記錄 Email 與密碼；來源 IP 取自 nginx 設定的 `X-Forwarded-For`，nginx 以實際連線位址覆寫該 header，經由 nginx 的請求無法偽造來源 IP（直接連線至 backend 埠的請求不在此限，該埠僅供本機開發使用）。以 rootless Podman 執行時，埠轉發會遮住真實來源，記錄到的是容器的內部位址
- **角色**：`ADMIN` 可編輯、刪除所有文章，`USER` 只能操作自己的文章；在 Service 層依資料庫目前的角色判斷，不寫入 JWT，角色變更後立即生效
- **金鑰檢查**：`JWT_SECRET` 未設定或不足 32 bytes 時啟動失敗；`prod` 使用預設金鑰時也會啟動失敗
- **401 / 403 回應**：`SecurityErrorHandler` 將 Spring Security 的例外轉交 `GlobalExceptionHandler`，與其他錯誤使用相同格式

### Refresh Token

API 規則見 [API.md — Token 規則](../API.md#token-規則)，以下為實作方式：

- **產生與保存**：以 `SecureRandom` 產生 32 bytes 的隨機值，資料庫只保存 SHA-256 雜湊；隨機值長度足夠，無法以窮舉還原，不需使用 BCrypt
- **同一次登入共用 `session_id`**：每次換發新增一筆，並將舊的標記為已使用；登出或偵測到重複使用時刪除整組，不影響其他瀏覽器的登入
- **避免登出後仍留下有效的 Token**：換發與登出前先以悲觀鎖鎖定同一次登入的所有 Token，兩者同時發生時依序執行
- **換發為單一交易**：途中發生未預期的錯誤時全部還原，原本的 Token 仍可使用；偵測到重複使用時雖然拋出 `BusinessException`，刪除仍會生效（`noRollbackFor`）
- **換發時檢查使用者**：已刪除的使用者無法換發
- **過期資料**：使用者登入時一併刪除其已過期的 Token，不需另外排程
- **設定**：`app.refresh-token` 的 `expiration`（有效時間）、`reuse-grace`（使用後仍可再次換發的時間）、`cookie-secure`（是否只透過 HTTPS 傳送，`prod` 為開啟）；調整 `reuse-grace` 時須一併確認前端換發的逾時設定

---

## 文章與標籤

- **列表查詢**：以 `@EntityGraph` 一併取回作者，避免 N+1 查詢；不回傳內容與標籤
- **組合查詢條件**：標題、狀態、建立日期各為一個 Specification，沒有值的條件自動忽略
- **建立日期的時差**：API 接收年月日與時區，由後端換算為 UTC 範圍後查詢，並自動處理日光節約時間；起點為當天零點（含），終點為隔天零點（不含），不會遺漏當天最後一秒的資料
- **模糊搜尋**：關鍵字中的 `%`、`_` 會跳脫為一般文字，避免搜尋 `%` 時列出所有資料
- **編輯的檢查順序**：文章存在（404）→ 作者本人或 `ADMIN`（403）→ 版本相同（409）
- **編輯與刪除前先鎖定文章**：以悲觀鎖讓同一篇文章的編輯與刪除依序執行，避免同時進行時發生死結
- **樂觀鎖**：比對請求的 `version`，防止以舊內容覆蓋他人較新的修改；悲觀鎖只處理同時送出的請求，開啟編輯畫面後過一段時間才儲存的衝突仍需以版本號判斷
- **目前登入者**：Controller 以 `@CurrentUserId` 取得 JWT 的使用者 ID 後傳入 Service，Service 不依賴 Spring Security
- **標籤自動建立**：以 `IN` 一次查詢所有標籤，再新增缺少的部分；新增時使用 `ON CONFLICT DO NOTHING`，其他人同時建立同名標籤時不會失敗，直接使用已建立的標籤；依名稱排序處理，避免多筆交易互相等待造成死結
- **標籤大小寫**：保留第一次建立時的寫法，比對時不分大小寫
- **不再使用的標籤不會刪除**：保留作為輸入建議

---

## 錯誤處理

- `ErrorCode` 列舉集中管理所有錯誤代碼與對應的 HTTP 狀態碼，代碼清單以 [API.md — 錯誤代碼](../API.md#錯誤代碼) 為準
- Service 層發生業務錯誤時拋出 `BusinessException(ErrorCode)`
- `GlobalExceptionHandler`（`@RestControllerAdvice`）統一轉換為 ProblemDetail（RFC 9457）格式回傳，擴充欄位 `code`、`errors`、`traceId`，格式詳見 [API.md — 錯誤格式](../API.md#錯誤格式)
- Spring Security 的 401 / 403 處理器也輸出相同格式；Token 過期回傳 `TOKEN_EXPIRED`，其餘驗證失敗回傳 `UNAUTHENTICATED`
- 例外與錯誤代碼的對應：

  | 例外 | code |
  |---|---|
  | `BusinessException` | 依 `ErrorCode` |
  | `MethodArgumentNotValidException`（body 驗證）、`HandlerMethodValidationException`（參數驗證）、`ConstraintViolationException` | `VALIDATION_FAILED` + `errors` |
  | `TypeMismatchException`（如 `page=abc`）、DTO 綁定時的型別錯誤 | `VALIDATION_FAILED` + `errors`，訊息為「格式不正確」 |
  | `ConversionNotSupportedException`（參數型別沒有對應的 Converter） | `INTERNAL_ERROR` + `traceId` 並寫入 ERROR log |
  | `HttpMessageNotReadableException`（JSON 格式錯誤、列舉值不正確） | `MALFORMED_REQUEST` |
  | `NoResourceFoundException` | `RESOURCE_NOT_FOUND` |
  | `HttpRequestMethodNotSupportedException` | `METHOD_NOT_ALLOWED` |
  | `ObjectOptimisticLockingFailureException` | `ARTICLE_VERSION_CONFLICT` |
  | 其他 Spring MVC 內建例外 | 保留原狀態碼；404 → `RESOURCE_NOT_FOUND`、405 → `METHOD_NOT_ALLOWED`、其他 4xx → `MALFORMED_REQUEST`、5xx → `INTERNAL_ERROR` + `traceId` 並寫入 ERROR log |
  | `AccessDeniedException`、`AuthenticationException` | 不處理，交由 Spring Security 回應 |
  | 其他所有例外 | `INTERNAL_ERROR` + `traceId`；完整例外只寫入 log |
  | 用戶端中斷連線（如 Broken pipe） | 不回傳內容，只寫 DEBUG log |

- **欄位路徑**：`errors[].field` 使用請求中的名稱（`@RequestParam` / `@PathVariable` 指定的名稱優先），巢狀屬性與索引保留完整路徑，如 `inner.name`、`tags[1]`
- **回應已送出時不再寫入錯誤內容**，只寫入 log
- **驗證錯誤訊息**集中於 `src/main/resources/ValidationMessages.properties`，DTO 以 `message = "{article.title.notBlank}"` 引用；訊息須與 API.md「欄位驗證規則」一致
- **請求追蹤碼**：`TraceIdFilter` 為每個請求產生 16 碼十六進位的追蹤碼，寫入 log 的 MDC（每一行 log 皆附上）與回應的 `X-Trace-Id` header；500 錯誤的 ProblemDetail 另帶相同值的 `traceId`
- **登入失敗一律回傳「帳號或密碼錯誤」**，不區分帳號不存在或密碼錯誤，避免被用來探測帳號是否存在

---

## 測試策略

| 測試類型 | 工具 | 測試重點 |
|---|---|---|
| Service 單元測試 | JUnit + Mockito + AssertJ | 商業邏輯、權限判斷、例外情境 |
| Controller 切片測試 | `@WebMvcTest` + MockMvc + spring-security-test | 參數驗證、狀態碼、回應格式、未登入回 401 |
| Repository 測試 | `@DataJpaTest` + Testcontainers（PostgreSQL 18，與執行環境相同） | 搜尋與分頁查詢、Flyway migration 正確執行 |
| 整合測試 | `@SpringBootTest` + Testcontainers | 完整流程：登入 → 新增 → 查詢 → 編輯 → 刪除、Token 換發與登出、多人同時操作 |

### 覆蓋率

- 使用 **JaCoCo** 產生 HTML 覆蓋率報表
- 門檻：整體 **Line Coverage ≥ 80%**，未達標則建置失敗
- 排除 `config`、`dto`、`entity` 等不含邏輯的類別、MapStruct 自動產生的 `*MapperImpl`，以及啟動類別
- 測試 Profile（`test`）只執行 `db/migration`，**不載入 seed**；每個測試自行準備所需資料，結果不受 seed 內容影響；`LoginIntegrationTest`、`RefreshTokenIntegrationTest` 例外，使用 seed 帳號驗證登入流程

### 使用 Podman 執行 Testcontainers

執行測試需要 Docker 或 Podman，**沒有容器環境時測試會失敗**，不會自動略過。

Testcontainers 預設尋找 Docker，改用 Podman（macOS）時需額外設定：

```sh
podman machine start
export DOCKER_HOST="unix://$(podman machine inspect --format '{{.ConnectionInfo.PodmanSocket.Path}}')"
export TESTCONTAINERS_RYUK_DISABLED=true
```

- `DOCKER_HOST`：指向 Podman 的 socket
- `TESTCONTAINERS_RYUK_DISABLED`：停用清理容器 Ryuk，Ryuk 無法在 rootless Podman 中啟動；測試正常結束時容器仍會自動移除，強制中斷時需自行以 `podman rm` 清除

---

## 建置與執行

本機執行方式（開發模式、IntelliJ 設定）請見[根目錄 README — 本地執行方式](../README.md#本地執行方式)。

| 指令（於 `backend/` 執行，`JAVA_HOME` 需指向 JDK 21） | 說明 |
|---|---|
| `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` | 以 local profile 啟動（http://localhost:8081） |
| `./mvnw test` | 執行測試 |
| `./mvnw verify` | 執行測試並產生覆蓋率報表（`target/site/jacoco/index.html`），未達門檻則失敗 |
| `./mvnw package -DskipTests` | 打包執行檔（`target/*.jar`） |

### 容器

**多階段建置**：

| 階段 | 映像檔 | 內容 |
|---|---|---|
| 建置 | `eclipse-temurin:21-jdk` | 先複製 Maven Wrapper 與 `pom.xml` 下載依賴，再複製原始碼打包（`-DskipTests`），並將 jar 解壓為分層目錄 |
| 執行 | `eclipse-temurin:21-jre` | 依序複製各層，以一般使用者執行，監聽 8080 |

- **分層 jar**：以 `java -Djarmode=tools -jar application.jar extract --layers` 將 jar 拆為 `dependencies`、`spring-boot-loader`、`snapshot-dependencies`、`application` 四層；只修改程式碼時僅需重建最上層
- **先下載依賴再複製原始碼**：只修改原始碼時，下載依賴的映像檔層可直接使用快取
- **建置時略過測試**：Testcontainers 無法在映像檔建置過程中啟動容器，測試於本機或 CI 執行
- 映像檔只指定主版本，自動取得安全性修補
- `.dockerignore` 排除 `target`、`.idea` 等
- 容器內的環境變數由 Compose 注入：`SPRING_PROFILES_ACTIVE`（= `APP_ENV`）、`SPRING_DATASOURCE_*`、`JWT_SECRET`
- **健康檢查**：Compose 以 `GET /actuator/health` 檢查 backend，通過後才啟動 frontend；Actuator 只開放此端點

## 資料庫設計

ER 關係與上層設計重點請見[根目錄 README](../README.md#資料庫設計)。

### 共通規則

| 項目 | 規則 |
|---|---|
| 主鍵 | `BIGINT GENERATED ALWAYS AS IDENTITY`，對應 JPA `GenerationType.IDENTITY` |
| 命名 | 資料表、欄位使用 snake_case；資料表名稱用複數 |
| 時間 | 一律使用 `TIMESTAMPTZ`，以 UTC 儲存 |
| 稽核欄位 | `create_user`、`create_datetime`、`update_user`、`update_datetime`，全部 NOT NULL（關聯表除外） |
| 稽核使用者 | 存使用者 ID（`BIGINT`），**不加外鍵**；系統建立的資料以 `0` 代表 SYSTEM |
| `create_user` | 不設預設值，避免程式漏填時被默默記為 SYSTEM |
| `update_*` | 新增時與 `create_*` 相同（Spring Data Auditing 預設行為），代表「最後一次異動」 |
| 列舉值 | 使用 `VARCHAR` + `CHECK`，不使用 PostgreSQL 原生 `ENUM`（新增值需 `ALTER TYPE`，不易維護） |

### 資料表定義

#### users — 使用者（軟刪除）

```sql
CREATE TABLE users (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email            VARCHAR(255) NOT NULL,
    password_hash    VARCHAR(100) NOT NULL,          -- BCrypt 雜湊
    display_name     VARCHAR(50)  NOT NULL,          -- 文章列表顯示的作者名稱
    is_deleted       BOOLEAN      NOT NULL DEFAULT false,
    delete_user      BIGINT,
    delete_datetime  TIMESTAMPTZ,
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_soft_delete CHECK (
        (is_deleted = false AND delete_user IS NULL     AND delete_datetime IS NULL) OR
        (is_deleted = true  AND delete_user IS NOT NULL AND delete_datetime IS NOT NULL)
    )
);

-- 只有「未刪除」的帳號之間 Email 不可重複，刪除後可重新使用
CREATE UNIQUE INDEX uk_users_email_active ON users (lower(email)) WHERE is_deleted = false;
```

V5 新增角色欄位：

```sql
ALTER TABLE users
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER'
        CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'USER'));
```

- `role` 預設為權限較小的 `USER`
- `password_hash` 長度 100：BCrypt 雜湊固定 60 字元，保留未來更換演算法的空間
- `is_deleted` 作為判斷依據；`delete_user`、`delete_datetime` 記錄刪除者與刪除時間
- `ck_users_soft_delete` 確保三個欄位狀態一致，不會出現「已刪除但沒有刪除時間」等矛盾資料

#### articles — 文章

```sql
CREATE TABLE articles (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title            VARCHAR(100) NOT NULL CHECK (btrim(title) <> ''),
    content          TEXT         NOT NULL CHECK (btrim(content) <> ''),
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                     CHECK (status IN ('DRAFT', 'PUBLISHED')),
    author_id        BIGINT       NOT NULL REFERENCES users (id),
    version          BIGINT       NOT NULL DEFAULT 0,   -- 樂觀鎖
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_articles_author_id       ON articles (author_id);
CREATE INDEX idx_articles_create_datetime ON articles (create_datetime DESC);
```

- `idx_articles_create_datetime`：文章列表固定依建立時間由新到舊排序
- `author_id` 是業務上的作者；`create_user` 是稽核紀錄，兩者意義不同，皆保留
- 使用者採軟刪除，資料列仍存在，`author_id` 外鍵不受影響

#### tags — 標籤

```sql
CREATE TABLE tags (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name             VARCHAR(50)  NOT NULL,
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_tags_name ON tags (lower(name));
```

- 標籤由使用者自由輸入，不存在時自動建立；名稱會先去除頭尾空白，比對不分大小寫

#### article_tags — 文章與標籤的關聯

```sql
CREATE TABLE article_tags (
    article_id  BIGINT NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    tag_id      BIGINT NOT NULL REFERENCES tags (id),
    PRIMARY KEY (article_id, tag_id)
);

CREATE INDEX idx_article_tags_tag_id ON article_tags (tag_id);
```

- 關聯表不加稽核欄位：JPA `@ManyToMany` 不會自動填寫稽核欄位，若要加需將關聯表改為獨立 Entity，成本與效益不符
- 刪除文章時自動刪除其關聯（`ON DELETE CASCADE`）

#### refresh_tokens — Refresh Token

```sql
CREATE TABLE refresh_tokens (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users (id),
    session_id       UUID         NOT NULL,          -- 同一次登入換發的 Token 相同
    token_hash       VARCHAR(64)  NOT NULL,          -- SHA-256 雜湊（十六進位）
    expire_datetime  TIMESTAMPTZ  NOT NULL,
    use_datetime     TIMESTAMPTZ,                    -- 換發時間，未使用為 NULL
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user_id    ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_session_id ON refresh_tokens (session_id);
```

- 只保存雜湊值，資料庫外洩時無法直接取得可用的 Token
- 登入與換發時尚未通過身分驗證，稽核使用者為 SYSTEM（`0`），所屬的使用者以 `user_id` 記錄

### Migration 規劃

```
src/main/resources/db/
├── migration/                     ← 所有環境都會執行
│   ├── V1__create_users.sql
│   ├── V2__create_articles.sql
│   ├── V3__create_tags.sql        （含 article_tags）
│   ├── V4__create_refresh_tokens.sql
│   └── V5__add_users_role.sql
└── seed/                          ← 只有 local / dev / sit 會執行
    ├── R__01_seed_users.sql       （測試帳號）
    └── R__02_seed_articles.sql    （範例文章，讓分頁有資料可看）
```

- 各 Profile 透過 `spring.flyway.locations` 決定執行範圍，`prod` 只執行 `db/migration`
- Seed 使用可重複執行的 migration（`R__`）：固定在所有 `V` 版本之後執行，之後新增結構變更不會有版本順序問題；SQL 須可重複執行（資料已存在時略過）
- 已執行過的 migration **不可修改**（Flyway 會比對 checksum），結構變更一律新增檔案
- 已載入 seed 的資料庫不可改用 `prod` 啟動：Flyway 找不到已執行過的 seed 檔案會啟動失敗，藉此防止測試帳號留在正式環境
- Hibernate 設定 `ddl-auto=validate`，資料表只由 Flyway 管理
- 依賴需同時加入 `spring-boot-starter-flyway`（Spring Boot 4 的 Flyway 自動設定）與 `flyway-database-postgresql`（Flyway 10 以上的 PostgreSQL 支援）
