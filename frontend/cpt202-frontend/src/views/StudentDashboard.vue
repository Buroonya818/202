<template>
  <div class="dashboard-container">
    <aside class="sidebar">
      <div class="sidebar-top">
        <div class="logo">
          <h1>Projex</h1>
          <p>Student Project Portal</p>
        </div>

        <div class="menu-section">
          <p class="menu-title">MAIN MENU</p>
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
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Search projects, supervisors, skills..."
            @focus="router.push('/student/hall')"
            @keyup.enter="router.push('/student/hall')"
          >
        </div>

        <div class="topbar-right">
          <button type="button" class="icon-btn">
            <el-icon><Bell /></el-icon>
            <span class="dot"></span>
          </button>

          <button type="button" class="icon-btn">
            <el-icon><ChatDotRound /></el-icon>
          </button>

          <div class="profile-box">
            <img :src="avatarImage" alt="avatar">
            <span>{{ userStore.username || 'Hong Xiao' }}</span>
            <el-icon><ArrowDown /></el-icon>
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
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  Bell,
  ChatDotRound,
  Document,
  Files,
  Grid,
  QuestionFilled,
  Search,
  Setting,
  Star,
  User
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import ProfileCompletionDialog from '@/components/ProfileCompletionDialog.vue'
import EmergencyNoticeDialog from '@/components/EmergencyNoticeDialog.vue'
import { useEmergencyNotice } from '@/composables/useEmergencyNotice'
import avatarImage from '../../website_template/student_web/image.png'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const searchQuery = ref('')
const { activeNotice, fetchActiveNotice } = useEmergencyNotice()

const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const menuItems = computed(() => [
  { label: isChinese.value ? '总览' : 'Dashboard', path: '/student/dashboard', icon: Grid },
  { label: isChinese.value ? '项目大厅' : 'Browse Projects', path: '/student/hall', icon: Search },
  { label: isChinese.value ? '我的申请' : 'My Applications', path: '/student/tracker', icon: Files },
  { label: isChinese.value ? '收藏夹' : 'Favorites', path: '/student/favorites', icon: Star },
  { label: isChinese.value ? '面试与录取' : 'Interviews & Offers', path: '/student/offer', icon: Document },
  { label: isChinese.value ? '个人资料' : 'Profile', path: '/student/profile', icon: User },
  { label: isChinese.value ? '支持与问答' : 'Support', path: '/student/support', icon: QuestionFilled },
  { label: isChinese.value ? '设置' : 'Settings', path: '/student/settings', icon: Setting }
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
.dashboard-container {
  width: 100%;
  height: 100vh;
  background: #f5f6fa;
  color: #1f2452;
  font-family: Arial, Helvetica, sans-serif;
}

.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  width: 270px;
  height: 100vh;
  background: #ffffff;
  border-right: 1px solid #ececf2;
  padding: 28px 20px;
  overflow-y: auto;
  z-index: 1000;
}

.sidebar-top {
  display: flex;
  flex-direction: column;
  align-items: stretch;
}

.logo {
  margin-bottom: 28px;
}

.logo h1 {
  margin: 0 0 8px;
  font-size: 40px;
  font-weight: 800;
  color: #111111;
  line-height: 1;
}

.logo p {
  margin: 0;
  font-size: 13px;
  color: #8c90a8;
  font-weight: 600;
}

.menu-section {
  margin-top: 8px;
}

.menu-title {
  margin: 0 0 16px;
  font-size: 13px;
  color: #a0a0ad;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.menu-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.menu-list li {
  margin-bottom: 10px;
}

.menu-btn {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 13px 12px;
  border: none;
  border-radius: 14px;
  background: transparent;
  color: #77788a;
  font: inherit;
  cursor: pointer;
  transition: 0.2s ease;
}

.menu-btn:hover {
  background: #f7f7fb;
  color: #ff6767;
}

.menu-list li.active .menu-btn {
  background: #fff1f1;
  color: #ff6767;
  font-weight: 700;
}

.main-content {
  position: fixed;
  top: 0;
  left: 270px;
  right: 0;
  bottom: 0;
  overflow-y: auto;
  padding: 26px 30px 32px;
  background: #f5f6fa;
}

.topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin-bottom: 26px;
}

.search-box {
  display: flex;
  align-items: center;
  flex: 1;
  max-width: 420px;
  background: #ffffff;
  border: 1px solid #e9e9f1;
  border-radius: 14px;
  padding: 0 16px;
  height: 52px;
}

.search-box .el-icon {
  color: #b1b1be;
  margin-right: 12px;
}

.search-box input {
  width: 100%;
  border: none;
  outline: none;
  font-size: 15px;
  color: #333;
  background: transparent;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.icon-btn {
  position: relative;
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: #ffffff;
  border: 1px solid #ececf3;
  color: #6f738f;
  cursor: pointer;
}

.dot {
  position: absolute;
  top: 9px;
  right: 9px;
  width: 8px;
  height: 8px;
  background: #ff5f5f;
  border-radius: 50%;
}

.profile-box {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #ffffff;
  border: 1px solid #ececf3;
  border-radius: 24px;
  padding: 6px 12px 6px 6px;
}

.profile-box img {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  object-fit: cover;
}

.profile-box span {
  font-weight: 700;
  color: #28305f;
}

.logout-btn {
  padding: 10px 16px;
  border: none;
  border-radius: 12px;
  background: #fff1f1;
  color: #ff6767;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}

@media (max-width: 900px) {
  .sidebar {
    position: relative;
    width: 100%;
    height: auto;
    border-right: none;
    border-bottom: 1px solid #ececf2;
  }

  .main-content {
    position: relative;
    left: 0;
    top: 0;
    right: auto;
    bottom: auto;
    width: 100%;
    overflow: visible;
    padding: 24px 18px 28px;
  }

  .topbar {
    flex-direction: column;
    align-items: stretch;
  }

  .topbar-right {
    justify-content: flex-end;
    flex-wrap: wrap;
  }
}
</style>
