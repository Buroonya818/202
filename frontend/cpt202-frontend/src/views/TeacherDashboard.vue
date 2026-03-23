<template>
  <div class="dashboard-shell teacher-theme">
    <div class="topbar">
      <div>
        <p class="eyebrow">教师流程</p>
        <h1>教师筛选工作台</h1>
      </div>

      <div class="actions">
        <el-menu class="nav-menu" mode="horizontal" :default-active="activeMenu" router>
          <el-menu-item index="/teacher/profile">教师工作台</el-menu-item>
          <el-menu-item index="/teacher/search">搜索大厅</el-menu-item>
        </el-menu>
        <div class="user-pill">{{ userStore.username || '教师' }}</div>
        <el-button round plain color="#f59e0b" @click="logout">退出登录</el-button>
      </div>
    </div>

    <div class="content-frame">
      <router-view />
    </div>

    <ProfileCompletionDialog />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import ProfileCompletionDialog from '@/components/ProfileCompletionDialog.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const activeMenu = computed(() => route.path.startsWith('/teacher/search') ? '/teacher/search' : '/teacher/profile')

async function logout() {
  userStore.logout()
  await router.push('/login')
}
</script>

<style scoped>
.dashboard-shell {
  min-height: 100vh;
  padding: 22px;
  background:
    radial-gradient(circle at top right, rgba(245, 158, 11, 0.16), transparent 24%),
    linear-gradient(140deg, #fffaf0 0%, #fff7ed 56%, #f8fafc 100%);
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
  gap: 16px;
}

.eyebrow,
.topbar h1 {
  margin: 0;
}

.eyebrow {
  color: #c2410c;
  font-size: 0.78rem;
  letter-spacing: 0.12em;
}

.topbar h1 {
  margin-top: 8px;
  color: #1f2937;
  font-size: 2rem;
}

.actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.nav-menu {
  border-bottom: none;
  background: rgba(255, 255, 255, 0.88);
  border-radius: 999px;
  padding: 0 8px;
}

.user-pill {
  padding: 12px 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.88);
  color: #1f2937;
  box-shadow: 0 12px 24px rgba(120, 53, 15, 0.12);
}

.content-frame {
  min-height: calc(100vh - 120px);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 24px 60px rgba(120, 53, 15, 0.12);
}

@media (max-width: 900px) {
  .topbar {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
