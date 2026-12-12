<script setup lang="ts">
import { useRoute } from 'vue-router'

import { MENU_ITEMS } from '@/consts/menu'

const emit = defineEmits<{ select: [] }>()

const route = useRoute()
</script>

<template>
  <nav aria-label="主選單">
    <el-menu class="side-menu" router :default-active="route.path" @select="emit('select')">
      <el-menu-item v-for="item in MENU_ITEMS" :key="item.path" :index="item.path">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.title }}</span>
      </el-menu-item>
    </el-menu>
  </nav>
</template>

<style scoped>
.side-menu {
  padding: 12px 8px;
  border-right: 0;
}

.side-menu .el-menu-item {
  height: 44px;
  border-radius: var(--el-border-radius-base);
}

.side-menu .el-menu-item.is-active {
  font-weight: 600;
  background: var(--el-color-primary-light-9);
}
</style>
