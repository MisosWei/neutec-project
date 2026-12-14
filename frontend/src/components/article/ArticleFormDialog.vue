<script setup lang="ts">
import { toTypedSchema } from '@vee-validate/yup'
import { useForm } from 'vee-validate'
import { computed, ref } from 'vue'

import type { ArticleDetail } from '@/api/types/article'
import {
  articleFormSchema,
  CONTENT_MAX_LENGTH,
  TITLE_MAX_LENGTH,
} from '@/components/article/article-form.schema'
import TagInput from '@/components/article/TagInput.vue'
import { useSmoothLoading } from '@/composables/use-smooth-loading'
import { ARTICLE_STATUS_LABELS, ArticleStatus } from '@/enums/article-status'
import { ErrorCode } from '@/enums/error-code'
import { createArticle, getArticle, updateArticle } from '@/services/article-service'
import { ApiError } from '@/services/http/api-error'
import { formatDateTime } from '@/utils/datetime'
import { validateOnBlur } from '@/utils/form-field'

/** articleId 為 null 時新增文章，否則編輯該文章 */
const { articleId } = defineProps<{ articleId: number | null }>()

const emit = defineEmits<{
  /** 儲存成功 */
  saved: []
  /** 文章已不存在或無法編輯 */
  unavailable: []
  /** 視窗已關閉 */
  closed: []
}>()

const visible = ref(true)
const loading = ref(false)
const loadingVisible = useSmoothLoading(loading)
/** 編輯中的文章，新增時為 undefined */
const article = ref<ArticleDetail>()

const { defineField, errors, handleSubmit, isSubmitting, meta, resetForm, setErrors } = useForm({
  validationSchema: toTypedSchema(articleFormSchema),
  initialValues: { title: '', content: '', tags: [] as string[], status: ArticleStatus.DRAFT },
})
const [title, titleAttrs] = defineField('title', validateOnBlur)
const [content, contentAttrs] = defineField('content', validateOnBlur)
const [tags] = defineField('tags')
const [status] = defineField('status')

const titleLength = computed(() => title.value?.length ?? 0)
const contentLength = computed(() => content.value?.length ?? 0)

// 標籤的錯誤可能屬於整個欄位（tags）或單一標籤（tags[0]）
const tagsError = computed(
  () => Object.entries(errors.value).find(([field]) => field.startsWith('tags'))?.[1],
)

/** 取得最新的文章並帶入表單 */
const load = async (id: number) => {
  loading.value = true
  try {
    const latest = await getArticle(id)
    article.value = latest
    resetForm({
      values: {
        title: latest.title,
        content: latest.content,
        tags: latest.tags,
        status: latest.status,
      },
    })
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error
    }
    closeAsUnavailable()
  } finally {
    loading.value = false
  }
}

const closeAsUnavailable = () => {
  visible.value = false
  emit('unavailable')
}

const onSubmit = handleSubmit(async (values) => {
  try {
    if (article.value) {
      const { id, version } = article.value
      await updateArticle(id, { ...values, version })
      ElMessage.success('文章已更新')
    } else {
      await createArticle(values)
      ElMessage.success('文章已新增')
    }
  } catch (error) {
    await handleError(error)
    return
  }
  visible.value = false
  emit('saved')
})

const handleError = async (error: unknown) => {
  if (!(error instanceof ApiError)) {
    throw error
  }
  switch (error.code) {
    case ErrorCode.VALIDATION_FAILED:
      setErrors(Object.fromEntries(error.errors.map(({ field, message }) => [field, message])))
      break
    case ErrorCode.ARTICLE_VERSION_CONFLICT:
      await resolveConflict()
      break
    case ErrorCode.ARTICLE_NOT_FOUND:
    case ErrorCode.ARTICLE_FORBIDDEN:
      closeAsUnavailable()
      break
  }
}

/** 版本衝突時，讓使用者選擇載入最新內容或保留目前輸入的內容 */
const resolveConflict = async () => {
  const reload = await ElMessageBox.confirm(
    '文章已被其他人修改。載入最新內容會捨棄目前輸入的內容，可以先返回複製。',
    '無法儲存',
    { type: 'warning', confirmButtonText: '載入最新內容', cancelButtonText: '返回' },
  ).then(
    () => true,
    () => false,
  )
  if (reload && articleId !== null) {
    await load(articleId)
  }
}

/** 內容有修改時，確認後才關閉 */
const requestClose = async () => {
  if (isSubmitting.value) {
    return
  }
  if (meta.value.dirty) {
    const discard = await ElMessageBox.confirm('尚未儲存，確定放棄修改嗎？', '放棄修改', {
      type: 'warning',
      confirmButtonText: '放棄修改',
      cancelButtonText: '繼續編輯',
    }).then(
      () => true,
      () => false,
    )
    if (!discard) {
      return
    }
  }
  visible.value = false
}

if (articleId !== null) {
  void load(articleId)
}
</script>

<template>
  <el-dialog
    v-model="visible"
    class="app-dialog"
    :title="articleId === null ? '新增文章' : '編輯文章'"
    width="640px"
    top="6vh"
    :before-close="requestClose"
    :close-on-click-modal="false"
    @closed="emit('closed')"
  >
    <el-form v-loading="loadingVisible" label-position="top" novalidate @submit.prevent="onSubmit">
      <dl v-if="article" class="info">
        <div>
          <dt>作者</dt>
          <dd>{{ article.author.displayName }}</dd>
        </div>
        <div>
          <dt>建立時間</dt>
          <dd>
            <time :datetime="article.createDatetime">{{
              formatDateTime(article.createDatetime)
            }}</time>
          </dd>
        </div>
      </dl>
      <el-form-item label="標題" :error="errors.title" required>
        <el-input v-model="title" v-bind="titleAttrs" name="title" />
        <span class="counter" :class="{ 'is-over': titleLength > TITLE_MAX_LENGTH }">
          {{ titleLength }} / {{ TITLE_MAX_LENGTH }}
        </span>
      </el-form-item>
      <el-form-item label="內容" :error="errors.content" required>
        <el-input
          v-model="content"
          v-bind="contentAttrs"
          name="content"
          type="textarea"
          :rows="8"
        />
        <span class="counter" :class="{ 'is-over': contentLength > CONTENT_MAX_LENGTH }">
          {{ contentLength }} / {{ CONTENT_MAX_LENGTH }}
        </span>
      </el-form-item>
      <el-form-item label="標籤" :error="tagsError">
        <TagInput :model-value="tags ?? []" @update:model-value="tags = $event" />
      </el-form-item>
      <el-form-item label="發佈狀態" :error="errors.status" required>
        <el-radio-group v-model="status">
          <el-radio v-for="value in ArticleStatus" :key="value" :value="value">
            {{ ARTICLE_STATUS_LABELS[value] }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="isSubmitting" @click="requestClose">取消</el-button>
      <el-button type="primary" :loading="isSubmitting" :disabled="loading" @click="onSubmit">
        儲存
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.info {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 32px;
  padding: 10px 14px;
  margin: 0 0 18px;
  background: #f5f7f9;
  border-radius: var(--el-border-radius-base);
}

.info div {
  display: flex;
  gap: 8px;
}

.info dt {
  color: var(--el-text-color-secondary);
}

.info dd {
  margin: 0;
  color: var(--el-text-color-primary);
  overflow-wrap: anywhere;
}

.counter {
  position: absolute;
  top: 100%;
  right: 0;
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}

.counter.is-over {
  color: var(--el-color-danger);
}

.el-form-item {
  margin-bottom: 24px;
}

.el-form-item:last-child {
  margin-bottom: 0;
}
</style>
