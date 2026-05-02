import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/login' },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/module1/LoginView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/module1/RegisterView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/student',
      name: 'student',
      component: () => import('@/views/module2/student/StudentDashboard.vue'),
      redirect: '/student/dashboard',
      meta: { requiresAuth: true, roles: ['STUDENT'] },
      children: [
        { path: 'dashboard', name: 'student-dashboard', component: () => import('@/views/module2/student/StudentHomeView.vue') },
        { path: 'hall', name: 'student-hall', component: () => import('@/views/module3/student/StudentHallView.vue') },
        { path: 'projects/:projectCode', name: 'student-project-detail', component: () => import('@/views/module8/shared/StudentProjectDetailView.vue') },
        { path: 'tracker', name: 'student-tracker', component: () => import('@/views/module4/student/StudentTrackerView.vue') },
        { path: 'favorites', name: 'student-favorites', component: () => import('@/views/module3/student/StudentFavoritesView.vue') },
        { path: 'workspace', name: 'student-workspace', component: () => import('@/views/module8/student/StudentWorkspaceView.vue') },
        { path: 'offer', name: 'student-offer', component: () => import('@/views/module4/student/StudentOfferView.vue') },
        { path: 'profile', name: 'student-profile', component: () => import('@/views/module2/student/StudentProfileView.vue') },
        { path: 'settings', name: 'student-settings', component: () => import('../views/StudentSettingsView.vue') },
        { path: 'support', name: 'student-support', component: () => import('../views/StudentSupportView.vue') },
        { path: 'showcase', name: 'student-showcase', component: () => import('@/views/module8/shared/SharedShowcaseView.vue') }
      ]
    },
    {
      path: '/teacher',
      name: 'teacher',
      component: () => import('@/views/module2/teacher/TeacherDashboard.vue'),
      redirect: '/teacher/dashboard',
      meta: { requiresAuth: true, roles: ['TEACHER'] },
      children: [
        { path: 'dashboard', name: 'teacher-dashboard', component: () => import('@/views/module2/teacher/TeacherWelcomeView.vue') },
        {
          path: 'applications',
          name: 'teacher-applications',
          component: () => import('@/views/module5/teacher/TeacherApplicationsView.vue')
        },
        {
          path: 'applications/publish',
          name: 'teacher-application-publish',
          component: () => import('@/views/module6/teacher/TeacherPublishProjectView.vue')
        },
        {
          path: 'applications/interview',
          name: 'teacher-application-interview',
          component: () => import('@/views/module6/teacher/TeacherInterviewView.vue')
        },
        {
          path: 'applications/candidates/:applicationId',
          name: 'teacher-application-candidate',
          component: () => import('@/views/module6/teacher/TeacherCandidateProfileView.vue')
        },
        {
          path: 'projects',
          name: 'teacher-projects',
          redirect: (to) => ({
            path: '/teacher/applications',
            query: { ...to.query }
          })
        },
        { path: 'projects/:projectCode', name: 'teacher-project-detail', component: () => import('@/views/module8/shared/StudentProjectDetailView.vue') },
        { path: 'browse-projects', name: 'teacher-browse-projects', component: () => import('@/views/module3/teacher/TeacherBrowseProjectsView.vue') },
        { path: 'profile', name: 'teacher-profile', component: () => import('@/views/module2/teacher/TeacherProfileView.vue') },
        { path: 'workspace', name: 'teacher-workspace', component: () => import('@/views/module8/teacher/TeacherWorkspaceView.vue') },
        { path: 'workspace/projects/:projectCode', name: 'teacher-workspace-project', component: () => import('@/views/module8/teacher/TeacherWorkspaceProjectView.vue') },
        { path: 'support', name: 'teacher-support', component: () => import('../views/TeacherSupportView.vue') },
        { path: 'settings', name: 'teacher-settings', component: () => import('../views/TeacherSettingsView.vue') },
        { path: 'showcase', name: 'teacher-showcase', component: () => import('@/views/module8/shared/SharedShowcaseView.vue') }
      ]
    },
    {
      path: '/admin',
      name: 'admin',
      component: () => import('@/views/module9/admin/AdminDashboard.vue'),
      redirect: '/admin/overview',
      meta: { requiresAuth: true, roles: ['ADMIN'] },
      children: [
        { path: 'overview', name: 'admin-overview', component: () => import('@/views/module9/admin/AdminWelcomeView.vue') },
        { path: 'accounts', name: 'admin-accounts', component: () => import('@/views/module9/admin/AdminAccountsView.vue') },
        { path: 'second-round', name: 'admin-second-round', component: () => import('@/views/module9/admin/AdminSecondRoundView.vue') },
        { path: 'blind-recruiting', name: 'admin-blind-recruiting', component: () => import('@/views/module9/admin/AdminBlindRecruitingView.vue') },
        { path: 'qa-moderation', name: 'admin-qa-moderation', component: () => import('@/views/module9/admin/AdminQaModerationView.vue') },
        { path: 'recommendation', name: 'admin-recommendation', component: () => import('@/views/module9/admin/AdminRecommendationView.vue') },
        { path: 'special-requests', name: 'admin-special-requests', component: () => import('@/views/module9/admin/AdminSpecialRequestsView.vue') },
        { path: 'logs', name: 'admin-logs', component: () => import('@/views/module9/admin/AdminOperationLogsView.vue') },
        { path: 'settings', name: 'admin-settings', component: () => import('@/views/module9/admin/AdminSettingsView.vue') }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('user-token') || ''
  const rawUserInfo = localStorage.getItem('user-info')
  let identity = ''

  if (rawUserInfo) {
    try {
      const parsed = JSON.parse(rawUserInfo)
      identity = parsed?.identity || ''
    } catch {
      localStorage.removeItem('user-info')
    }
  }

  if (to.meta.requiresAuth && !token) {
    return '/login'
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
