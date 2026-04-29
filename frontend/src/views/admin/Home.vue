<template>
  <div class="admin-layout">
    <div class="header-actions">
      <h1 class="page-title">问卷管理</h1>
      <button class="btn btn-primary" @click="$router.push('/admin/surveys/new')">+ 新建问卷</button>
    </div>

    <!-- 桌面端表格 -->
    <div class="card desktop-table">
      <table class="data-table" v-if="surveys.length">
        <thead>
          <tr>
            <th style="width:50px;">ID</th>
            <th>标题</th>
            <th>状态</th>
            <th>回收数</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="s in surveys" :key="s.id">
            <td style="color:#999;font-size:12px;">{{ s.id }}</td>
            <td style="font-weight:500;">{{ s.title }}</td>
            <td>
              <span class="status-tag" :class="statusClass(s.status)">
                {{ statusText(s.status) }}
              </span>
            </td>
            <td>{{ s.answerCount || '-' }}</td>
            <td class="td-time">{{ s.createTime }}</td>
            <td>
              <div class="action-btns">
                <button class="btn btn-outline btn-sm" @click="$router.push(`/admin/surveys/${s.id}/edit`)">编辑</button>
                <button class="btn btn-outline btn-sm" @click="toggleStatus(s)">
                  {{ s.status === 1 ? '暂停' : '发布' }}
                </button>
                <button class="btn btn-outline btn-sm" @click="$router.push(`/admin/surveys/${s.id}/analysis`)">分析</button>
                <button class="btn btn-danger btn-sm" @click="handleDelete(s)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 手机端卡片列表 -->
    <div class="mobile-list" v-if="surveys.length">
      <div class="survey-card" v-for="s in surveys" :key="s.id" @click="$router.push(`/admin/surveys/${s.id}/analysis`)">
        <div class="sc-top">
          <span class="sc-id">#{{ s.id }}</span>
          <span class="status-tag" :class="statusClass(s.status)">{{ statusText(s.status) }}</span>
        </div>
        <div class="sc-title">{{ s.title }}</div>
        <div class="sc-meta">
          <span>回收 {{ s.answerCount || 0 }}</span>
          <span class="sc-time">{{ formatTime(s.createTime) }}</span>
        </div>
        <div class="sc-actions" @click.stop>
          <button class="btn btn-outline btn-sm" @click.stop="$router.push(`/admin/surveys/${s.id}/edit`)">编辑</button>
          <button class="btn btn-outline btn-sm" @click.stop="toggleStatus(s)">{{ s.status === 1 ? '暂停' : '发布' }}</button>
          <button class="btn btn-outline btn-sm" @click.stop="$router.push(`/admin/surveys/${s.id}/analysis`)">分析</button>
          <button class="btn btn-danger btn-sm" @click.stop="handleDelete(s)">删除</button>
        </div>
      </div>
    </div>

    <div v-else-if="loading" style="text-align:center;padding:40px;color:#999;">加载中...</div>
    <div v-else style="text-align:center;padding:40px;color:#999;">
      <p>暂无问卷</p>
      <button class="btn btn-primary" style="margin-top:16px;" @click="$router.push('/admin/surveys/new')">创建第一份问卷</button>
    </div>

    <div class="link-bar" v-if="surveys.length > 0">
      <span>填写链接：</span>
      <code>https://bc108.com/survey/fill/{{ surveys[0].id }}</code>
      <a :href="`/survey/fill/${surveys[0].id}`" target="_blank">打开 →</a>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getSurveys, deleteSurvey, updateSurveyStatus } from '../../api/index.js'

const surveys = ref([])
const loading = ref(true)

const formatTime = (t) => {
  if (!t) return ''
  return t.substring(0, 10)
}

onMounted(async () => {
  try {
    const res = await getSurveys()
    surveys.value = res.data.data || []
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})

const statusClass = (s) => ({
  0: 'draft',
  1: 'active',
  2: 'paused',
  3: 'closed'
}[s] || 'draft')

const statusText = (s) => ({
  0: '草稿',
  1: '进行中',
  2: '已暂停',
  3: '已结束'
}[s] || '未知')

const toggleStatus = async (survey) => {
  const newStatus = survey.status === 1 ? 2 : 1
  try {
    await updateSurveyStatus(survey.id, newStatus)
    survey.status = newStatus
  } catch (e) {
    console.error(e)
  }
}

const handleDelete = async (survey) => {
  if (!confirm(`确定删除问卷「${survey.title}」？`)) return
  try {
    await deleteSurvey(survey.id)
    surveys.value = surveys.value.filter(s => s.id !== survey.id)
  } catch (e) {
    console.error(e)
  }
}
</script>

<style scoped>
.header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 12px;
}

.action-btns {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.action-btns .btn-sm {
  padding: 4px 10px;
  font-size: 12px;
}

.td-time {
  font-size: 12px;
  color: #999;
  white-space: nowrap;
}

/* 手机卡片 */
.mobile-list {
  display: none;
}

.survey-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
  cursor: pointer;
  transition: all 0.2s;
}

.survey-card:active {
  transform: scale(0.98);
}

.sc-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.sc-id {
  font-size: 12px;
  color: #999;
}

.sc-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 6px;
}

.sc-meta {
  font-size: 12px;
  color: #999;
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}

.sc-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.sc-actions .btn-sm {
  padding: 6px 12px;
  font-size: 12px;
  flex: 1;
  min-width: 60px;
}

.link-bar {
  margin-top: 16px;
  padding: 12px;
  background: #f6f8fa;
  border-radius: 8px;
  font-size: 13px;
  text-align: center;
}

.link-bar code {
  background: #e8eaed;
  padding: 3px 8px;
  border-radius: 4px;
  color: #333;
  display: inline-block;
  max-width: 100%;
  word-break: break-all;
}

.link-bar a {
  margin-left: 8px;
  color: #1890ff;
}

/* 响应式 */
@media (max-width: 768px) {
  .desktop-table { display: none; }
  .mobile-list { display: block; }
  .link-bar { font-size: 12px; }
  .link-bar code { font-size: 11px; }
}
</style>
