import axios from 'axios'

const api = axios.create({
  baseURL: '/survey/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

// 请求拦截器：自动添加 Basic Auth
api.interceptors.request.use(config => {
  const token = localStorage.getItem('survey_admin_auth')
  if (token) {
    config.headers.Authorization = 'Basic ' + token
  }
  return config
})

// 响应拦截器：401 跳转到登录页
api.interceptors.response.use(
  response => response,
  error => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('survey_admin_auth')
      localStorage.removeItem('survey_admin_user')
      // 避免在填写问卷时被拦截
      if (!window.location.pathname.startsWith('/survey/')) {
        window.location.href = '/survey/admin/login'
      }
    }
    return Promise.reject(error)
  }
)

// 问卷管理
export const getSurveys = () => api.get('/surveys')
export const getSurvey = (id) => api.get(`/surveys/${id}`)
export const createSurvey = (data) => api.post('/surveys', data)
export const updateSurvey = (id, data) => api.put(`/surveys/${id}`, data)
export const deleteSurvey = (id) => api.delete(`/surveys/${id}`)
export const updateSurveyStatus = (id, status) => api.put(`/surveys/${id}`, { status })

// 模板 & 填写
export const getDefaultTemplate = () => api.get('/templates/default')
export const submitAnswer = (data) => api.post('/answers', data)

// 分析
export const getAnalysis = (surveyId) => api.get(`/analysis/${surveyId}`)
export const filterByService = (surveyId, service) => api.get(`/analysis/${surveyId}/filter-service`, { params: { service } })

// 用户管理
export const getMe = () => api.get('/admin/me')
export const listUsers = () => api.get('/admin/users')
export const createUser = (data) => api.post('/admin/users', data)
export const updateUser = (id, data) => api.put(`/admin/users/${id}`, data)
export const deleteUser = (id) => api.delete(`/admin/users/${id}`)
export const changePassword = (data) => api.put('/admin/change-password', data)

// 健康
export const ping = () => api.get('/ping')

export default api
