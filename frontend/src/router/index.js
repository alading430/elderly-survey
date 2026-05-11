import { createRouter, createWebHistory } from 'vue-router'

const routerBase = '/survey/'

const routes = [
  {
    path: '/',
    redirect: '/survey'
  },
  // H5 填写页面（默认首页）
  {
    path: '/survey',
    name: 'SurveyIndex',
    component: () => import('../views/survey/Index.vue')
  },
  {
    path: '/survey/:id',
    name: 'SurveyFill',
    component: () => import('../views/survey/Fill.vue')
  },
  {
    path: '/survey/:id/success',
    name: 'SurveySuccess',
    component: () => import('../views/survey/Success.vue')
  },
  // 登录页
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('../views/admin/Login.vue')
  },
  // 管理后台（需要登录）
  {
    path: '/admin',
    name: 'AdminHome',
    component: () => import('../views/admin/Home.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/admin/surveys/new',
    name: 'CreateSurvey',
    component: () => import('../views/admin/SurveyForm.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/admin/surveys/:id/edit',
    name: 'EditSurvey',
    component: () => import('../views/admin/SurveyForm.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/admin/surveys/:id/analysis',
    name: 'SurveyAnalysis',
    component: () => import('../views/admin/SurveyAnalysis.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/admin/surveys/:id/analysis/service',
    name: 'ServiceDetail',
    component: () => import('../views/admin/ServiceDetail.vue'),
    meta: { requiresAuth: true }
  },
  // 用户管理
  {
    path: '/admin/users',
    name: 'AdminUsers',
    component: () => import('../views/admin/UserList.vue'),
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(routerBase),
  routes
})

// 路由守卫：检查登录状态
router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth) {
    const token = localStorage.getItem('survey_admin_auth')
    if (!token) {
      next('/admin/login')
    } else {
      next()
    }
  } else {
    next()
  }
})

export default router
