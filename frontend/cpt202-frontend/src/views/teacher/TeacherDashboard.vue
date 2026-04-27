<template>
  <div class="teacher-shell">
    <aside class="shell-sidebar">
      <div class="sidebar-top">
        <div class="brand-block">
          <h1>Projex</h1>
          <p>{{ isChinese ? '教师工作台' : 'Teacher Workspace' }}</p>
        </div>

        <nav class="nav-group">
          <p class="nav-title">{{ isChinese ? '导航' : 'Navigation' }}</p>

          <button
            v-for="item in menuItems"
            :key="item.path"
            type="button"
            class="nav-item"
            :class="{ active: isMenuItemActive(item) }"
            @click="router.push(item.path)"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </button>
        </nav>
      </div>
    </aside>

    <main class="shell-main">
      <header class="main-topbar">
        <div class="topbar-left">
          <div class="page-pill">
            <span class="page-pill-dot"></span>
            {{ currentPageLabel }}
          </div>
        </div>

        <div class="topbar-right">
          <button type="button" class="notification-btn" @click="openNotifications">
            <el-icon><Bell /></el-icon>
            <span v-if="teacherUnread" class="dot"></span>
          </button>

          <el-dropdown trigger="click">
            <div class="profile-trigger">
              <div class="profile-avatar">
                {{ (userStore.username || 'T').slice(0, 1).toUpperCase() }}
              </div>
              <div class="profile-text">
                <strong>{{ userStore.username || 'Teacher' }}</strong>
                <span>{{ isChinese ? '教师账号' : 'Teacher account' }}</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </div>

            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/teacher/profile')">
                  {{ isChinese ? '个人资料' : 'Profile' }}
                </el-dropdown-item>
                <el-dropdown-item @click="router.push('/teacher/settings')">
                  {{ isChinese ? '偏好设置' : 'Settings' }}
                </el-dropdown-item>
                <el-dropdown-item divided @click="logout" class="logout-item">
                  {{ isChinese ? '退出登录' : 'Logout' }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <router-view />

      <ProfileCompletionDialog />
      <EmergencyNoticeDialog :notice="activeNotice" @acknowledged="onAcknowledged" />
      <FlowNotificationDrawer v-model="drawerVisible" :items="teacherNotifications" :title="isChinese ? '教师通知中心' : 'Teacher Notification Center'" />
    </main>
  </div>
</template>

<script setup>
    import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
    import { useRoute, useRouter } from 'vue-router'
    import {
      ArrowDown,
      Bell,
      Compass,
      Document,
      PictureFilled,
      Setting,
      TrendCharts,
      Briefcase,
      User
    } from '@element-plus/icons-vue'
    import { useUserStore } from '@/stores/user'
    import ProfileCompletionDialog from '@/components/ProfileCompletionDialog.vue'
    import EmergencyNoticeDialog from '@/components/EmergencyNoticeDialog.vue'
    import FlowNotificationDrawer from '@/components/FlowNotificationDrawer.vue'
    import { useEmergencyNotice } from '@/composables/useEmergencyNotice'
    import { useFlowNotifications } from '@/composables/useFlowNotifications'

    const route = useRoute()
    const router = useRouter()
    const userStore = useUserStore()
    const drawerVisible = ref(false)
    const { activeNotice, fetchActiveNotice } = useEmergencyNotice()
    const { teacherNotifications, teacherUnread, fetchTeacherNotifications, markSeen, markNoticeAcknowledged } = useFlowNotifications()

    const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')

    const menuItems = computed(() => [
      {
        label: isChinese.value ? '仪表盘总览' : 'Dashboard',
        path: '/teacher/dashboard',
        icon: TrendCharts,
        matchPrefix: '/teacher/dashboard'
      },
      {
        label: isChinese.value ? '申请中心' : 'Applications',
        path: '/teacher/applications',
        icon: Document,
        matchPrefix: '/teacher/applications'
      },
      {
        label: isChinese.value ? '浏览项目' : 'Browse Projects',
        path: '/teacher/browse-projects',
        icon: Compass,
        matchPrefix: '/teacher/browse-projects'
      },
      {
        label: isChinese.value ? '往期展厅' : 'Past Showcase',
        path: '/teacher/showcase',
        icon: PictureFilled,
        matchPrefix: '/teacher/showcase'
      },
      {
        label: isChinese.value ? 'Workspace' : 'Workspace',
        path: '/teacher/workspace',
        icon: Briefcase,
        matchPrefix: '/teacher/workspace'
      },
      {
        label: isChinese.value ? '个人资料' : 'Profile',
        path: '/teacher/profile',
        icon: User,
        matchPrefix: '/teacher/profile'
      },
      {
        label: isChinese.value ? '偏好设置' : 'Settings',
        path: '/teacher/settings',
        icon: Setting,
        matchPrefix: '/teacher/settings'
      }
    ])

    function isMenuItemActive(item) {
      return route.path === item.path || route.path.startsWith(`${item.matchPrefix}/`)
    }

    const currentPageLabel = computed(() => {
      const current = menuItems.value.find((item) => isMenuItemActive(item))
      if (current) {
        return current.label
      }
      if (route.path.startsWith('/teacher/projects/')) {
        return isChinese.value ? '项目详情' : 'Project Detail'
      }
      return isChinese.value ? '教师端' : 'Teacher Portal'
    })

    let timerId = null

    async function logout() {
      userStore.logout()
      await router.push('/login')
    }

    function onAcknowledged(noticeId) {
      if (activeNotice.value?.noticeId === noticeId) {
        activeNotice.value = { ...activeNotice.value, acknowledged: true }
      }
      markNoticeAcknowledged(noticeId)
    }

    async function openNotifications() {
      await fetchTeacherNotifications()
      drawerVisible.value = true
      markSeen('teacher')
    }

    onMounted(async () => {
      await fetchActiveNotice()
      await fetchTeacherNotifications()
      timerId = window.setInterval(() => {
        fetchActiveNotice()
        fetchTeacherNotifications()
      }, 60000)
    })

    onBeforeUnmount(() => {
      if (timerId) window.clearInterval(timerId)
    })
</script>

<style scoped>
.teacher-shell {
  --page-bg: #f6f2ec;
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --surface-muted: #f1ebe1;
  --border: #e6ddd0;
  --border-strong: #d9cdbd;

  --text-main: #2f312f;
  --text-strong: #2a2a28;
  --text-muted: #736b61;
  --text-soft: #988d7f;

  --primary: #7a6856;
  --primary-hover: #675746;
  --primary-soft: #efe5d8;

  --danger-soft: #faece8;
  --danger-text: #a24d45;

  --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);

  min-height: 100vh;
  background: linear-gradient(180deg, #f6f2ec 0%, #f2ede6 100%);
  color: var(--text-main);
}

.shell-sidebar {
  position: fixed;
  inset: 0 auto 0 0;
  width: 272px;
  background: rgba(255, 253, 250, 0.96);
  backdrop-filter: blur(8px);
  border-right: 1px solid var(--border);
  padding: 26px 18px 20px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow-y: auto;
}

.brand-block h1 {
  margin: 0 0 6px;
  font-size: 36px;
  line-height: 1;
  font-weight: 800;
  color: var(--text-strong);
  letter-spacing: -0.02em;
}

.brand-block p,
.nav-title {
  margin: 0;
  font-size: 12px;
  color: var(--text-soft);
  letter-spacing: 0.08em;
  text-transform: uppercase;
  font-weight: 700;
}

.nav-group {
  margin-top: 34px;
  display: grid;
  gap: 10px;
}

.nav-item {
  width: 100%;
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-muted);
  border-radius: 14px;
  padding: 13px 14px;
  display: flex;
  align-items: center;
  gap: 12px;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
  transition: 0.18s ease;
}

.nav-item:hover {
  background: var(--surface-soft);
  color: var(--text-strong);
}

.nav-item.active {
  background: var(--primary-soft);
  border-color: var(--border-strong);
  color: var(--primary);
  box-shadow: inset 0 0 0 1px rgba(122, 104, 86, 0.04);
}

.sidebar-note {
  border: 1px solid var(--border);
  background: var(--surface-soft);
  border-radius: 18px;
  padding: 16px;
}

.sidebar-note strong {
  display: block;
  color: var(--text-strong);
  margin-bottom: 6px;
  font-size: 14px;
}

.sidebar-note p {
  margin: 0;
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.65;
}

.shell-main {
  margin-left: 272px;
  min-height: 100vh;
  padding: 24px 28px 30px;
  background: transparent;
}

.main-topbar {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  margin-bottom: 22px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.page-pill {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  height: 44px;
  padding: 0 16px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 999px;
  font-weight: 700;
  color: var(--text-main);
  box-shadow: var(--shadow-soft);
}

.page-pill-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--primary);
}

.notification-btn {
  position: relative;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  border: 1px solid var(--border);
  background: var(--surface);
  color: var(--text-muted);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: var(--shadow-soft);
  transition: 0.18s ease;
}

.notification-btn:hover {
  background: var(--surface-soft);
  color: var(--text-strong);
}

.dot {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #d64545;
  box-shadow: 0 0 0 2px var(--surface);
}

.profile-trigger {
  display: flex;
  align-items: center;
  gap: 12px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
  padding: 10px 14px;
  cursor: pointer;
  color: var(--text-main);
  box-shadow: var(--shadow-soft);
}

.profile-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--surface-soft);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.profile-text {
  display: grid;
  gap: 2px;
}

.profile-text strong {
  font-size: 14px;
  line-height: 1.1;
}

.profile-text span {
  font-size: 12px;
  color: var(--text-soft);
  line-height: 1.1;
}

.logout-item {
  color: var(--danger-text);
  font-weight: 700;
}

@media (max-width: 980px) {
  .shell-sidebar {
    position: relative;
    width: 100%;
    border-right: none;
    border-bottom: 1px solid var(--border);
  }

  .shell-main {
    margin-left: 0;
    padding: 18px;
  }

  .main-topbar {
    flex-direction: column;
    align-items: stretch;
  }

  .profile-trigger {
    justify-content: space-between;
  }
}
</style>
