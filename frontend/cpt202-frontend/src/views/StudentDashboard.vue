<template>
  <div class="dashboard-shell student-theme">
    <el-container class="dashboard-layout">
      <el-aside width="280px" class="sidebar">
        <div class="brand-card">
          <div class="brand-mark">S</div>
          <div>
            <p class="brand-title">Student Hub</p>
            <p class="brand-subtitle">Module 4 workspace</p>
          </div>
        </div>

        <el-menu
          class="nav-menu"
          :default-active="activeMenu"
          background-color="transparent"
          text-color="#35506b"
          active-text-color="#0f172a"
          @select="handleMenuSelect"
        >
          <el-menu-item
            v-for="item in menuItems"
            :key="item.index"
            :index="item.index"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <el-container class="content-area">
        <el-header class="topbar">
          <div>
            <p class="welcome-tag">Student workflow</p>
            <h1 class="page-title">{{ pageTitle }}</h1>
          </div>

          <div class="header-actions">
            <div class="user-pill">
              <el-icon><UserFilled /></el-icon>
              <span>{{ currentUser }}</span>
            </div>
            <el-button class="logout-button" round type="primary" plain @click="handleLogout">
              Log Out
            </el-button>
          </div>
        </el-header>

        <el-main class="main-content">
          <div class="content-frame">
            <router-view />
          </div>
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup>
import {
  ChatDotRound,
  Collection,
  Compass,
  DocumentChecked,
  Promotion,
  User,
  UserFilled
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menuItems = [
  { index: 'hall', label: 'Project Discovery', icon: Compass },
  { index: 'tracker', label: 'My Requests', icon: DocumentChecked },
  { index: 'profile', label: 'Profile Placeholder', icon: User },
  { index: 'favorites', label: 'Favorites Placeholder', icon: Collection },
  { index: 'offer', label: 'Offer Placeholder', icon: Promotion },
  { index: 'qa', label: 'Q&A Placeholder', icon: ChatDotRound }
]

const currentUser = computed(() => userStore.username || 'Student User')
const activeMenu = computed(() => (route.query.tab === 'requests' ? 'tracker' : 'hall'))
const pageTitle = computed(() => (
  activeMenu.value === 'tracker' ? 'Request Tracking Workspace' : 'Project Discovery Workspace'
))

async function handleMenuSelect(index) {
  if (index === 'hall') {
    await router.push({
      path: '/student',
      query: { ...route.query, tab: 'discover' }
    })
    return
  }

  if (index === 'tracker') {
    await router.push({
      path: '/student',
      query: { ...route.query, tab: 'requests' }
    })
    return
  }

  ElMessage.info('This area is reserved for later modules. Module 4 is fully integrated in Project Discovery and My Requests.')
}

async function handleLogout() {
  userStore.logout()
  await router.push('/login')
}
</script>

<style scoped>
.dashboard-shell {
  min-height: 100vh;
  padding: 20px;
  background:
    radial-gradient(circle at top left, rgba(255, 255, 255, 0.95), transparent 32%),
    linear-gradient(135deg, #eef6ff 0%, #f9fbff 55%, #eef4f8 100%);
}

.dashboard-layout {
  min-height: calc(100vh - 40px);
  border: 1px solid rgba(148, 163, 184, 0.18);
  border-radius: 32px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(24px);
  box-shadow: 0 24px 70px rgba(148, 163, 184, 0.24);
}

.sidebar {
  padding: 22px 18px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.9), rgba(238, 246, 255, 0.88));
  border-right: 1px solid rgba(148, 163, 184, 0.15);
}

.brand-card {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 24px;
  padding: 16px;
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 12px 30px rgba(148, 163, 184, 0.16);
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  border-radius: 18px;
  background: linear-gradient(135deg, #60a5fa, #34d399);
  color: #fff;
  font-size: 1.35rem;
  font-weight: 700;
}

.brand-title,
.brand-subtitle,
.welcome-tag,
.page-title {
  margin: 0;
}

.brand-title {
  color: #0f172a;
  font-size: 1.1rem;
  font-weight: 700;
}

.brand-subtitle {
  margin-top: 4px;
  color: #64748b;
  font-size: 0.88rem;
}

.nav-menu {
  border-right: none;
}

:deep(.nav-menu .el-menu-item) {
  height: 54px;
  margin-bottom: 10px;
  border-radius: 18px;
  font-weight: 600;
  transition: transform 0.25s ease, background-color 0.25s ease, box-shadow 0.25s ease;
}

:deep(.nav-menu .el-menu-item:hover) {
  transform: translateX(4px);
  background: rgba(191, 219, 254, 0.5);
}

:deep(.nav-menu .el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(147, 197, 253, 0.85), rgba(110, 231, 183, 0.72));
  box-shadow: 0 12px 28px rgba(96, 165, 250, 0.24);
}

.content-area {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.5), rgba(248, 250, 252, 0.85));
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 96px;
  padding: 24px 28px 0;
}

.welcome-tag {
  color: #64748b;
  font-size: 0.9rem;
}

.page-title {
  margin-top: 6px;
  color: #0f172a;
  font-size: 1.9rem;
  font-weight: 700;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-pill {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: #1e293b;
  box-shadow: 0 12px 24px rgba(148, 163, 184, 0.16);
}

.logout-button {
  padding-inline: 22px;
}

.main-content {
  padding: 20px 28px 28px;
}

.content-frame {
  min-height: calc(100vh - 184px);
  border: 1px dashed rgba(148, 163, 184, 0.28);
  border-radius: 30px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.92), rgba(239, 246, 255, 0.8));
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

@media (max-width: 960px) {
  .dashboard-shell {
    padding: 12px;
  }

  .dashboard-layout {
    min-height: calc(100vh - 24px);
  }

  .topbar {
    height: auto;
    padding-top: 20px;
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }

  .header-actions {
    width: 100%;
    justify-content: space-between;
    flex-wrap: wrap;
  }
}
</style>
