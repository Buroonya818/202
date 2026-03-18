import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/login'
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/Login.vue')
    },
    {
      path: '/student',
      name: 'student',
      component: () => import('../views/StudentDashboard.vue'),
      children: [
        {
          path: '',
          name: 'student-home',
          component: () => import('../views/StudentWelcomeView.vue')
        }
      ]
    },
    {
      path: '/teacher',
      name: 'teacher',
      component: () => import('../views/TeacherDashboard.vue'),
      children: [
        {
          path: '',
          name: 'teacher-home',
          component: () => import('../views/TeacherWelcomeView.vue')
        }
      ]
    },
    {
      path: '/admin',
      name: 'admin',
      component: () => import('../views/AdminDashboard.vue'),
      children: [
        {
          path: '',
          name: 'admin-home',
          component: () => import('../views/AdminWelcomeView.vue')
        }
      ]
    }
  ]
})

export default router
