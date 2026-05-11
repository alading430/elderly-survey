<template>
  <div class="admin-layout">
    <div class="back-link">
      <a @click="$router.push(`/admin/surveys/${surveyId}/analysis`)" style="color:#999;cursor:pointer;">&larr; 返回分析看板</a>
    </div>

    <div v-if="loading" style="text-align:center;padding:60px;color:#999;">加载中...</div>
    <div v-else-if="error" style="text-align:center;padding:60px;color:#ff4d4f;"><p>{{ error }}</p></div>

    <template v-else>
      <h1 class="page-title">
        <span class="service-tag">{{ serviceName }}</span>
        需求详情
        <span style="font-size:14px;color:#999;font-weight:400;margin-left:8px;">共 {{ count }} 人选择</span>
      </h1>

      <!-- 统计摘要 -->
      <div class="stats-grid" style="margin-bottom:20px;">
        <div class="card stat-card">
          <div class="stat-value">{{ count }}</div>
          <div class="stat-label">选择人数</div>
        </div>
        <div class="card stat-card">
          <div class="stat-value">{{ communities.length }}</div>
          <div class="stat-label">覆盖小区</div>
        </div>
        <div class="card stat-card">
          <div class="stat-value">{{ ageRanges.length }}</div>
          <div class="stat-label">年龄段跨度</div>
        </div>
      </div>

      <!-- 搜索过滤 -->
      <div class="card">
        <div class="raw-filter">
          <input v-model="searchQuery" placeholder="搜索社区/答案..." class="search-input" />
          <select v-model="communityFilter" class="search-select">
            <option value="">全部社区</option>
            <option v-for="c in communities" :key="c" :value="c">{{ c }}</option>
          </select>
        </div>
      </div>

      <!-- 逐条记录 -->
      <div v-for="(rec, ri) in filteredRecords" :key="ri" class="card raw-record-card">
        <div class="raw-record-header" @click="toggleRecord(ri)">
          <span class="raw-record-id">#{{ rec.id }}</span>
          <span class="raw-record-comm" v-if="rec.community">{{ rec.community }}</span>
          <span class="raw-record-time">{{ rec.submitTime || '-' }}</span>
          <span class="raw-record-toggle">{{ expanded[ri] ? '收起 ▲' : '展开 ▼' }}</span>
        </div>
        <div v-if="expanded[ri]" class="raw-record-body">
          <div v-for="(val, qi) in rec.answers" :key="qi" class="answer-row">
            <span class="answer-q">
              Q{{ parseInt(qi) + 1 }}: {{ getQuestionShortTitle(parseInt(qi)) }}
            </span>
            <span class="answer-a">{{ formatValue(val) }}</span>
          </div>
        </div>
      </div>

      <div v-if="!filteredRecords.length" class="card" style="text-align:center;padding:40px;color:#999;">
        没有匹配的记录
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { filterByService } from '../../api/index.js'

const route = useRoute()
const surveyId = route.params.id
const serviceName = ref('')
const count = ref(0)
const records = ref([])
const questions = ref([])
const loading = ref(true)
const error = ref('')
const expanded = ref({})
const searchQuery = ref('')
const communityFilter = ref('')

const toggleRecord = (idx) => {
  expanded.value[idx] = !expanded.value[idx]
}

const communities = computed(() => {
  const set = new Set()
  records.value.forEach(r => { if (r.community) set.add(r.community) })
  return [...set]
})

const ageRanges = computed(() => {
  const set = new Set()
  records.value.forEach(r => {
    const ageKey = Object.keys(r.answers || {}).find(k => {
      const qi = parseInt(k)
      return qi >= 0 && qi < questions.value.length && questions.value[qi]?.title?.includes('年龄段')
    })
    if (ageKey && r.answers[ageKey]) set.add(r.answers[ageKey])
  })
  return [...set]
})

const filteredRecords = computed(() => {
  let list = records.value
  if (communityFilter.value) {
    list = list.filter(r => r.community === communityFilter.value)
  }
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    list = list.filter(r => {
      if (r.community && r.community.toLowerCase().includes(q)) return true
      return Object.values(r.answers || {}).some(v => String(v).toLowerCase().includes(q))
    })
  }
  return list
})

const getQuestionShortTitle = (idx) => {
  const q = questions.value[idx]
  if (!q) return ''
  let t = q.title || ''
  if (t.length > 30) return t.substring(0, 28) + '...'
  return t
}

const formatValue = (val) => {
  if (val === null || val === undefined) return '-'
  if (Array.isArray(val)) return val.join('、')
  if (typeof val === 'object') return JSON.stringify(val)
  return String(val)
}

onMounted(async () => {
  try {
    const svc = route.query.service
    if (!svc) {
      error.value = '缺少服务项参数'
      return
    }
    serviceName.value = svc
    const res = await filterByService(surveyId, svc)
    const data = res.data.data
    records.value = data.records || []
    count.value = data.count || 0
    questions.value = data.questions || []
    // 默认展开所有记录
    records.value.forEach((_, i) => { expanded.value[i] = true })
  } catch (e) {
    error.value = '加载失败: ' + (e.response?.data?.message || e.message)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.back-link { margin-bottom: 16px; }

.service-tag {
  display: inline-block;
  padding: 2px 12px;
  font-size: 14px;
  background: #e6f7ff;
  color: #1890ff;
  border-radius: 4px;
  vertical-align: middle;
  margin-right: 6px;
}

.raw-filter {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.search-input {
  flex: 1;
  min-width: 160px;
  padding: 8px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
  font-size: 13px;
  outline: none;
}
.search-input:focus { border-color: #1890ff; }
.search-select {
  padding: 8px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
  font-size: 13px;
  outline: none;
  background: #fff;
  min-width: 120px;
}

.raw-record-card { margin-bottom: 10px; }

.raw-record-header {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  flex-wrap: wrap;
}
.raw-record-id { font-weight: 600; font-size: 14px; }
.raw-record-comm {
  font-size: 12px;
  color: #1890ff;
  background: #e6f7ff;
  padding: 2px 8px;
  border-radius: 4px;
}
.raw-record-time { font-size: 12px; color: #999; margin-left: auto; }
.raw-record-toggle { font-size: 12px; color: #1890ff; }

.raw-record-body {
  border-top: 1px solid #f0f0f0;
  margin-top: 12px;
  padding-top: 8px;
}
.answer-row {
  display: flex;
  gap: 10px;
  padding: 6px 0;
  border-bottom: 1px dashed #f5f5f5;
  font-size: 13px;
}
.answer-row:last-child { border-bottom: none; }
.answer-q {
  color: #666;
  min-width: 160px;
  flex-shrink: 0;
  font-size: 12px;
}
.answer-a {
  color: #333;
  word-break: break-word;
  flex: 1;
}

@media (max-width: 768px) {
  .answer-row { flex-direction: column; gap: 2px; }
  .answer-q { min-width: auto; font-size: 11px; color: #999; }
}
</style>
