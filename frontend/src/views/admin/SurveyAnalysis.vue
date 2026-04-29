<template>
  <div class="admin-layout">
    <div class="back-link">
      <a href="/admin" style="color:#999;">&larr; 返回列表</a>
    </div>
    <h1 class="page-title">数据分析看板</h1>

    <div v-if="loading" style="text-align:center;padding:60px;color:#999;">加载中...</div>
    <div v-else-if="error" style="text-align:center;padding:60px;color:#ff4d4f;"><p>{{ error }}</p></div>

    <template v-else-if="result">
      <!-- 基础统计 -->
      <div class="stats-grid">
        <div class="card stat-card"><div class="stat-value">{{ result.basicStats.totalResponses }}</div><div class="stat-label">总回收数</div></div>
        <div class="card stat-card"><div class="stat-value">{{ result.basicStats.validResponses }}</div><div class="stat-label">有效问卷</div></div>
        <div class="card stat-card"><div class="stat-value">{{ result.basicStats.completionRate.toFixed(1) }}%</div><div class="stat-label">完成率</div></div>
        <div class="card stat-card"><div class="stat-value">{{ result.basicStats.communityCount }}</div><div class="stat-label">覆盖小区</div></div>
      </div>

      <!-- 需求热度 -->
      <div class="card" v-if="result.demandHeatmap && result.demandHeatmap.length">
        <h3 class="section-title">服务需求热度排行</h3>
        <div v-for="(item, i) in result.demandHeatmap" :key="i" class="heatmap-bar">
          <div class="heatmap-label">{{ item.label }}</div>
          <div class="heatmap-track"><div class="heatmap-fill" :style="{ width: item.percentage + '%', background: heatColor(item.percentage) }">{{ item.count }}人</div></div>
          <div class="heatmap-pct">{{ item.percentage }}%</div>
        </div>
      </div>

      <!-- 决策建议 -->
      <div class="card" v-if="result.decisionSuggestions && result.decisionSuggestions.length">
        <h3 class="section-title">资源配置决策建议</h3>
        <div v-for="(d, i) in result.decisionSuggestions" :key="i" class="suggestion-item">
          <div class="sug-top">
            <span class="sug-name">{{ d.serviceName }}</span>
            <span :class="priorityClass(d.priority)" class="priority-tag">{{ d.priority }}</span>
          </div>
          <p class="sug-desc">{{ d.suggestion }}</p>
          <p class="sug-budget">预算估算：{{ d.budgetEstimate }}</p>
        </div>
      </div>

      <!-- 年龄段分析 -->
      <div class="card" v-if="result.demandByAge && result.demandByAge.length">
        <h3 class="section-title">不同年龄段需求对比</h3>
        <div v-for="(age, ai) in result.demandByAge" :key="ai" class="cross-section">
          <h4 class="cross-title">{{ age.ageGroup }}（{{ age.count }}人）</h4>
          <div v-for="(d, di) in age.demands.slice(0, 5)" :key="di" class="mini-bar">
            <span class="mini-label">{{ d.label }}</span>
            <div class="mini-track"><div class="mini-fill" :style="{ width: d.percentage + '%', background: heatColor(d.percentage) }"></div></div>
            <span class="mini-pct">{{ d.percentage }}%</span>
          </div>
        </div>
      </div>

      <!-- 小区分析 -->
      <div class="card" v-if="result.demandByCommunity && result.demandByCommunity.length">
        <h3 class="section-title">各小区需求对比</h3>
        <div v-for="(comm, ci) in result.demandByCommunity" :key="ci" class="cross-section">
          <h4 class="cross-title">{{ comm.community }}（{{ comm.count }}人）</h4>
          <div v-for="(d, di) in comm.demands.slice(0, 5)" :key="di" class="mini-bar">
            <span class="mini-label">{{ d.label }}</span>
            <div class="mini-track"><div class="mini-fill" :style="{ width: d.percentage + '%', background: heatColor(d.percentage) }"></div></div>
            <span class="mini-pct">{{ d.percentage }}%</span>
          </div>
        </div>
      </div>
    </template>

    <div v-else class="card" style="text-align:center;padding:40px;color:#999;">
      <p>暂无数据，请先发布问卷收集数据</p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getAnalysis } from '../../api/index.js'

const route = useRoute()
const result = ref(null)
const loading = ref(true)
const error = ref('')

const heatColor = (pct) => {
  if (pct >= 70) return '#ff4d4f'
  if (pct >= 40) return '#faad14'
  return '#52c41a'
}

const priorityClass = (p) => ({
  'P0 必须': 'priority-p0',
  'P1 重要': 'priority-p2',
  'P2 可选': 'priority-p2'
}[p] || '')

onMounted(async () => {
  try {
    const res = await getAnalysis(route.params.id)
    result.value = res.data.data
    if (!result.value) error.value = '该问卷暂无分析数据'
  } catch (e) {
    error.value = '加载失败: ' + (e.response?.data?.message || e.message)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.back-link { margin-bottom: 16px; }
.section-title { font-size: 16px; margin-bottom: 16px; }

.suggestion-item {
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
}
.suggestion-item:last-child { border-bottom: none; }
.sug-top { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 6px; }
.sug-name { font-weight: 600; }
.sug-desc { margin-top: 6px; font-size: 13px; color: #666; }
.sug-budget { font-size: 13px; color: #999; margin-top: 4px; }

.priority-tag { display: inline-block; padding: 2px 10px; border-radius: 10px; font-size: 12px; font-weight: 500; white-space: nowrap; }
.priority-p0 { background: #fff1f0; color: #cf1322; }
.priority-p1 { background: #fff7e6; color: #d48806; }
.priority-p2 { background: #f6ffed; color: #389e0d; }

.cross-section { margin-bottom: 16px; }
.cross-title { font-size: 14px; margin-bottom: 8px; }

.mini-bar { display: flex; align-items: center; gap: 6px; margin-bottom: 4px; }
.mini-label { width: 80px; font-size: 12px; color: #666; flex-shrink: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mini-track { flex: 1; height: 16px; background: #f0f0f0; border-radius: 8px; overflow: hidden; }
.mini-fill { height: 100%; border-radius: 8px; min-width: 2px; }
.mini-pct { width: 40px; font-size: 12px; color: #666; text-align: right; flex-shrink: 0; }

@media (max-width: 768px) {
  .mini-label { width: 60px; font-size: 11px; }
  .mini-pct { width: 32px; font-size: 11px; }
  .sug-name { font-size: 14px; }
}
</style>
