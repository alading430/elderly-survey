import { createRouter, createWebHistory } from 'vue-router'

const routerBase = '/survey/'

const routes = [
  {
    path: '/',
    redirect: '/admin'
  },
  // 管理后台
  {
    path: '/admin',
    name: 'AdminHome',
    component: () => import('../views/admin/Home.vue')
  },
  {
    path: '/admin/surveys/new',
    name: 'CreateSurvey',
    component: () => import('../views/admin/SurveyForm.vue')
  },
  {
    path: '/admin/surveys/:id/edit',
    name: 'EditSurvey',
    component: () => import('../views/admin/SurveyForm.vue')
  },
  {
    path: '/admin/surveys/:id/analysis',
    name: 'SurveyAnalysis',
    component: () => import('../views/admin/SurveyAnalysis.vue')
  },
  // H5 填写页面
  {
    path: '/fill/:id',
    name: 'SurveyFill',
    component: () => import('../views/survey/Fill.vue')
  },
  {
    path: '/fill/:id/success',
    name: 'SurveySuccess',
    component: () => import('../views/survey/Success.vue')
  }
]

const router = createRouter({
  history: createWebHistory(routerBase),
  routes
})

export default router
