<script setup lang="ts">
import { Document, Menu } from '@element-plus/icons-vue'
import type { Component } from 'vue'
import { useRoute } from 'vue-router'

import { useMenuStore } from '@/stores/menu'

/** 圖示名稱對應的圖示，沒有對應時使用 Menu */
const ICONS: Record<string, Component> = { document: Document }

const emit = defineEmits<{ select: [] }>()

const route = useRoute()
const menu = useMenuStore()
</script>

<template>
  <nav aria-label="主選單">
    <el-menu class="side-menu" router :default-active="route.path" @select="emit('select')">
      <el-menu-item v-for="item in menu.items" :key="item.path" :index="item.path">
        <el-icon><component :is="ICONS[item.icon] ?? Menu" /></el-icon>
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
