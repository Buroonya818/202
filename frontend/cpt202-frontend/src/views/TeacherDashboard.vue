<template>
  <div class="dashboard-shell teacher-theme">
    <el-container class="dashboard-layout">
      <el-aside width="300px" class="sidebar">
        <div class="brand-card">
          <div class="brand-text">
            <p class="eyebrow">Faculty console</p>
            <h2>Teacher Dashboard</h2>
          </div>
          <div class="brand-badge">T</div>
        </div>

        <el-menu
          class="nav-menu"
          :default-active="activeMenu"
          background-color="transparent"
          text-color="#334155"
          active-text-color="#0f172a"
          router
        >
          <el-menu-item
            v-for="item in menuItems"
            :key="item.index"
            :index="item.route"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <el-container class="content-area">
        <el-header class="topbar">
          <div class="header-copy">
            <p class="eyebrow">Review, coordinate, approve</p>
            <h1>Teacher Workspace</h1>
          </div>

          <div class="header-actions">
            <div class="user-panel">
              <el-icon><UserFilled /></el-icon>
              <div>
                <strong>{{ currentUser }}</strong>
                <span>Supervisor online</span>
              </div>
            </div>
            <el-button class="logout-button" round color="#f59e0b">
              退出登录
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

    <!-- 强制个人信息完善弹窗 -->
    <ProfileCompletionDialog />
  </div>
</template>
<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/stores/user'
import ProfileCompletionDialog from '@/components/ProfileCompletionDialog.vue'
import {
  ChatDotSquare,
  DataAnalysis,
  Document,
  Files,
  Medal,
  Operation,
  UserFilled,
  Search,
  User
} from '@element-plus/icons-vue'

const userStore = useUserStore()
const currentUser = computed(() => userStore.username || '教师用户')
const activeMenu = computed(() => '/teacher/search')

const menuItems = [
  { route: '/teacher/search', label: '智能搜索', icon: Search },
  { route: '/teacher/profile', label: '个人中心', icon: User },
  { route: '/teacher/projects', label: '项目管理', icon: Files },
  { route: '/teacher/resume', label: '简历审核', icon: Document },
  { route: '/teacher/admission', label: '录取管理', icon: Medal },
  { route: '/teacher/team', label: '团队配置', icon: DataAnalysis },
  { route: '/teacher/qa', label: '问答列表', icon: ChatDotSquare },
  { route: '/teacher/advanced', label: '高级设置', icon: Operation }
]
</script>

<style scoped>
.dashboard-shell {
  min-height: 100vh;
  padding: 24px;
  background:
    radial-gradient(circle at top right, rgba(250, 204, 21, 0.18), transparent 24%),
    linear-gradient(145deg, #f8fafc 0%, #fff7ed 42%, #f3f4f6 100%);
}

.dashboard-layout {
  min-height: calc(100vh - 48px);
  overflow: hidden;
  border-radius: 34px;
  background: rgba(255, 252, 248, 0.9);
  box-shadow: 0 28px 70px rgba(120, 53, 15, 0.12);
}

.sidebar {
  padding: 20px;
  background:
    linear-gradient(180deg, rgba(255, 251, 235, 0.95), rgba(255, 237, 213, 0.72));
  border-right: 1px solid rgba(251, 191, 36, 0.18);
}

.brand-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 26px;
  padding: 18px;
  border-radius: 28px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(255, 247, 237, 0.88));
  box-shadow: 0 18px 36px rgba(245, 158, 11, 0.14);
}

.brand-text h2,
.brand-text p,
.header-copy h1,
.header-copy p {
  margin: 0;
}

.brand-badge {
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border-radius: 20px;
  background: linear-gradient(135deg, #f59e0b, #ea580c);
  color: #fff;
  font-size: 1.4rem;
  font-weight: 800;
  box-shadow: 0 12px 24px rgba(234, 88, 12, 0.24);
}

.eyebrow {
  color: #9a3412;
  font-size: 0.82rem;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.brand-text h2 {
  margin-top: 6px;
  color: #1f2937;
  font-size: 1.25rem;
}

.nav-menu {
  border-right: none;
}

:deep(.nav-menu .el-menu-item) {
  height: 58px;
  margin-bottom: 10px;
  border-radius: 20px;
  font-weight: 600;
  transition: all 0.28s ease;
}

:deep(.nav-menu .el-menu-item:hover) {
  background: rgba(251, 191, 36, 0.16);
  transform: translateX(6px);
}

:deep(.nav-menu .el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(251, 191, 36, 0.88), rgba(249, 115, 22, 0.76));
  box-shadow: 0 14px 28px rgba(249, 115, 22, 0.22);
}

.content-area {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.62), rgba(255, 251, 235, 0.9));
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 104px;
  padding: 24px 30px 0;
}

.header-copy h1 {
  margin-top: 8px;
  color: #111827;
  font-size: 2rem;
  font-weight: 800;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-panel {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 14px 28px rgba(120, 53, 15, 0.12);
  color: #1f2937;
}

.user-panel strong,
.user-panel span {
  display: block;
}

.user-panel span {
  margin-top: 2px;
  color: #78716c;
  font-size: 0.82rem;
}

.logout-button {
  padding-inline: 22px;
  color: #1f2937;
  font-weight: 700;
}

.main-content {
  padding: 20px 30px 30px;
}

.content-frame {
  position: relative;
  min-height: calc(100vh - 192px);
  border-radius: 32px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.95), rgba(255, 247, 237, 0.82));
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.95),
    0 18px 40px rgba(120, 53, 15, 0.08);
}

.content-frame::after {
  content: '';
  position: absolute;
  inset: 14px;
  border: 1px dashed rgba(245, 158, 11, 0.25);
  border-radius: 24px;
  pointer-events: none;
}

@media (max-width: 960px) {
  .dashboard-shell {
    padding: 14px;
  }

  .dashboard-layout {
    min-height: calc(100vh - 28px);
  }

  .topbar {
    height: auto;
    padding-top: 22px;
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }

  .header-actions {
    width: 100%;
    justify-content: space-between;
    flex-wrap: wrap;
  }
}
</style>
