<template>
  <div class="admin-layout">
    <header class="admin-layout__header">Blog Admin</header>
    <main>
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-layout__header {
  padding: 16px;
  font-size: var(--el-font-size-large);
  font-weight: bold;
  background-color: var(--el-bg-color);
  border-bottom: 1px solid var(--el-border-color);
}
</style>
