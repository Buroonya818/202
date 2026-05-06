<template>
  <el-drawer v-model="visible" direction="rtl" size="420px" :title="title">
    <div class="notice-list" v-if="items?.length">
      <article v-for="item in items" :key="item.id" class="notice-item">
        <div class="notice-top">
          <div class="notice-heading">
            <div class="pill-row" v-if="item.sourceType === 'EMERGENCY_NOTICE'">
              <span class="notice-pill" :class="String(item.severity || 'INFO').toLowerCase()">{{ item.severity || 'INFO' }}</span>
              <span v-if="item.active" class="notice-pill active">Active</span>
              <span v-if="!item.acknowledged" class="notice-pill unread">Unread</span>
            </div>
            <h4>{{ item.title }}</h4>
          </div>
          <span>{{ formatTime(item.createdAt) }}</span>
        </div>
        <p class="notice-project" v-if="item.projectTitle">{{ item.projectTitle }}</p>
        <p class="notice-message">{{ item.message }}</p>
      </article>
    </div>
    <el-empty v-else description="No notifications" />
  </el-drawer>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  items: { type: Array, default: () => [] },
  title: { type: String, default: 'Notification Center' }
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
</script>

<style scoped>
.notice-list { display: grid; gap: 14px; }
.notice-item { padding: 14px; border: 1px solid #ececf2; border-radius: 16px; background: #fff; }
.notice-top { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; }
.notice-heading { display: grid; gap: 8px; }
.pill-row { display: flex; gap: 8px; flex-wrap: wrap; }
.notice-top h4, .notice-project, .notice-message { margin: 0; }
.notice-top span { color: #8c90a8; font-size: 12px; }
.notice-project { margin-top: 8px; font-weight: 700; color: #243168; }
.notice-message { margin-top: 8px; color: #4d5577; line-height: 1.7; }
.notice-pill {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
}
.notice-pill.info { background: #e8f2ff; color: #2c6acb; }
.notice-pill.warning { background: #fff4e7; color: #b56a1f; }
.notice-pill.critical { background: #ffe8e3; color: #c13c2b; }
.notice-pill.active { background: #eef7ef; color: #2e7d32; }
.notice-pill.unread { background: #fdf0ff; color: #8f3ea8; }
</style>
