<template>
  <div class="dashboard-shell admin-theme">
    <el-container class="dashboard-layout">
      <el-aside width="320px" class="sidebar">
        <div class="brand-card">
          <div>
            <p class="eyebrow">Root access</p>
            <h2>Admin Grid</h2>
          </div>
          <div class="signal-ring">
            <span></span>
          </div>
        </div>

        <el-menu
          class="nav-menu"
          :default-active="activeMenu"
          background-color="transparent"
          text-color="#94a3b8"
          active-text-color="#ecfeff"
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
          <div class="header-copy">
            <p class="eyebrow">Control center / cyber operations</p>
            <h1>Administrator Dashboard</h1>
          </div>

          <div class="header-actions">
            <div class="user-panel">
              <el-icon><UserFilled /></el-icon>
              <div>
                <strong>{{ currentUser }}</strong>
                <span>System authority</span>
              </div>
            </div>
            <el-button class="logout-button" round color="#22d3ee" plain>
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
  </div>
</template>

<script setup>
import {
  Bell,
  Connection,
  Cpu,
  DataLine,
  Lock,
  Monitor,
  SwitchButton,
  UserFilled
} from '@element-plus/icons-vue'

const currentUser = '管理员用户'
const activeMenu = 'screen'

const menuItems = [
  { index: 'screen', label: '实时数据大屏', icon: Monitor },
  { index: 'audit', label: '全局审计日志', icon: DataLine },
  { index: 'recommend', label: '推荐策略配置 (PBI核心)', icon: Cpu },
  { index: 'blind', label: '盲审模式控制 (PBI核心)', icon: Lock },
  { index: 'recruit', label: '二轮招募控制', icon: SwitchButton },
  { index: 'arbitration', label: 'Q&A 内容仲裁', icon: Connection },
  { index: 'broadcast', label: '紧急广播与门户管理', icon: Bell }
]
</script>

<style scoped>
.dashboard-shell {
  min-height: 100vh;
  padding: 18px;
  background:
    radial-gradient(circle at 15% 20%, rgba(34, 211, 238, 0.16), transparent 26%),
    radial-gradient(circle at 85% 10%, rgba(168, 85, 247, 0.16), transparent 24%),
    linear-gradient(135deg, #020617 0%, #0f172a 45%, #111827 100%);
}

.dashboard-layout {
  min-height: calc(100vh - 36px);
  overflow: hidden;
  border: 1px solid rgba(34, 211, 238, 0.22);
  border-radius: 30px;
  background:
    linear-gradient(180deg, rgba(2, 6, 23, 0.94), rgba(15, 23, 42, 0.92));
  box-shadow:
    0 0 0 1px rgba(34, 211, 238, 0.08),
    0 30px 80px rgba(2, 8, 23, 0.65);
}

.sidebar {
  position: relative;
  padding: 20px;
  background:
    linear-gradient(180deg, rgba(3, 7, 18, 0.98), rgba(15, 23, 42, 0.95));
  border-right: 1px solid rgba(34, 211, 238, 0.14);
}

.sidebar::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(34, 211, 238, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(34, 211, 238, 0.05) 1px, transparent 1px);
  background-size: 26px 26px;
  pointer-events: none;
}

.brand-card,
.content-frame,
.user-panel {
  backdrop-filter: blur(18px);
}

.brand-card {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 26px;
  padding: 18px 18px 20px;
  border: 1px solid rgba(34, 211, 238, 0.18);
  border-radius: 24px;
  background: linear-gradient(135deg, rgba(8, 47, 73, 0.42), rgba(76, 29, 149, 0.3));
  box-shadow: inset 0 0 24px rgba(34, 211, 238, 0.08);
}

.eyebrow,
.brand-card h2,
.header-copy h1,
.header-copy p {
  margin: 0;
}

.eyebrow {
  color: #67e8f9;
  font-size: 0.8rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.brand-card h2 {
  margin-top: 8px;
  color: #ecfeff;
  font-size: 1.35rem;
  font-weight: 800;
}

.signal-ring {
  position: relative;
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 1px solid rgba(34, 211, 238, 0.6);
  box-shadow: 0 0 24px rgba(34, 211, 238, 0.24);
}

.signal-ring span {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #22d3ee;
  box-shadow: 0 0 18px rgba(34, 211, 238, 0.9);
}

.nav-menu {
  position: relative;
  z-index: 1;
  border-right: none;
}

:deep(.nav-menu .el-menu-item) {
  height: 58px;
  margin-bottom: 10px;
  border: 1px solid transparent;
  border-radius: 18px;
  font-weight: 600;
  transition: all 0.24s ease;
}

:deep(.nav-menu .el-menu-item:hover) {
  transform: translateX(6px);
  border-color: rgba(34, 211, 238, 0.2);
  background: rgba(8, 145, 178, 0.14);
  box-shadow: inset 0 0 22px rgba(34, 211, 238, 0.05);
}

:deep(.nav-menu .el-menu-item.is-active) {
  border-color: rgba(34, 211, 238, 0.4);
  background: linear-gradient(90deg, rgba(8, 145, 178, 0.22), rgba(91, 33, 182, 0.22));
  box-shadow:
    inset 0 0 28px rgba(34, 211, 238, 0.12),
    0 0 24px rgba(34, 211, 238, 0.12);
}

.content-area {
  background:
    linear-gradient(180deg, rgba(2, 6, 23, 0.35), rgba(15, 23, 42, 0.15));
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 108px;
  padding: 24px 30px 0;
}

.header-copy h1 {
  margin-top: 8px;
  color: #f8fafc;
  font-size: 2rem;
  font-weight: 800;
  text-shadow: 0 0 18px rgba(34, 211, 238, 0.18);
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
  border: 1px solid rgba(34, 211, 238, 0.18);
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.72);
  color: #e2e8f0;
  box-shadow: inset 0 0 24px rgba(34, 211, 238, 0.05);
}

.user-panel strong,
.user-panel span {
  display: block;
}

.user-panel span {
  margin-top: 2px;
  color: #94a3b8;
  font-size: 0.82rem;
}

.logout-button {
  border-color: rgba(34, 211, 238, 0.4);
  color: #cffafe;
}

.main-content {
  padding: 18px 30px 30px;
}

.content-frame {
  position: relative;
  min-height: calc(100vh - 192px);
  overflow: hidden;
  border: 1px solid rgba(34, 211, 238, 0.16);
  border-radius: 28px;
  background:
    linear-gradient(135deg, rgba(15, 23, 42, 0.9), rgba(17, 24, 39, 0.82));
  box-shadow:
    inset 0 0 40px rgba(34, 211, 238, 0.04),
    0 24px 50px rgba(2, 8, 23, 0.35);
}

.content-frame::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(34, 211, 238, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(34, 211, 238, 0.04) 1px, transparent 1px);
  background-size: 28px 28px;
  opacity: 0.8;
  pointer-events: none;
}

.content-frame::after {
  content: 'SYSTEM READY';
  position: absolute;
  top: 18px;
  right: 24px;
  color: rgba(103, 232, 249, 0.72);
  font-size: 0.78rem;
  letter-spacing: 0.18em;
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
    gap: 16px;
  }

  .header-actions {
    width: 100%;
    justify-content: space-between;
    flex-wrap: wrap;
  }
}
</style>
