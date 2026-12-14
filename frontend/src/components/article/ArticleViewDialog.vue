<script setup lang="ts">
import { ref } from 'vue'

import type { ArticleDetail } from '@/api/types/article'
import ArticleStatusTag from '@/components/article/ArticleStatusTag.vue'
import { useSmoothLoading } from '@/composables/use-smooth-loading'
import { getArticle } from '@/services/article-service'
import { ApiError } from '@/services/http/api-error'
import { formatDateTime } from '@/utils/datetime'

const { articleId } = defineProps<{ articleId: number }>()

const emit = defineEmits<{
  /** 文章已不存在 */
  unavailable: []
  /** 視窗已關閉 */
  closed: []
}>()

const visible = ref(true)
const article = ref<ArticleDetail>()
const loadingVisible = useSmoothLoading(() => !article.value)

const load = async () => {
  try {
    article.value = await getArticle(articleId)
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error
    }
    visible.value = false
    emit('unavailable')
  }
}

void load()
</script>

<template>
  <el-dialog
    v-model="visible"
    class="app-dialog"
    :title="article?.title ?? '文章'"
    width="640px"
    @closed="emit('closed')"
  >
    <div v-loading="loadingVisible" class="article">
      <template v-if="article">
        <p class="article__meta">
          <ArticleStatusTag :status="article.status" />
          <span>{{ article.author.displayName }}</span>
          <time :datetime="article.createDatetime">{{
            formatDateTime(article.createDatetime)
          }}</time>
        </p>
        <p class="article__content">{{ article.content }}</p>
        <p v-if="article.tags.length" class="article__tags">
          <el-tag v-for="tag in article.tags" :key="tag">{{ tag }}</el-tag>
        </p>
      </template>
    </div>
  </el-dialog>
</template>

<style scoped>
.article {
  min-height: 120px;
}

.article p {
  margin: 0 0 16px;
}

.article p:last-child {
  margin-bottom: 0;
}

.article__meta,
.article__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: center;
}

.article__tags {
  gap: 8px;
}

.article__content {
  padding: 16px 18px;
  line-height: 1.8;
  color: var(--el-text-color-primary);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
  background: #f5f7f9;
  border-radius: var(--el-border-radius-base);
}
</style>
