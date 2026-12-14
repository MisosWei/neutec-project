<script setup lang="ts">
import { PAGE_SIZES } from '@/consts/pagination'

defineProps<{ page: number; size: number; total: number }>()

const emit = defineEmits<{
  /** 變更頁碼 */
  changePage: [page: number]
  /** 變更每頁筆數 */
  changeSize: [size: number]
}>()
</script>

<template>
  <div v-if="total > 0" class="footer">
    <el-pagination
      class="pagination"
      layout="prev, pager, next, sizes"
      :current-page="page"
      :page-size="size"
      :page-sizes="PAGE_SIZES"
      :total="total"
      @current-change="emit('changePage', $event)"
      @size-change="emit('changeSize', $event)"
    />
    <span class="total">共 {{ total }} 筆</span>
  </div>
</template>

<style scoped>
.footer {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  margin-top: 20px;
}

.pagination {
  grid-column: 2;
}

.pagination :deep(.el-select) {
  width: 72px;
}

.pagination :deep(.el-pagination__sizes) {
  margin-left: 8px;
}

.total {
  justify-self: end;
  font-size: var(--el-font-size-base);
  color: var(--el-text-color-regular);
}

@media (width < 768px) {
  .footer {
    grid-template-columns: auto;
    gap: 8px;
    justify-content: center;
  }

  .pagination {
    grid-column: auto;
  }

  .total {
    justify-self: center;
  }
}
</style>
