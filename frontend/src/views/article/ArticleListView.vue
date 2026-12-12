<script setup lang="ts">
import { defineAsyncComponent, ref } from 'vue'

import type { ArticleListItem } from '@/api/types/article'
import ArticleSearchForm from '@/components/article/ArticleSearchForm.vue'
import ArticleStatusTag from '@/components/article/ArticleStatusTag.vue'
import { EMPTY_FILTERS, PAGE_SIZES, useArticleList } from '@/composables/use-article-list'
import { deleteArticle } from '@/services/article-service'
import { ApiError } from '@/services/http/api-error'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/datetime'

// 開啟視窗時才載入
const ArticleFormDialog = defineAsyncComponent(
  () => import('@/components/article/ArticleFormDialog.vue'),
)
const ArticleViewDialog = defineAsyncComponent(
  () => import('@/components/article/ArticleViewDialog.vue'),
)

type OpenedDialog = { type: 'view'; id: number } | { type: 'form'; id: number | null }

const auth = useAuthStore()
const {
  filters,
  page,
  size,
  articles,
  total,
  loading,
  failed,
  search,
  changePage,
  changeSize,
  reload,
} = useArticleList()

const dialog = ref<OpenedDialog | null>(null)

const isOwn = (article: ArticleListItem) => article.author.id === auth.user?.id

/** 新增後回到沒有篩選的第一頁，編輯後留在目前的頁面 */
const onSaved = (id: number | null) => (id === null ? search(EMPTY_FILTERS) : reload())

const confirmDelete = async (article: ArticleListItem) => {
  try {
    await ElMessageBox.confirm(`確定要刪除「${article.title}」嗎？刪除後無法復原。`, '刪除文章', {
      type: 'warning',
      confirmButtonText: '刪除',
      confirmButtonClass: 'el-button--danger',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteArticle(article.id)
    ElMessage.success('文章已刪除')
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error
    }
  }
  if (auth.isLoggedIn) {
    await reload()
  }
}
</script>

<template>
  <section>
    <div class="heading">
      <h1>文章管理</h1>
      <el-button type="primary" @click="dialog = { type: 'form', id: null }">新增文章</el-button>
    </div>

    <div class="panel">
      <ArticleSearchForm :filters="filters" @search="search" />
      <br />

      <el-table v-loading="loading" :data="articles" row-key="id">
        <el-table-column label="標題" min-width="240">
          <template #default="{ row }">
            <el-button class="title" link @click="dialog = { type: 'view', id: row.id }">
              {{ row.title }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column label="狀態" width="110">
          <template #default="{ row }">
            <ArticleStatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="author.displayName" label="作者" width="140" />
        <el-table-column label="建立時間" width="190">
          <template #default="{ row }">
            <time class="datetime" :datetime="row.createDatetime">
              {{ formatDateTime(row.createDatetime) }}
            </time>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <template v-if="isOwn(row as ArticleListItem)">
              <el-button link type="primary" @click="dialog = { type: 'form', id: row.id }">
                編輯
              </el-button>
              <el-button link type="danger" @click="confirmDelete(row as ArticleListItem)"
                >刪除</el-button
              >
            </template>
          </template>
        </el-table-column>
        <template #empty>
          <span v-if="failed">文章載入失敗</span>
          <span v-else-if="!loading">找不到符合的文章</span>
        </template>
      </el-table>

      <div v-if="total > 0" class="footer">
        <el-pagination
          class="pagination"
          layout="prev, pager, next, sizes"
          :current-page="page"
          :page-size="size"
          :page-sizes="PAGE_SIZES"
          :total="total"
          @current-change="changePage"
          @size-change="changeSize"
        />
        <span class="total">共 {{ total }} 筆</span>
      </div>
    </div>

    <ArticleFormDialog
      v-if="dialog?.type === 'form'"
      :article-id="dialog.id"
      @saved="onSaved(dialog.id)"
      @unavailable="reload"
      @closed="dialog = null"
    />
    <ArticleViewDialog
      v-if="dialog?.type === 'view'"
      :article-id="dialog.id"
      @unavailable="reload"
      @closed="dialog = null"
    />
  </section>
</template>

<style scoped>
.heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.heading h1 {
  margin: 0;
  font-size: 22px;
}

.panel {
  padding: 20px;
  background: var(--el-bg-color);
  border: 1px solid var(--app-border-color);
  border-radius: 8px;
  box-shadow: 0 1px 3px rgb(16 42 67 / 8%);
}

.panel .el-table {
  --el-table-header-bg-color: #f1f3f5;
  --el-table-header-text-color: var(--el-text-color-regular);
  --el-table-row-hover-bg-color: #f5f8fd;
}

.title {
  height: auto;
  line-height: 1.5;
  color: var(--el-text-color-primary);
  text-align: left;
  white-space: normal;
}

.title:hover,
.title:focus-visible {
  color: var(--el-color-primary);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.datetime {
  font-variant-numeric: tabular-nums;
}

.footer {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  margin-top: 20px;
}

.pagination {
  grid-column: 2;
}

.pagination :deep(.el-select) {
  width: 72px;
}

.pagination :deep(.el-pagination__sizes) {
  margin-left: 8px;
}

.total {
  justify-self: end;
  font-size: var(--el-font-size-base);
  color: var(--el-text-color-regular);
}

@media (width < 768px) {
  .panel {
    padding: 16px;
  }

  .footer {
    grid-template-columns: auto;
    gap: 8px;
    justify-content: center;
  }

  .pagination {
    grid-column: auto;
  }

  .total {
    justify-self: center;
  }
}
</style>
