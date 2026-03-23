<template>
  <div class="dashboard-shell student-theme">
    <div class="topbar">
      <div>
        <p class="eyebrow">学生流程</p>
        <h1>学生申请工作台</h1>
      </div>

      <div class="actions">
        <div class="user-pill">{{ userStore.username || '学生' }}</div>
        <el-button round plain type="primary" @click="logout">退出登录</el-button>
      </div>
    </div>

    <div class="content-frame">
      <router-view />
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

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
    radial-gradient(circle at top left, rgba(56, 189, 248, 0.16), transparent 24%),
    linear-gradient(140deg, #eef6ff 0%, #f8fbff 58%, #eff6ff 100%);
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.eyebrow,
.topbar h1 {
  margin: 0;
}

.eyebrow {
  color: #0284c7;
  font-size: 0.78rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.topbar h1 {
  margin-top: 8px;
  color: #0f172a;
  font-size: 2rem;
}

.actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-pill {
  padding: 12px 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.86);
  color: #1e293b;
  box-shadow: 0 12px 24px rgba(148, 163, 184, 0.14);
}

.content-frame {
  min-height: calc(100vh - 120px);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 24px 60px rgba(148, 163, 184, 0.18);
}

@media (max-width: 900px) {
  .topbar {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }
}
</style>
