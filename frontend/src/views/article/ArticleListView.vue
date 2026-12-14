<!-- 文章列表頁：搜尋、檢視、新增、編輯、刪除文章 -->
<script setup lang="ts">
import { defineAsyncComponent, ref } from 'vue'

import type { ArticleListItem } from '@/api/types/article'
import ArticleSearchForm from '@/components/article/ArticleSearchForm.vue'
import ArticleStatusTag from '@/components/article/ArticleStatusTag.vue'
import ListPagination from '@/components/common/ListPagination.vue'
import { EMPTY_FILTERS, useArticleList } from '@/composables/use-article-list'
import { useSmoothLoading } from '@/composables/use-smooth-loading'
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

/** 開啟中的視窗，表單的 id 為 null 時代表新增 */
type OpenedDialog = { type: 'view'; id: number } | { type: 'form'; id: number | null }

const auth = useAuthStore()
const {
  filters,
  page,
  size,
  items: articles,
  total,
  loading,
  failed,
  search,
  changePage,
  changeSize,
  reload,
} = useArticleList()
const loadingVisible = useSmoothLoading(loading)

const dialog = ref<OpenedDialog | null>(null)

/** 目前登入者是否可以編輯、刪除文章：作者本人或 ADMIN */
const canEdit = (article: ArticleListItem) => auth.isAdmin || article.author.id === auth.user?.id

/** 新增後回到沒有篩選的第一頁，編輯後留在目前的頁面 */
const onSaved = (id: number | null) => (id === null ? search(EMPTY_FILTERS) : reload())

/** 確認後刪除文章，並重新查詢列表 */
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

      <el-table v-loading="loadingVisible" :data="articles" row-key="id">
        <el-table-column label="標題" min-width="240">
          <template #default="{ row }">
            <el-button
              class="title"
              type="primary"
              link
              @click="dialog = { type: 'view', id: row.id }"
            >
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
            <span class="datetime">
              {{ formatDateTime(row.createDatetime) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <template v-if="canEdit(row as ArticleListItem)">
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

      <ListPagination
        :page="page"
        :size="size"
        :total="total"
        @change-page="changePage"
        @change-size="changeSize"
      />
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
  text-align: left;
  white-space: normal;
}

.title:hover,
.title:focus-visible {
  text-decoration: underline;
  text-underline-offset: 3px;
}

.datetime {
  font-variant-numeric: tabular-nums;
}

@media (width < 768px) {
  .panel {
    padding: 16px;
  }
}
</style>
