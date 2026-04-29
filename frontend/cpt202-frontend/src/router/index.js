import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/login' },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/Login.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/Register.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/student',
      name: 'student',
      component: () => import('../views/StudentDashboard.vue'),
      redirect: '/student/dashboard',
      meta: { requiresAuth: true, roles: ['STUDENT'] },
      children: [
        { path: 'dashboard', name: 'student-dashboard', component: () => import('../views/StudentHomeView.vue') },
        { path: 'hall', name: 'student-hall', component: () => import('../views/StudentHallView.vue') },
        { path: 'projects/:projectCode', name: 'student-project-detail', component: () => import('../views/StudentProjectDetailView.vue') },
        { path: 'tracker', name: 'student-tracker', component: () => import('../views/StudentTrackerView.vue') },
        { path: 'favorites', name: 'student-favorites', component: () => import('../views/StudentFavoritesView.vue') },
        { path: 'workspace', name: 'student-workspace', component: () => import('../views/StudentWorkspaceView.vue') },
        { path: 'offer', name: 'student-offer', component: () => import('../views/StudentOfferView.vue') },
        { path: 'profile', name: 'student-profile', component: () => import('../views/StudentProfileView.vue') },
        { path: 'settings', name: 'student-settings', component: () => import('../views/StudentSettingsView.vue') },
        { path: 'support', name: 'student-support', component: () => import('../views/StudentSupportView.vue') },
        { path: 'showcase', name: 'student-showcase', component: () => import('../views/SharedShowcaseView.vue') }
      ]
    },
    {
      path: '/teacher',
      name: 'teacher',
      component: () => import('../views/teacher/TeacherDashboard.vue'),
      redirect: '/teacher/dashboard',
      meta: { requiresAuth: true, roles: ['TEACHER'] },
      children: [
        { path: 'dashboard', name: 'teacher-dashboard', component: () => import('../views/teacher/TeacherWelcomeView.vue') },
        {
          path: 'applications',
          name: 'teacher-applications',
          component: () => import('@/views/teacher/TeacherApplicationsView.vue')
        },
        {
          path: 'applications/publish',
          name: 'teacher-application-publish',
          component: () => import('@/views/teacher/TeacherPublishProjectView.vue')
        },
        {
          path: 'applications/interview',
          name: 'teacher-application-interview',
          component: () => import('@/views/teacher/TeacherInterviewView.vue')
        },
        {
          path: 'applications/candidates/:applicationId',
          name: 'teacher-application-candidate',
          component: () => import('@/views/teacher/TeacherCandidateProfileView.vue')
        },
        {
          path: 'projects',
          name: 'teacher-projects',
          redirect: (to) => ({
            path: '/teacher/applications',
            query: { ...to.query }
          })
        },
        { path: 'projects/:projectCode', name: 'teacher-project-detail', component: () => import('../views/StudentProjectDetailView.vue') },
        { path: 'browse-projects', name: 'teacher-browse-projects', component: () => import('@/views/teacher/TeacherBrowseProjectsView.vue') },
        { path: 'profile', name: 'teacher-profile', component: () => import('@/views/teacher/TeacherProfileView.vue') },
        { path: 'workspace', name: 'teacher-workspace', component: () => import('../views/TeacherWorkspaceView.vue') },
        { path: 'workspace/projects/:projectCode', name: 'teacher-workspace-project', component: () => import('../views/TeacherWorkspaceProjectView.vue') },
        { path: 'support', name: 'teacher-support', component: () => import('../views/TeacherSupportView.vue') },
        { path: 'settings', name: 'teacher-settings', component: () => import('../views/TeacherSettingsView.vue') },
        { path: 'showcase', name: 'teacher-showcase', component: () => import('../views/SharedShowcaseView.vue') }
      ]
    },
    {
      path: '/admin',
      name: 'admin',
      component: () => import('../views/AdminDashboard.vue'),
      redirect: '/admin/overview',
      meta: { requiresAuth: true, roles: ['ADMIN'] },
      children: [
        { path: 'overview', name: 'admin-overview', component: () => import('../views/AdminWelcomeView.vue') },
        { path: 'accounts', name: 'admin-accounts', component: () => import('../views/AdminAccountsView.vue') },
        { path: 'second-round', name: 'admin-second-round', component: () => import('../views/AdminSecondRoundView.vue') },
        { path: 'blind-recruiting', name: 'admin-blind-recruiting', component: () => import('../views/AdminBlindRecruitingView.vue') },
        { path: 'qa-moderation', name: 'admin-qa-moderation', component: () => import('../views/AdminQaModerationView.vue') },
        { path: 'recommendation', name: 'admin-recommendation', component: () => import('../views/AdminRecommendationView.vue') },
        { path: 'special-requests', name: 'admin-special-requests', component: () => import('../views/AdminSpecialRequestsView.vue') },
        { path: 'logs', name: 'admin-logs', component: () => import('../views/AdminOperationLogsView.vue') },
        { path: 'settings', name: 'admin-settings', component: () => import('../views/AdminSettingsView.vue') }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('user-token') || ''
  const rawUserInfo = localStorage.getItem('user-info')
  let identity = ''
  let isProfileComplete = true

  if (rawUserInfo) {
    try {
      const parsed = JSON.parse(rawUserInfo)
      identity = parsed?.identity || ''
      isProfileComplete = !!parsed?.isProfileComplete
    } catch {
      localStorage.removeItem('user-info')
    }
  }

  if (to.meta.requiresAuth && !token) {
    return '/login'
  }

  // Block incomplete-profile students from accessing child routes except dashboard
  if (to.path.startsWith('/student') && to.path !== '/student' && to.path !== '/student/dashboard' && identity === 'STUDENT' && !isProfileComplete) {
    return '/student/dashboard'
  }

  if (to.meta.guestOnly && token) {
    if (identity === 'STUDENT') return '/student'
    if (identity === 'TEACHER') return '/teacher'
    if (identity === 'ADMIN') return '/admin'
  }

  if (to.meta.roles?.length && identity && !to.meta.roles.includes(identity)) {
    if (identity === 'STUDENT') return '/student'
    if (identity === 'TEACHER') return '/teacher'
    if (identity === 'ADMIN') return '/admin'
    return '/login'
  }

  return true
})

export default router
