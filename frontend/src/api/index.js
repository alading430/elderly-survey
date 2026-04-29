import axios from 'axios'

const api = axios.create({
  baseURL: '/survey/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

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

// 健康
export const ping = () => api.get('/ping')

export default api
