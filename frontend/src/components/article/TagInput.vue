<script setup lang="ts">
import { ref } from 'vue'

import { searchTags } from '@/services/tag-service'

const MAX_LOOKUP = 50

const model = defineModel<string[]>({ required: true })

const keyword = ref('')

/** 是否為相同的標籤，不分大小寫 */
const isSame = (a: string, b: string) => a.toLowerCase() === b.toLowerCase()

/** 標籤是否已加入 */
const isAdded = (name: string) => model.value.some((tag) => isSame(tag, name))

/** 查詢既有標籤，失敗時視為沒有符合的標籤 */
const findTags = async (name: string, limit?: number): Promise<string[]> => {
  try {
    return (await searchTags(name, limit)).map((tag) => tag.name)
  } catch {
    return []
  }
}

/** 建議尚未加入的標籤 */
const suggest = async (input: string, show: (items: { value: string }[]) => void) => {
  const names = await findTags(input.trim())
  show(names.filter((name) => !isAdded(name)).map((value) => ({ value })))
}

/** 加入標籤；已有相同標籤時忽略，既有標籤換成原本的寫法 */
const add = async (input: string) => {
  const name = input.trim()
  keyword.value = ''
  if (!name || isAdded(name)) {
    return
  }
  model.value = [...model.value, name]

  const existing = (await findTags(name, MAX_LOOKUP)).find((tag) => isSame(tag, name))
  if (existing && existing !== name) {
    model.value = model.value.map((tag) => (tag === name ? existing : tag))
  }
}

/** 移除標籤 */
const remove = (name: string) => {
  model.value = model.value.filter((tag) => tag !== name)
}

/** 輸入法選字時的 Enter 不加入標籤 */
const ignoreComposingEnter = (event: KeyboardEvent) => {
  if (event.isComposing || event.keyCode === 229) {
    event.stopPropagation()
  }
}
</script>

<template>
  <div class="tag-input">
    <div v-if="model.length" class="tag-input__tags">
      <el-tag v-for="tag in model" :key="tag" closable @close="remove(tag)">
        {{ tag }}
      </el-tag>
    </div>
    <div @keydown.enter.capture="ignoreComposingEnter" @keydown.enter.prevent>
      <el-autocomplete
        v-model="keyword"
        class="tag-input__field"
        name="tag"
        placeholder="輸入後按 Enter 新增，或選擇既有標籤"
        :fetch-suggestions="suggest"
        select-when-unmatched
        @select="add($event.value)"
      />
    </div>
  </div>
</template>

<style scoped>
.tag-input {
  width: 100%;
}

.tag-input__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.tag-input__tags .el-tag {
  max-width: 100%;
}

.tag-input__field {
  width: 100%;
}
</style>
