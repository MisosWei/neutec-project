<script setup lang="ts">
import { useRouter } from 'vue-router'

import { RouteName } from '@/enums/route-name'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const logout = async () => {
  auth.clearSession()
  await router.push({ name: RouteName.LOGIN })
}
</script>

<template>
  <div class="admin-layout">
    <header class="admin-layout__header">
      <div class="admin-layout__bar">
        <span class="admin-layout__brand">Blog Admin System</span>
        <div class="admin-layout__user">
          <span>{{ auth.user?.displayName }}</span>
          <el-button link type="primary" @click="logout">登出</el-button>
        </div>
      </div>
    </header>
    <main class="admin-layout__main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-layout__header {
  position: relative;
  background: var(--el-bg-color);
}

.admin-layout__header::after {
  position: absolute;
  inset: auto 0 0;
  height: 3px;
  content: '';
  background: var(--app-brand-line);
}

.admin-layout__bar,
.admin-layout__main {
  box-sizing: border-box;
  max-width: 1080px;
  padding: 0 24px;
  margin: 0 auto;
}

.admin-layout__bar {
  display: flex;
  gap: 16px;
  align-items: center;
  justify-content: space-between;
  height: 59px;
}

.admin-layout__brand {
  font-size: 18px;
  font-weight: 700;
}

.admin-layout__user {
  display: flex;
  gap: 16px;
  align-items: center;
  font-size: var(--el-font-size-base);
}

.admin-layout__main {
  padding-block: 32px;
}
</style>
