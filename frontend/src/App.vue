<script setup lang="ts">
import zhTw from 'element-plus/es/locale/lang/zh-tw'

import { useLoadingStore } from '@/stores/loading'

const loading = useLoadingStore()
</script>

<template>
  <el-config-provider :locale="zhTw">
    <div v-if="loading.visible" class="page-loading" role="progressbar" aria-label="頁面載入中" />
    <router-view />
  </el-config-provider>
</template>

<style scoped>
.page-loading {
  position: fixed;
  inset: 0 0 auto;
  z-index: 3000;
  height: 3px;
  background: var(--app-brand-line);
}
</style>
