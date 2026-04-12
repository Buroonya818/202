<template>
  <div class="dashboard-container admin-dashboard">
    <aside class="sidebar">
      <div class="logo">
        <h1>Projex</h1>
        <p>Administration Console</p>
      </div>

      <div class="menu-section">
        <p class="menu-title">ADMIN MENU</p>
        <ul class="menu-list">
          <li v-for="item in menuItems" :key="item.path" :class="{ active: route.path === item.path }">
            <button type="button" class="menu-btn" @click="router.push(item.path)">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
            </button>
          </li>
        </ul>
      </div>
    </aside>

    <main class="main-content">
      <header class="topbar">
        <div class="search-box">
          <el-icon><Search /></el-icon>
          <input type="text" value="System control center" readonly>
        </div>

        <div class="topbar-right">
          <div class="profile-box">
            <span>{{ userStore.username || 'ADMIN' }}</span>
          </div>
          <button type="button" class="logout-btn" @click="logout">Logout</button>
        </div>
      </header>

      <router-view />
      <EmergencyNoticeDialog :notice="activeNotice" @acknowledged="onAcknowledged" />
    </main>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bell, Connection, Document, Lock, Promotion, Search, Setting, SwitchButton, UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useEmergencyNotice } from '@/composables/useEmergencyNotice'
import EmergencyNoticeDialog from '@/components/EmergencyNoticeDialog.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { activeNotice, fetchActiveNotice } = useEmergencyNotice()

const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const menuItems = computed(() => [
  { label: isChinese.value ? '总览' : 'Overview', path: '/admin/overview', icon: Setting },
  { label: isChinese.value ? '账号管理' : 'Accounts', path: '/admin/accounts', icon: UserFilled },
  { label: isChinese.value ? '二轮征集' : 'Second Round', path: '/admin/second-round', icon: SwitchButton },
  { label: isChinese.value ? '盲审设置' : 'Blind Recruiting', path: '/admin/blind-recruiting', icon: Lock },
  { label: isChinese.value ? '问答审核' : 'Q&A Moderation', path: '/admin/qa-moderation', icon: Connection },
  { label: isChinese.value ? '推荐策略' : 'Recommendation', path: '/admin/recommendation', icon: Promotion },
  { label: isChinese.value ? '特殊请求' : 'Special Requests', path: '/admin/special-requests', icon: Bell },
  { label: isChinese.value ? '全局日志' : 'Operation Logs', path: '/admin/logs', icon: Document },
  { label: isChinese.value ? '设置' : 'Settings', path: '/admin/settings', icon: Setting }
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
.dashboard-container { width: 100%; min-height: 100vh; background: #f7f4ef; color: #1f2452; }
.sidebar {
  position: fixed; top: 0; left: 0; width: 280px; height: 100vh; background: #fffdfa;
  border-right: 1px solid #ede4da; padding: 28px 20px; overflow-y: auto;
}
.logo h1 { margin: 0 0 8px; font-size: 40px; font-weight: 800; color: #2c2d52; }
.logo p, .menu-title { margin: 0; color: #948d85; font-size: 13px; font-weight: 700; }
.menu-section { margin-top: 30px; }
.menu-title { margin-bottom: 16px; letter-spacing: 0.4px; }
.menu-list { margin: 0; padding: 0; list-style: none; }
.menu-list li { margin-bottom: 10px; }
.menu-btn {
  width: 100%; display: flex; align-items: center; gap: 14px; padding: 13px 12px; border: none;
  border-radius: 14px; background: transparent; color: #7b7782; font: inherit; cursor: pointer;
}
.menu-btn:hover { background: #f8efe7; color: #d16343; }
.menu-list li.active .menu-btn { background: #fff0e8; color: #d16343; font-weight: 700; }
.main-content {
  margin-left: 280px; min-height: 100vh; padding: 26px 30px 32px;
  background: linear-gradient(180deg, #f7f4ef 0%, #f3efe9 100%);
}
.topbar { display: flex; justify-content: space-between; align-items: center; gap: 20px; margin-bottom: 26px; }
.search-box, .profile-box {
  display: flex; align-items: center; gap: 12px; background: #fff; border: 1px solid #ede4da; border-radius: 14px;
}
.search-box { flex: 1; max-width: 440px; padding: 0 16px; height: 52px; }
.search-box input { width: 100%; border: none; outline: none; background: transparent; color: #6d645d; }
.topbar-right { display: flex; align-items: center; gap: 14px; }
.profile-box { padding: 12px 16px; font-weight: 700; color: #2c2d52; }
.logout-btn {
  padding: 10px 16px; border: none; border-radius: 12px; background: #fff0e8; color: #d35d43;
  font: inherit; font-weight: 700; cursor: pointer;
}
@media (max-width: 900px) {
  .sidebar { position: relative; width: 100%; height: auto; border-right: none; border-bottom: 1px solid #ede4da; }
  .main-content { margin-left: 0; padding: 24px 18px 28px; }
  .topbar { flex-direction: column; align-items: stretch; }
}
</style>
