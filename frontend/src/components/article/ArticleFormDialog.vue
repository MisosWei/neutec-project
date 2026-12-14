<script setup lang="ts">
import { toTypedSchema } from '@vee-validate/yup'
import { useForm } from 'vee-validate'
import { computed, ref } from 'vue'
import { array, mixed, object, string } from 'yup'

import type { ArticleDetail } from '@/api/types/article'
import TagInput from '@/components/article/TagInput.vue'
import { useSmoothLoading } from '@/composables/use-smooth-loading'
import { ARTICLE_STATUS_LABELS, ArticleStatus } from '@/enums/article-status'
import { ErrorCode } from '@/enums/error-code'
import { createArticle, getArticle, updateArticle } from '@/services/article-service'
import { ApiError } from '@/services/http/api-error'
import { formatDateTime } from '@/utils/datetime'
import { validateOnBlur } from '@/utils/form-field'

const TITLE_MAX_LENGTH = 100
const CONTENT_MAX_LENGTH = 10_000
const TAG_MAX_COUNT = 10
const TAG_MAX_LENGTH = 50

// 須與 API.md「欄位驗證規則」一致
const articleFormSchema = object({
  title: string()
    .trim()
    .required('請輸入標題')
    .max(TITLE_MAX_LENGTH, `標題不可超過 ${TITLE_MAX_LENGTH} 字`),
  content: string()
    .required('請輸入內容')
    .test('not-blank', '請輸入內容', (value) => value.trim() !== '')
    .max(CONTENT_MAX_LENGTH, `內容不可超過 ${CONTENT_MAX_LENGTH} 字`),
  tags: array()
    .of(
      string()
        .trim()
        .required('標籤不可為空')
        .max(TAG_MAX_LENGTH, `標籤不可超過 ${TAG_MAX_LENGTH} 字`),
    )
    .max(TAG_MAX_COUNT, `標籤最多 ${TAG_MAX_COUNT} 個`)
    .required(),
  status: mixed<ArticleStatus>().oneOf(Object.values(ArticleStatus)).required('請選擇發佈狀態'),
})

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

/** 文章無法編輯時關閉視窗 */
const closeAsUnavailable = () => {
  visible.value = false
  emit('unavailable')
}

/** 驗證通過後新增或更新文章 */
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

/** 依錯誤代碼處理儲存失敗 */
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
      <div v-if="article" class="info">
        <div>
          <span class="info__label">作者</span>
          <span class="info__value">{{ article.author.displayName }}</span>
        </div>
        <div>
          <span class="info__label">建立時間</span>
          <span class="info__value">{{ formatDateTime(article.createDatetime) }}</span>
        </div>
      </div>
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
}

.info div {
  display: flex;
  gap: 8px;
}

.info__label {
  color: var(--el-text-color-secondary);
}

.info__value {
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
