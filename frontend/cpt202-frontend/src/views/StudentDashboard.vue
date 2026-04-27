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
        <div class="topbar-right" style="margin-left: auto;">
          <button type="button" class="icon-btn notification-btn" @click="openNotifications">
            <el-icon><Bell /></el-icon>
            <span v-if="studentUnread" class="dot"></span>
          </button>

          <el-dropdown trigger="click">
            <div class="profile-box" style="cursor: pointer;">
              <img :src="avatarSrc" alt="avatar">
              <span>{{ userStore.name || userStore.username || 'Hong Xiao' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/student/profile')"> Profile Settings </el-dropdown-item>
                <el-dropdown-item divided @click="logout" style="color: #ff6767; font-weight: bold;"> Logout </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <router-view />
    </main>

    <ProfileCompletionDialog />
    <EmergencyNoticeDialog :notice="activeNotice" @acknowledged="onAcknowledged" />
    <FlowNotificationDrawer v-model="drawerVisible" :items="studentNotifications" title="学生通知中心" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  Bell,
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
import api from '@/lib/api'
import ProfileCompletionDialog from '@/components/ProfileCompletionDialog.vue'
import EmergencyNoticeDialog from '@/components/EmergencyNoticeDialog.vue'
import FlowNotificationDrawer from '@/components/FlowNotificationDrawer.vue'
import { useEmergencyNotice } from '@/composables/useEmergencyNotice'
import { useFlowNotifications } from '@/composables/useFlowNotifications'
import { DEFAULT_STUDENT_AVATAR, resolveAvatarUrl } from '@/lib/avatar'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const drawerVisible = ref(false)
const { activeNotice, fetchActiveNotice } = useEmergencyNotice()
const { studentNotifications, studentUnread, fetchStudentNotifications, markSeen, markNoticeAcknowledged } = useFlowNotifications()

const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const avatarSrc = computed(() => resolveAvatarUrl(userStore.avatarUrl, DEFAULT_STUDENT_AVATAR))
const menuItems = computed(() => [
  { label: isChinese.value ? '总览' : 'Dashboard', path: '/student/dashboard', icon: Grid },
  { label: isChinese.value ? '项目大厅' : 'Browse Projects', path: '/student/hall', icon: Search },
  { label: isChinese.value ? '我的申请' : 'My Applications', path: '/student/tracker', icon: Files },
  { label: isChinese.value ? '我的在研' : 'Workspace', path: '/student/workspace', icon: Document },
  { label: isChinese.value ? '优秀作品' : 'Past Showcase', path: '/student/showcase', icon: Star },
  { label: isChinese.value ? '个人资料' : 'Profile', path: '/student/profile', icon: User },
  { label: isChinese.value ? '设置' : 'Settings', path: '/student/settings', icon: Setting }
])

let timerId = null

async function logout() {
  try {
    await api.post('/auth/logout')
  } catch (error) {
    console.error('Logout API failed:', error)
  } finally {
    userStore.logout()
    await router.push('/login')
  }
}

function onAcknowledged(noticeId) {
  if (activeNotice.value?.noticeId === noticeId) {
    activeNotice.value = { ...activeNotice.value, acknowledged: true }
  }
  markNoticeAcknowledged(noticeId)
}

async function openNotifications() {
  await fetchStudentNotifications()
  drawerVisible.value = true
  markSeen('student')
}

onMounted(async () => {
  await fetchActiveNotice()
  await fetchStudentNotifications()
  timerId = window.setInterval(() => {
    fetchActiveNotice()
    fetchStudentNotifications()
  }, 60000)
})

onBeforeUnmount(() => {
  if (timerId) window.clearInterval(timerId)
})
</script>

<style scoped src="../../website_template/student_web/dashboard.css"></style>
<style scoped>
.notification-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  z-index: 5;
}
</style>
