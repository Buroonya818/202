<template>
  <el-drawer v-model="visible" direction="rtl" size="420px" :title="title">
    <div class="notice-list" v-if="items?.length">
      <article v-for="item in items" :key="item.id" class="notice-item">
        <div class="notice-top">
          <h4>{{ item.title }}</h4>
          <span>{{ formatTime(item.createdAt) }}</span>
        </div>
        <p class="notice-project" v-if="item.projectTitle">{{ item.projectTitle }}</p>
        <p class="notice-message">{{ item.message }}</p>
      </article>
    </div>
    <el-empty v-else description="暂无通知" />
  </el-drawer>
</template>

<script setup>
const props = defineProps({
  modelValue: { type: Boolean, default: false },
  items: { type: Array, default: () => [] },
  title: { type: String, default: '通知中心' }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

function formatTime(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

import { computed } from 'vue'
</script>

<style scoped>
.notice-list { display: grid; gap: 14px; }
.notice-item { padding: 14px; border: 1px solid #ececf2; border-radius: 16px; background: #fff; }
.notice-top { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; }
.notice-top h4, .notice-project, .notice-message { margin: 0; }
.notice-top span { color: #8c90a8; font-size: 12px; }
.notice-project { margin-top: 8px; font-weight: 700; color: #243168; }
.notice-message { margin-top: 8px; color: #4d5577; line-height: 1.7; }
</style>
