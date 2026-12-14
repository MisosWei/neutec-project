<script setup lang="ts">
import { ref, watch } from 'vue'

import type { ArticleFilters } from '@/api/types/article'
import { EMPTY_FILTERS } from '@/composables/use-article-list'
import { ARTICLE_STATUS_LABELS, ArticleStatus } from '@/enums/article-status'

const KEYWORD_MAX_LENGTH = 100

const { filters } = defineProps<{ filters: ArticleFilters }>()

const emit = defineEmits<{ search: [filters: ArticleFilters] }>()

const form = ref<ArticleFilters>({ ...EMPTY_FILTERS })
watch(
  () => filters,
  (value) => (form.value = { ...value }),
  { immediate: true },
)

/** 送出篩選條件 */
const submit = () => {
  const { keyword, status, from, to } = form.value
  // 元件清除時的值為 null 或 undefined
  emit('search', {
    keyword: keyword.trim(),
    status: status ?? '',
    from: from ?? '',
    to: to ?? '',
  })
}

/** 清除所有條件並重新搜尋 */
const reset = () => {
  form.value = { ...EMPTY_FILTERS }
  submit()
}

/** 當地日期零點的時間值 */
const toTime = (date: string) => new Date(`${date}T00:00:00`).getTime()

/** 是否晚於結束日 */
const isAfterEnd = (date: Date) => Boolean(form.value.to) && date.getTime() > toTime(form.value.to)

/** 是否早於起始日 */
const isBeforeStart = (date: Date) =>
  Boolean(form.value.from) && date.getTime() < toTime(form.value.from)
</script>

<template>
  <form class="search" role="search" @submit.prevent="submit">
    <el-input
      v-model="form.keyword"
      class="search__keyword"
      name="keyword"
      placeholder="搜尋標題"
      aria-label="標題"
      :maxlength="KEYWORD_MAX_LENGTH"
      clearable
    />
    <el-select
      v-model="form.status"
      class="search__status"
      placeholder="全部狀態"
      aria-label="狀態"
      :empty-values="['', null, undefined]"
      clearable
    >
      <el-option
        v-for="value in ArticleStatus"
        :key="value"
        :label="ARTICLE_STATUS_LABELS[value]"
        :value="value"
      />
    </el-select>
    <div class="search__dates">
      <el-date-picker
        v-model="form.from"
        value-format="YYYY-MM-DD"
        placeholder="建立日期起"
        aria-label="建立日期起"
        :disabled-date="isAfterEnd"
      />
      <span aria-hidden="true">–</span>
      <el-date-picker
        v-model="form.to"
        value-format="YYYY-MM-DD"
        placeholder="建立日期迄"
        aria-label="建立日期迄"
        :disabled-date="isBeforeStart"
      />
    </div>
    <div>
      <el-button type="primary" plain native-type="submit">搜尋</el-button>
      <el-button @click="reset">清除</el-button>
    </div>
  </form>
</template>

<style scoped>
.search {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.search__keyword {
  width: 220px;
}

.search__status {
  width: 130px;
}

.search__dates {
  display: flex;
  gap: 8px;
  align-items: center;
}

.search__dates :deep(.el-date-editor) {
  width: 150px;
}

@media (width < 768px) {
  .search__keyword,
  .search__status,
  .search__dates {
    width: 100%;
  }

  .search__dates :deep(.el-date-editor) {
    flex: 1;
    min-width: 0;
  }
}
</style>
