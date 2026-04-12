<template>
  <div class="dashboard-container teacher-dashboard">
    <aside class="sidebar">
      <div class="sidebar-top">
        <div class="logo">
          <h1>Projex</h1>
          <p>Teacher Selection Portal</p>
        </div>

        <div class="menu-section">
          <p class="menu-title">TEACHER MENU</p>
          <ul class="menu-list">
            <li v-for="item in menuItems" :key="item.path" :class="{ active: route.path === item.path }">
              <button type="button" class="menu-btn" @click="router.push(item.path)">
                <el-icon><component :is="item.icon" /></el-icon>
                <span>{{ item.label }}</span>
              </button>
            </li>
          </ul>
        </div>
      </div>
    </aside>

    <main class="main-content">
      <header class="topbar">
        <div class="search-box">
          <el-icon><Search /></el-icon>
          <input type="text" value="Teacher dashboard" readonly>
        </div>

        <div class="topbar-right">
          <div class="profile-box">
            <span>{{ userStore.username || 'Teacher' }}</span>
          </div>
          <button type="button" class="logout-btn" @click="logout">Logout</button>
        </div>
      </header>

      <router-view />
    </main>

    <ProfileCompletionDialog />
    <EmergencyNoticeDialog :notice="activeNotice" @acknowledged="onAcknowledged" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Document, FolderOpened, QuestionFilled, Search, Setting, TrendCharts } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import ProfileCompletionDialog from '@/components/ProfileCompletionDialog.vue'
import EmergencyNoticeDialog from '@/components/EmergencyNoticeDialog.vue'
import { useEmergencyNotice } from '@/composables/useEmergencyNotice'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { activeNotice, fetchActiveNotice } = useEmergencyNotice()

const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const menuItems = computed(() => [
  { label: isChinese.value ? '总览' : 'Dashboard', path: '/teacher/dashboard', icon: TrendCharts },
  { label: isChinese.value ? '申请审批' : 'Applications', path: '/teacher/applications', icon: Document },
  { label: isChinese.value ? '项目管理' : 'Projects', path: '/teacher/projects', icon: FolderOpened },
  { label: isChinese.value ? '支持与问答' : 'Support', path: '/teacher/support', icon: QuestionFilled },
  { label: isChinese.value ? '设置' : 'Settings', path: '/teacher/settings', icon: Setting }
])

let timerId = null

async function logout() {
  userStore.logout()
  await router.push('/login')
}

function onAcknowledged(noticeId) {
  if (activeNotice.value?.noticeId === noticeId) {
    activeNotice.value = { ...activeNotice.value, acknowledged: true }
  }
}

onMounted(async () => {
  await fetchActiveNotice()
  timerId = window.setInterval(fetchActiveNotice, 60000)
})

onBeforeUnmount(() => {
  if (timerId) window.clearInterval(timerId)
})
</script>

<style scoped>
.dashboard-container { width: 100%; min-height: 100vh; background: #fbf7f2; color: #1f2452; }
.sidebar {
  position: fixed; top: 0; left: 0; width: 270px; height: 100vh; background: #fffdf9;
  border-right: 1px solid #efe7db; padding: 28px 20px; overflow-y: auto;
}
.logo h1 { margin: 0 0 8px; font-size: 40px; font-weight: 800; color: #3b2b20; }
.logo p, .menu-title { margin: 0; color: #9a8a7a; font-size: 13px; font-weight: 700; }
.menu-section { margin-top: 32px; }
.menu-title { margin-bottom: 16px; letter-spacing: 0.4px; }
.menu-list { margin: 0; padding: 0; list-style: none; }
.menu-list li { margin-bottom: 10px; }
.menu-btn {
  width: 100%; display: flex; align-items: center; gap: 14px; padding: 13px 12px; border: none;
  border-radius: 14px; background: transparent; color: #7f756a; font: inherit; cursor: pointer;
}
.menu-btn:hover { background: #faf1e7; color: #d36d45; }
.menu-list li.active .menu-btn { background: #fff0e8; color: #d35d43; font-weight: 700; }
.main-content {
  margin-left: 270px; min-height: 100vh; padding: 26px 30px 32px;
  background: linear-gradient(180deg, #fbf7f2 0%, #f7f2ec 100%);
}
.topbar { display: flex; justify-content: space-between; align-items: center; gap: 20px; margin-bottom: 26px; }
.search-box, .profile-box {
  display: flex; align-items: center; gap: 12px; background: #fff; border: 1px solid #ede4da; border-radius: 14px;
}
.search-box { flex: 1; max-width: 420px; padding: 0 16px; height: 52px; }
.search-box input { width: 100%; border: none; outline: none; background: transparent; color: #6d645d; }
.topbar-right { display: flex; align-items: center; gap: 14px; }
.profile-box { padding: 12px 16px; font-weight: 700; color: #3b2b20; }
.logout-btn {
  padding: 10px 16px; border: none; border-radius: 12px; background: #fff0e8; color: #d35d43;
  font: inherit; font-weight: 700; cursor: pointer;
}
@media (max-width: 900px) {
  .sidebar { position: relative; width: 100%; height: auto; border-right: none; border-bottom: 1px solid #efe7db; }
  .main-content { margin-left: 0; padding: 24px 18px 28px; }
  .topbar { flex-direction: column; align-items: stretch; }
}
</style>
