# CLAUDE.md

本檔案為所有在此專案工作的 agent 必須遵守的規則。

---

## 專案文件

| 文件 | 用途 |
|---|---|
| `README.md` | 上層設計理念、系統架構 |
| `API.md` | **前後端共同遵守的 API 規格**。撰寫 DTO、驗證規則、錯誤代碼、前端型別與 yup 驗證規則前必須先閱讀；API 有變更時**先更新 API.md** 再改程式碼 |
| `backend/README.md` | 後端架構與設計細節 |
| `frontend/README.md` | 前端架構與設計細節 |

---

## 程式碼註解規範

適用於所有程式碼與設定檔（Java、TypeScript、Vue、SQL、YAML、XML、JSON、env 等）。

- **只描述作用與結果**：這段程式碼或設定「做什麼」、「產生什麼結果」
- **不寫調整歷程**：不寫「改用…」、「原本…」、「X 版起…」等變更過程
- **不寫與其他做法的比較**：不寫「而非…」、「取代…」、「官方建議…」
- **不寫選擇理由與背景**：不寫「避免…」、「因為…」、「因此需…」；設計理由記錄於 README
- **使用限制可以保留**，但只寫規則本身，例如「須與 check 的 excludes 一致」、「Lombok 須排在 MapStruct 之前」
- **Java 的所有方法都要寫 Javadoc**，不論存取範圍（`public`、`protected`、`private`），包含 interface 與覆寫的方法；建構子、測試方法不在此限
  - 使用多行格式，依序列出說明、`@param`、`@return`、`@throws`；沒有的項目省略

  ```java
  /**
   * 編輯文章；僅限作者本人，且版本須與目前相同。
   *
   * @param id 文章 ID
   * @param request 修改後的內容與版本號
   * @param userId 目前登入者的使用者 ID
   * @return 更新後的文章
   * @throws BusinessException 文章不存在、不是作者本人，或版本不同
   */
  ArticleDetailDto update(long id, ArticleUpdateRequestDto request, long userId);
  ```
- TODO 只列出待實作的項目

---

## Commit Message 規範

採用 [Conventional Commits](https://www.conventionalcommits.org/) 格式，**所有 commit 一律遵守**。

### 格式

```
<type>(<scope>): <subject>

<body>

<footer>
```

- 第一行（header）必填；`body`、`footer` 選填，與上一段之間空一行
- 全部使用**英文**

### type（必填）

| type | 用途 |
|---|---|
| `feat` | 新增功能 |
| `fix` | 修正錯誤 |
| `docs` | 只修改文件（README、API.md 等） |
| `style` | 不影響程式邏輯的格式調整（空白、縮排、分號） |
| `refactor` | 重構，既不新增功能也不修正錯誤 |
| `perf` | 效能改善 |
| `test` | 新增或修改測試 |
| `build` | 建置系統或相依套件（pom.xml、package.json） |
| `ci` | CI 設定 |
| `chore` | 其他雜項（.gitignore、compose、環境設定範本等） |
| `revert` | 還原先前的 commit |

### scope（選填）

| scope | 範圍 |
|---|---|
| `backend` | `backend/` 下的變更（部署相關檔案除外） |
| `frontend` | `frontend/` 下的變更（部署相關檔案除外） |
| `api` | `API.md` 的規格變更 |
| `infra` | Compose、Dockerfile、nginx 等部署相關（不論所在資料夾） |
| （省略） | 跨多個範圍或根目錄的文件、設定 |

### subject（必填）

- 使用**祈使句**、現在式：`add`、`fix`、`update`，而非 `added`、`fixes`
- **首字小寫**，結尾**不加句號**
- header 整行不超過 **72 字元**
- 描述「做了什麼」，而非「怎麼做」

### body（選填）

- 說明**為什麼**要做這個變更，以及與先前行為的差異
- 每行不超過 72 字元

### footer（選填）

- 破壞性變更：以 `BREAKING CHANGE: <說明>` 開頭，並在 header 的 type 或 scope 後加上 `!`

### 範例

```
docs: init spec docs
chore: add compose and env example
build(backend): add flyway and testcontainers dependencies
feat(backend): add article search api with pagination
feat(frontend): add article form dialog
fix(frontend): redirect to login when token expired
test(backend): add article service unit tests
refactor(backend): extract article specifications
docs(api): add tag search endpoint
```

破壞性變更：

```
feat(api)!: change page parameter to start from 1

BREAKING CHANGE: the page query parameter of GET /articles now starts
from 1 instead of 0.
```

### Commit 原則

- **一個 commit 只做一件事**：前端與後端的變更原則上分開提交
- **只在使用者要求時才 commit**；commit 前先執行 `git status` 與 `git diff` 確認內容
- **不提交任何機密**：金鑰、密碼、根目錄 `.env.<環境>` 等；根目錄 `.env` 會提交，只能放本機使用的預設值
- **不加 `Co-Authored-By` 等 AI 署名**：commit message 只包含 header、body、footer，不附加任何 agent 或 AI 工具的署名資訊
