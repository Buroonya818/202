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
      path: '/register',
      name: 'register',
      component: () => import('../views/Register.vue')
    },
    {
      path: '/student',
      name: 'student',
      component: () => import('../views/StudentDashboard.vue'),
      redirect: '/student/search',
      children: [
        {
          path: 'search',
          name: 'student-search',
          component: () => import('../views/SearchView.vue')
        },
        {
          path: 'profile',
          name: 'student-profile',
          component: () => import('../views/StudentWelcomeView.vue')
        }
      ]
    },
    {
      path: '/teacher',
      name: 'teacher',
      component: () => import('../views/TeacherDashboard.vue'),
      redirect: '/teacher/search',
      children: [
        {
          path: 'search',
          name: 'teacher-search',
          component: () => import('../views/SearchView.vue')
        },
        {
          path: 'profile',
          name: 'teacher-profile',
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
