<script setup lang="ts">
import { ARTICLE_STATUS_LABELS, ArticleStatus } from '@/enums/article-status'

defineProps<{ status: ArticleStatus }>()
</script>

<template>
  <el-tag :type="status === ArticleStatus.PUBLISHED ? 'success' : 'info'">
    {{ ARTICLE_STATUS_LABELS[status] }}
  </el-tag>
</template>
