<!-- 登入後的共用版面：頁首、側邊選單與頁面內容 -->
<script setup lang="ts">
import { Expand } from '@element-plus/icons-vue'
import { ref } from 'vue'
import { useRouter } from 'vue-router'

import SideMenu from '@/components/common/SideMenu.vue'
import { RouteName } from '@/enums/route-name'
import { logout } from '@/services/auth-service'
import { ApiError } from '@/services/http/api-error'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const drawerVisible = ref(false)

const loggingOut = ref(false)

/** 登出；API 失敗時仍清除瀏覽器的登入狀態 */
const onLogout = async () => {
  loggingOut.value = true
  try {
    await logout()
  } catch (error) {
    if (!(error instanceof ApiError)) {
      throw error
    }
  } finally {
    loggingOut.value = false
    auth.clearSession()
  }
  await router.push({ name: RouteName.LOGIN })
}
</script>

<template>
  <div class="admin-layout">
    <header class="admin-layout__header">
      <el-button
        class="admin-layout__toggle"
        :icon="Expand"
        text
        aria-label="開啟選單"
        @click="drawerVisible = true"
      />
      <span class="admin-layout__brand">Blog Admin System</span>
      <div class="admin-layout__user">
        <span>{{ auth.user?.displayName }}</span>
        <el-button link type="primary" :loading="loggingOut" @click="onLogout">登出</el-button>
      </div>
    </header>

    <aside class="admin-layout__sidebar">
      <SideMenu />
    </aside>
    <el-drawer v-model="drawerVisible" direction="ltr" size="240px" title="選單">
      <SideMenu @select="drawerVisible = false" />
    </el-drawer>

    <main class="admin-layout__main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-layout {
  display: grid;
  grid-template: 59px 1fr / 208px minmax(0, 1fr);
  min-height: 100%;
}

.admin-layout__header {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  grid-column: 1 / -1;
  gap: 8px;
  align-items: center;
  padding: 0 24px;
  background: var(--el-bg-color);
}

.admin-layout__header::after {
  position: absolute;
  inset: auto 0 0;
  height: 3px;
  content: '';
  background: var(--app-brand-line);
}

.admin-layout__toggle {
  display: none;
}

.admin-layout__brand {
  font-size: 18px;
  font-weight: 700;
}

.admin-layout__user {
  display: flex;
  gap: 16px;
  align-items: center;
  margin-left: auto;
  font-size: var(--el-font-size-base);
}

.admin-layout__sidebar {
  background: var(--el-bg-color);
  border-right: 1px solid var(--app-border-color);
}

.admin-layout__main {
  box-sizing: border-box;
  width: 100%;
  max-width: 1200px;
  padding: 28px 32px;
}

@media (width < 768px) {
  .admin-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .admin-layout__header {
    padding: 0 12px;
  }

  .admin-layout__toggle {
    display: inline-flex;
    padding: 8px;
    font-size: 20px;
  }

  .admin-layout__brand {
    font-size: 16px;
  }

  .admin-layout__sidebar {
    display: none;
  }

  .admin-layout__main {
    padding: 20px 12px;
  }
}
</style>
