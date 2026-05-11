<template>
  <div class="admin-layout">
    <div class="back-link">
      <a @click="$router.push('/admin')" style="color:#999;cursor:pointer;">&larr; 返回列表</a>
    </div>
    <h1 class="page-title">📊 数据分析看板</h1>

    <div v-if="loading" style="text-align:center;padding:60px;color:#999;">加载中...</div>
    <div v-else-if="error" style="text-align:center;padding:60px;color:#ff4d4f;"><p>{{ error }}</p></div>

    <template v-else-if="result">
      <!-- 基础统计 -->
      <div class="stats-grid">
        <div class="card stat-card">
          <div class="stat-value">{{ result.basicStats.totalResponses }}</div>
          <div class="stat-label">📋 总回收数</div>
        </div>
        <div class="card stat-card">
          <div class="stat-value">{{ result.basicStats.validResponses }}</div>
          <div class="stat-label">✅ 有效问卷</div>
        </div>
        <div class="card stat-card">
          <div class="stat-value">{{ result.basicStats.completionRate.toFixed(1) }}%</div>
          <div class="stat-label">📈 完成率</div>
        </div>
        <div class="card stat-card">
          <div class="stat-value">{{ result.basicStats.communityCount }}</div>
          <div class="stat-label">🏘️ 覆盖小区</div>
        </div>
        <div class="card stat-card" style="cursor:pointer;" @click="showRawData = !showRawData">
          <div class="stat-value">{{ result.rawRecords ? result.rawRecords.length : 0 }}</div>
          <div class="stat-label">📝 查看明细 {{ showRawData ? '▲' : '▼' }}</div>
        </div>
      </div>

      <!-- ====== 📊 报告摘要 ====== -->
      <div class="card conclusion-card" v-if="result.conclusion">
        <h3 class="section-title">📊 报告摘要</h3>
        <div class="conclusion-text">{{ result.conclusion }}</div>
      </div>

      <!-- ====== 原始数据明细 ====== -->
      <div class="card" v-if="showRawData && result.rawRecords && result.rawRecords.length">
        <h3 class="section-title">📝 填报明细记录
          <span style="font-size:12px;color:#999;font-weight:400;margin-left:8px;">共{{ result.rawRecords.length }}条记录</span>
        </h3>
        <div class="raw-filter">
          <input v-model="rawSearch" placeholder="搜索社区/答案..." class="search-input" />
          <select v-model="rawCommunityFilter" class="search-select">
            <option value="">全部社区</option>
            <option v-for="c in communities" :key="c" :value="c">{{ c }}</option>
          </select>
        </div>
        <div v-for="(rec, ri) in filteredRecords" :key="ri" class="raw-record">
          <div class="raw-record-header" @click="toggleRecord(ri)">
            <span class="raw-record-id">#{{ rec.id }}</span>
            <span class="raw-record-comm" v-if="rec.community">{{ rec.community }}</span>
            <span class="raw-record-time" v-if="rec.submitTime">{{ rec.submitTime }}</span>
            <span class="raw-record-toggle">{{ expandedRecords[ri] ? '▼' : '▶' }}</span>
          </div>
          <div v-if="expandedRecords[ri]" class="raw-record-detail">
            <div v-for="(val, qi) in rec.answers" :key="qi" class="raw-record-field">
              <span class="raw-field-label">Q{{ parseInt(qi)+1 }}:</span>
              <span class="raw-field-value">{{ formatAnswer(val) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ====== 服务需求热度排行 ====== -->
      <div class="card" v-if="result.demandHeatmap && result.demandHeatmap.length">
        <h3 class="section-title">🔥 服务需求热度排行</h3>
        <div v-for="(item, i) in result.demandHeatmap" :key="i" class="heatmap-bar" @click="goToServiceDetail(item.label)" style="cursor:pointer;">
          <div class="heatmap-label">{{ item.label }}</div>
          <div class="heatmap-track">
            <div class="heatmap-fill" :style="{ width: item.percentage + '%', background: heatColor(item.percentage) }">
              {{ item.count }}人
            </div>
          </div>
          <div class="heatmap-pct">{{ item.percentage }}% &gt;</div>
        </div>
        <div style="margin-top:8px;font-size:12px;color:#999;text-align:center;">🖱️ 点击服务项查看完整填报明细</div>
      </div>

      <!-- ====== 资源配置决策建议 ====== -->
      <div class="card" v-if="result.decisionSuggestions && result.decisionSuggestions.length">
        <h3 class="section-title">💡 资源配置决策建议</h3>
        <div v-for="(d, i) in result.decisionSuggestions" :key="i" class="suggestion-item">
          <div class="sug-top">
            <span class="sug-name">{{ d.serviceName }}</span>
            <span :class="priorityClass(d.priority)" class="priority-tag">{{ d.priority }}</span>
            <span class="sug-pct">{{ d.percentage }}%用户选择</span>
          </div>
          <p class="sug-desc">{{ d.suggestion }}</p>
          <div class="sug-reasoning">
            <span class="sug-reasoning-label">决策依据：</span>
            {{ d.reasoning }}
          </div>
          <div class="sug-detail-grid">
            <div class="sug-detail-item">
              <span class="sug-detail-label">💰 预算估算</span>
              <span class="sug-detail-value">{{ d.budgetEstimate }}</span>
            </div>
            <div class="sug-detail-item">
              <span class="sug-detail-label">📅 月度预算</span>
              <span class="sug-detail-value">{{ d.monthlyBudget }}</span>
            </div>
            <div class="sug-detail-item">
              <span class="sug-detail-label">👥 人员配置</span>
              <span class="sug-detail-value">{{ d.staffRequired }}</span>
            </div>
            <div class="sug-detail-item">
              <span class="sug-detail-label">🏗️ 设施需求</span>
              <span class="sug-detail-value">{{ d.facilityRequired }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ====== 🗣️ 用户反馈痛点排行 ====== -->
      <div class="card" v-if="result.painPointRanking && result.painPointRanking.length">
        <h3 class="section-title">🗣️ 用户反馈痛点排行</h3>
        <div v-for="(item, i) in result.painPointRanking" :key="i" class="heatmap-bar">
          <div class="heatmap-label pain-label">
            <span class="rank-badge" :class="'rank-' + (i+1)">{{ i+1 }}</span>
            {{ item.label }}
          </div>
          <div class="heatmap-track">
            <div class="heatmap-fill" :style="{ width: item.percentage + '%', background: painColor(i) }">
              {{ item.count }}人
            </div>
          </div>
          <div class="heatmap-pct">{{ item.percentage }}%</div>
        </div>
      </div>

      <!-- ====== 不同年龄段需求对比 ====== -->
      <div class="card" v-if="result.demandByAge && result.demandByAge.length">
        <h3 class="section-title">👤 不同年龄段需求对比</h3>
        <div class="comparison-table-wrapper">
          <table class="comparison-table">
            <thead>
              <tr>
                <th class="fix-left">服务项</th>
                <th v-for="age in result.demandByAge" :key="age.ageGroup" class="col-age">
                  {{ age.ageGroup }}<br/><span class="sub-count">{{ age.count }}人</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="svc in allServiceNames" :key="svc">
                <td class="fix-left svc-name clickable-svc" @click="goToServiceDetail(svc)">{{ svc }}</td>
                <td v-for="age in result.demandByAge" :key="age.ageGroup" class="col-data">
                  <div v-if="getAgeDemand(age, svc)" class="age-cell" :style="{ background: heatColorBg(getAgeDemand(age, svc).percentage) }">
                    <span class="age-pct">{{ getAgeDemand(age, svc).percentage }}%</span>
                    <span class="age-count">{{ getAgeDemand(age, svc).count }}人</span>
                  </div>
                  <div v-else class="age-cell na">-</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- ====== 👫 性别需求差异对比 ====== -->
      <div class="card" v-if="result.genderAnalysis && result.genderAnalysis.length">
        <h3 class="section-title">👫 性别需求差异对比</h3>
        <div class="comparison-table-wrapper">
          <table class="comparison-table">
            <thead>
              <tr>
                <th class="fix-left">服务项</th>
                <th v-for="g in result.genderAnalysis" :key="g.gender" class="col-age">
                  {{ g.gender }}<br/><span class="sub-count">{{ g.count }}人</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="svc in allServiceNames" :key="svc">
                <td class="fix-left svc-name clickable-svc" @click="goToServiceDetail(svc)">{{ svc }}</td>
                <td v-for="g in result.genderAnalysis" :key="g.gender" class="col-data">
                  <div v-if="getGenderDemand(g, svc)" class="age-cell" :style="{ background: heatColorBg(getGenderDemand(g, svc).percentage) }">
                    <span class="age-pct">{{ getGenderDemand(g, svc).percentage }}%</span>
                    <span class="age-count">{{ getGenderDemand(g, svc).count }}人</span>
                  </div>
                  <div v-else class="age-cell na">-</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- ====== 🏠 不同居住状态需求分析 ====== -->
      <div class="card" v-if="result.livingStatusAnalysis && result.livingStatusAnalysis.length">
        <h3 class="section-title">🏠 不同居住状态需求分析</h3>
        <div class="living-grid">
          <div v-for="ls in result.livingStatusAnalysis" :key="ls.status" class="living-card">
            <div class="living-header">
              <span class="living-status">{{ ls.status }}</span>
              <span class="living-count">{{ ls.count }}人</span>
            </div>
            <div v-for="(d, di) in ls.demands.slice(0, 5)" :key="di" class="living-demand-row">
              <div class="living-demand-bar">
                <div class="living-demand-fill" :style="{ width: d.percentage + '%', background: heatColor(d.percentage) }"></div>
              </div>
              <div class="living-demand-info">
                <span class="living-demand-label">{{ d.label }}</span>
                <span class="living-demand-pct">{{ d.percentage }}%</span>
              </div>
            </div>
            <div v-if="ls.demands.length > 5" class="living-more">还有{{ ls.demands.length - 5 }}项需求...</div>
          </div>
        </div>
      </div>

      <!-- ====== 各小区需求对比 ====== -->
      <div class="card" v-if="result.demandByCommunity && result.demandByCommunity.length">
        <h3 class="section-title">🏘️ 各小区需求对比</h3>
        <div class="comparison-table-wrapper">
          <table class="comparison-table">
            <thead>
              <tr>
                <th class="fix-left">服务项</th>
                <th v-for="comm in result.demandByCommunity" :key="comm.community" class="col-age">
                  {{ comm.community }}<br/><span class="sub-count">{{ comm.count }}人</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="svc in allServiceNames" :key="svc">
                <td class="fix-left svc-name clickable-svc" @click="goToServiceDetail(svc)">{{ svc }}</td>
                <td v-for="comm in result.demandByCommunity" :key="comm.community" class="col-data">
                  <div v-if="getCommDemand(comm, svc)" class="age-cell" :style="{ background: heatColorBg(getCommDemand(comm, svc).percentage) }">
                    <span class="age-pct">{{ getCommDemand(comm, svc).percentage }}%</span>
                    <span class="age-count">{{ getCommDemand(comm, svc).count }}人</span>
                  </div>
                  <div v-else class="age-cell na">-</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- ====== 💰 用户支付能力分析 ====== -->
      <div class="card" v-if="budgetDist.length || hasPriceSensitivity">
        <h3 class="section-title">💰 用户支付能力分析</h3>

        <!-- 预算分布 -->
        <div v-if="budgetDist.length" class="budget-dist-section">
          <h4 class="sub-section-title">预算分布</h4>
          <div class="budget-dist-grid">
            <div v-for="(br, bi) in budgetDist" :key="bi" class="budget-dist-item">
              <div class="budget-dist-bar-container">
                <div class="budget-dist-bar" :style="{ width: br.percentage + '%', background: segmentColor(bi) }"></div>
              </div>
              <div class="budget-dist-info">
                <span class="budget-dist-range">{{ br.range }}</span>
                <span class="budget-dist-pct">{{ br.percentage }}%</span>
                <span class="budget-dist-count">{{ br.count }}人</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 价格敏感度 -->
        <div v-if="result.priceSensitivity && result.priceSensitivity.length" class="price-section">
          <h4 class="sub-section-title">服务价格敏感度</h4>
          <div class="price-grid">
            <div v-for="(ps, psi) in result.priceSensitivity" :key="psi" class="price-card">
              <div class="price-card-title">{{ ps.serviceName }}</div>
              <div v-for="(opt, oi) in ps.distribution" :key="oi" class="price-row">
                <div class="price-bar-track">
                  <div class="price-bar-fill" :style="{ width: opt.percentage + '%', background: priceColor(oi) }"></div>
                </div>
                <div class="price-info">
                  <span class="price-option">{{ opt.option }}</span>
                  <span class="price-pct">{{ opt.percentage }}%</span>
                  <span class="price-count">{{ opt.count }}人</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ====== 🚨 居家安全隐患排查 ====== -->
      <div class="card" v-if="result.safetyAnalysis">
        <h3 class="section-title">🚨 居家安全隐患排查</h3>
        <div class="safety-container">
          <div class="safety-donut-container">
            <div class="safety-donut" :style="donutStyle">
              <div class="safety-donut-center">
                <span class="safety-center-label">有隐患</span>
                <span class="safety-center-pct">{{ result.safetyAnalysis.hasDanger.percentage }}%</span>
              </div>
            </div>
          </div>
          <div class="safety-stats">
            <div class="safety-stat-item danger">
              <span class="safety-dot" style="background:#ff4d4f;"></span>
              <span class="safety-label">有居家隐患</span>
              <span class="safety-value">{{ result.safetyAnalysis.hasDanger.count }}人</span>
              <span class="safety-pct">{{ result.safetyAnalysis.hasDanger.percentage }}%</span>
            </div>
            <div class="safety-stat-item safe">
              <span class="safety-dot" style="background:#52c41a;"></span>
              <span class="safety-label">无隐患</span>
              <span class="safety-value">{{ result.safetyAnalysis.noDanger.count }}人</span>
              <span class="safety-pct">{{ result.safetyAnalysis.noDanger.percentage }}%</span>
            </div>
            <div class="safety-conclusion" v-if="result.safetyAnalysis.hasDanger.percentage > 30">
              ⚠️ 超过{{ result.safetyAnalysis.hasDanger.percentage }}%的受访者反映存在居家安全隐患，
              建议优先开展适老化安全改造。
            </div>
            <div class="safety-conclusion" v-else>
              ✅ 多数受访者居家安全状况良好，但仍需关注少数存在隐患的家庭。
            </div>
          </div>
        </div>
      </div>

      <!-- ====== 预算拆解 ====== -->
      <div class="card" v-if="result.budgetBreakdown && result.budgetBreakdown.total">
        <h3 class="section-title">💰 预算拆解
          <button class="section-btn" @click="showBudgetDetail = !showBudgetDetail">
            {{ showBudgetDetail ? '收起' : '展开详情' }}
          </button>
        </h3>
        <div class="budget-total-card">
          <div class="budget-total-range">总投资估算：{{ result.budgetBreakdown.total.estimateRange }}</div>
          <div class="budget-total-note">{{ result.budgetBreakdown.total.note || '包含一次性投入和首期运营成本' }}</div>
        </div>
        <div v-if="showBudgetDetail && result.budgetBreakdown.items" class="budget-items">
          <h4 style="margin:12px 0 8px;font-size:14px;">分项预算</h4>
          <div class="budget-bar-container">
            <div
              v-for="(bi, biIdx) in result.budgetBreakdown.items"
              :key="biIdx"
              class="budget-bar-segment"
              :style="{ width: bi.weight + '%', background: segmentColor(biIdx) }"
              :title="bi.category + ': ' + bi.costRange"
            >
              <span v-if="bi.weight > 15" class="budget-bar-label">{{ bi.category }}</span>
            </div>
          </div>
          <div v-for="(bi, biIdx) in result.budgetBreakdown.items" :key="'bi'+biIdx" class="budget-item-row">
            <div class="budget-item-top">
              <span class="budget-item-cat">
                <span class="budget-dot" :style="{ background: segmentColor(biIdx) }"></span>
                {{ bi.category }}
              </span>
              <span class="budget-item-range">{{ bi.costRange }}</span>
              <span class="budget-item-weight">{{ bi.weight }}%</span>
            </div>
            <div class="budget-item-detail" v-if="bi.breakdown">
              <span class="budget-detail-label">费用组成：</span>
              {{ bi.breakdown }}
            </div>
            <div class="budget-item-note" v-if="bi.note">
              <span class="budget-detail-label">备注：</span>
              {{ bi.note }}
            </div>
          </div>
        </div>
        <div v-if="showBudgetDetail && result.budgetBreakdown.reasoning" class="budget-reasoning">
          <h4 style="margin:12px 0 8px;font-size:14px;">预算制定依据</h4>
          <div v-for="(val, key) in result.budgetBreakdown.reasoning" :key="key" class="reasoning-row">
            <span class="reasoning-key">{{ key }}：</span>
            <span class="reasoning-val">{{ val }}</span>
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
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { getAnalysis } from '../../api/index.js'

const route = useRoute()
const result = ref(null)
const loading = ref(true)
const error = ref('')
const showRawData = ref(false)
const showBudgetDetail = ref(false)
const expandedRecords = ref({})
const rawSearch = ref('')
const rawCommunityFilter = ref('')

// ========== 颜色工具函数 ==========
const heatColor = (pct) => {
  if (pct >= 70) return '#ff4d4f'
  if (pct >= 40) return '#faad14'
  return '#52c41a'
}
const heatColorBg = (pct) => {
  if (pct >= 70) return 'rgba(255, 77, 79, 0.12)'
  if (pct >= 40) return 'rgba(250, 173, 20, 0.14)'
  return 'rgba(82, 196, 26, 0.12)'
}
const segmentColor = (idx) => {
  const colors = ['#1890ff', '#52c41a', '#faad14', '#ff4d4f', '#722ed1', '#13c2c2', '#eb2f96', '#fa8c16']
  return colors[idx % colors.length]
}
const painColor = (idx) => {
  const colors = ['#ff4d4f', '#ff7a45', '#ffa940', '#ffc53d', '#fadb14']
  return colors[idx % colors.length]
}
const priceColor = (idx) => {
  const colors = ['#52c41a', '#faad14', '#fa8c16', '#ff4d4f']
  return colors[idx % colors.length]
}
const priorityClass = (p) => ({
  'P0 必须': 'priority-p0',
  'P1 重要': 'priority-p2',
  'P2 可选': 'priority-p2'
}[p] || '')

// ========== 计算属性 ==========
const communities = computed(() => {
  if (!result.value?.rawRecords) return []
  const set = new Set()
  result.value.rawRecords.forEach(r => { if (r.community) set.add(r.community) })
  return [...set]
})
const filteredRecords = computed(() => {
  if (!result.value?.rawRecords) return []
  let list = result.value.rawRecords
  if (rawCommunityFilter.value) list = list.filter(r => r.community === rawCommunityFilter.value)
  if (rawSearch.value) {
    const q = rawSearch.value.toLowerCase()
    list = list.filter(r => {
      if (r.community && r.community.toLowerCase().includes(q)) return true
      if (r.submitTime && r.submitTime.includes(q)) return true
      return Object.values(r.answers || {}).some(v => JSON.stringify(v).toLowerCase().includes(q))
    })
  }
  return list
})
const allServiceNames = computed(() => {
  if (!result.value?.demandHeatmap) return []
  return result.value.demandHeatmap.map(i => i.label)
})
const budgetDist = computed(() => {
  if (!result.value?.budgetDistribution) return []
  return result.value.budgetDistribution
})
const hasPriceSensitivity = computed(() => {
  return result.value?.priceSensitivity && result.value.priceSensitivity.length > 0
})

// ========== 环形饼图样式 ==========
const donutStyle = computed(() => {
  if (!result.value?.safetyAnalysis) return {}
  const pct = result.value.safetyAnalysis.hasDanger.percentage || 0
  const angle = (pct / 100) * 360
  return {
    background: `conic-gradient(#ff4d4f ${angle}deg, #e8e8e8 ${angle}deg)`
  }
})

// ========== 数据查询函数 ==========
const getAgeDemand = (age, svc) => age.demands?.find(d => d.label === svc) || null
const getGenderDemand = (g, svc) => g.demands?.find(d => d.label === svc) || null
const getCommDemand = (comm, svc) => comm.demands?.find(d => d.label === svc) || null

const toggleRecord = (idx) => { expandedRecords.value[idx] = !expandedRecords.value[idx] }
const goToServiceDetail = (service) => {
  const id = route.params.id
  window.open(`/survey/admin/surveys/${id}/analysis/service?service=${encodeURIComponent(service)}`, '_blank')
}
const formatAnswer = (val) => {
  if (val === null || val === undefined) return '-'
  if (Array.isArray(val)) return val.join('、')
  if (typeof val === 'object') return JSON.stringify(val)
  return String(val)
}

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

/* 原始搜索过滤 */
.raw-filter { display: flex; gap: 8px; margin-bottom: 12px; flex-wrap: wrap; }
.search-input { flex: 1; min-width: 160px; padding: 8px 12px; border: 1px solid #d9d9d9; border-radius: 6px; font-size: 13px; outline: none; }
.search-input:focus { border-color: #1890ff; }
.search-select { padding: 8px 12px; border: 1px solid #d9d9d9; border-radius: 6px; font-size: 13px; outline: none; background: #fff; min-width: 120px; }

/* 原始记录 */
.raw-record { border: 1px solid #f0f0f0; border-radius: 8px; margin-bottom: 8px; overflow: hidden; }
.raw-record-header { display: flex; align-items: center; gap: 12px; padding: 10px 14px; cursor: pointer; background: #fafafa; transition: background 0.2s; }
.raw-record-header:hover { background: #f0f0f0; }
.raw-record-id { font-weight: 600; font-size: 13px; color: #333; }
.raw-record-comm { font-size: 12px; color: #1890ff; background: #e6f7ff; padding: 2px 8px; border-radius: 4px; }
.raw-record-time { font-size: 12px; color: #999; margin-left: auto; }
.raw-record-toggle { color: #999; font-size: 11px; }
.raw-record-detail { padding: 8px 14px 12px; border-top: 1px solid #f0f0f0; }
.raw-record-field { display: flex; gap: 8px; padding: 4px 0; font-size: 13px; border-bottom: 1px dashed #f5f5f5; }
.raw-record-field:last-child { border-bottom: none; }
.raw-field-label { color: #999; min-width: 80px; flex-shrink: 0; }
.raw-field-value { color: #333; word-break: break-all; }

/* 决策建议 */
.section-btn { font-size: 12px; color: #1890ff; background: none; border: 1px solid #1890ff; border-radius: 4px; padding: 2px 10px; cursor: pointer; margin-left: 8px; vertical-align: middle; }
.section-btn:hover { background: #e6f7ff; }
.sug-reasoning { margin-top: 8px; font-size: 13px; color: #555; line-height: 1.6; padding: 8px 12px; background: #fffbe6; border-left: 3px solid #faad14; border-radius: 4px; }
.sug-reasoning-label { font-weight: 500; color: #d48806; }
.sug-pct { font-size: 12px; color: #999; font-weight: 400; }
.sug-detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-top: 8px; }
.sug-detail-item { background: #f6f8fa; border-radius: 6px; padding: 8px 10px; }
.sug-detail-label { display: block; font-size: 11px; color: #999; margin-bottom: 2px; }
.sug-detail-value { font-size: 13px; color: #333; }

/* 预算拆解 */
.budget-total-card { background: linear-gradient(135deg, #1890ff, #096dd9); color: #fff; border-radius: 10px; padding: 16px 20px; margin-bottom: 12px; }
.budget-total-range { font-size: 20px; font-weight: 600; }
.budget-total-note { font-size: 13px; margin-top: 4px; opacity: 0.85; }
.budget-bar-container { display: flex; height: 28px; border-radius: 14px; overflow: hidden; margin-bottom: 12px; }
.budget-bar-segment { display: flex; align-items: center; justify-content: center; transition: all 0.3s; min-width: 0; }
.budget-bar-segment:hover { opacity: 0.85; transform: scaleY(1.1); }
.budget-bar-label { font-size: 11px; color: #fff; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; padding: 0 4px; }
.budget-item-row { padding: 8px 0; border-bottom: 1px solid #f0f0f0; }
.budget-item-row:last-child { border-bottom: none; }
.budget-item-top { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.budget-dot { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 4px; }
.budget-item-cat { font-weight: 500; font-size: 14px; min-width: 100px; }
.budget-item-range { font-size: 13px; color: #1890ff; font-weight: 500; }
.budget-item-weight { font-size: 12px; color: #999; margin-left: auto; }
.budget-item-detail, .budget-item-note { margin-top: 4px; font-size: 12px; color: #666; }
.budget-detail-label { color: #999; }
.budget-reasoning { margin-top: 8px; padding: 10px 14px; background: #f6f8fa; border-radius: 8px; }
.reasoning-row { padding: 4px 0; font-size: 13px; }
.reasoning-key { color: #666; font-weight: 500; }
.reasoning-val { color: #333; }

/* 横向对比表格 */
.comparison-table-wrapper { overflow-x: auto; margin-top: 4px; }
.comparison-table { width: 100%; min-width: 400px; border-collapse: separate; border-spacing: 0; font-size: 13px; }
.comparison-table thead th { background: #fafafa; padding: 10px 8px; text-align: center; font-weight: 500; color: #333; border-bottom: 2px solid #e8e8e8; white-space: nowrap; position: sticky; top: 0; z-index: 1; }
.comparison-table tbody td { padding: 8px 6px; text-align: center; border-bottom: 1px solid #f0f0f0; }
.comparison-table tbody tr:hover td { background: #fafafa; }
.comparison-table tbody tr:last-child td { border-bottom: none; }
.fix-left { text-align: left !important; position: sticky; left: 0; background: #fff; z-index: 1; border-right: 1px solid #eee; min-width: 100px; padding-left: 10px !important; }
thead .fix-left { background: #fafafa; }
.svc-name { font-weight: 500; color: #333; }
.clickable-svc { cursor: pointer; transition: color 0.2s; }
.clickable-svc:hover { color: #1890ff; text-decoration: underline; }
.col-age { min-width: 80px; font-size: 12px; line-height: 1.4; }
.sub-count { font-size: 11px; color: #999; font-weight: 400; }
.age-cell { display: inline-flex; flex-direction: column; align-items: center; padding: 4px 10px; border-radius: 6px; min-width: 50px; }
.age-cell.na { color: #ddd; background: transparent; }
.age-pct { font-weight: 600; font-size: 14px; color: #333; }
.age-count { font-size: 11px; color: #888; }

/* 热力条 */
.heatmap-bar { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; padding: 4px 0; transition: all 0.2s; border-radius: 6px; }
.heatmap-bar:hover { background: #f6f8fa; padding: 4px 8px; margin-left: -8px; margin-right: -8px; }
.heatmap-label { width: 120px; font-size: 14px; font-weight: 500; color: #333; flex-shrink: 0; }
.heatmap-track { flex: 1; height: 24px; background: #f0f0f0; border-radius: 12px; overflow: hidden; }
.heatmap-fill { height: 100%; border-radius: 12px; display: flex; align-items: center; padding-left: 10px; font-size: 12px; color: #fff; font-weight: 500; min-width: 20px; transition: width 0.5s; }
.heatmap-pct { width: 50px; font-size: 13px; color: #666; text-align: right; flex-shrink: 0; }

/* 报告摘要 */
.conclusion-card { background: linear-gradient(135deg, #f0f5ff, #e6f7ff); border: 1px solid #91d5ff; }
.conclusion-text { font-size: 14px; line-height: 1.8; color: #333; white-space: pre-line; padding: 8px 4px; }

/* 痛点排行 */
.pain-label { display: flex; align-items: center; gap: 6px; }
.rank-badge { display: inline-flex; align-items: center; justify-content: center; width: 20px; height: 20px; border-radius: 50%; font-size: 11px; font-weight: 600; color: #fff; flex-shrink: 0; }
.rank-1 { background: #ff4d4f; }
.rank-2 { background: #ff7a45; }
.rank-3 { background: #ffa940; }
.rank-4 { background: #ffc53d; color: #333; }
.rank-5 { background: #fadb14; color: #333; }

/* 居住状态卡片 */
.living-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 12px; }
.living-card { background: #fafafa; border: 1px solid #f0f0f0; border-radius: 10px; padding: 14px; transition: box-shadow 0.2s; }
.living-card:hover { box-shadow: 0 2px 8px rgba(0,0,0,0.08); }
.living-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; padding-bottom: 8px; border-bottom: 1px solid #eee; }
.living-status { font-size: 15px; font-weight: 600; color: #333; }
.living-count { font-size: 12px; color: #999; background: #f0f0f0; padding: 2px 8px; border-radius: 10px; }
.living-demand-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.living-demand-bar { flex: 1; height: 18px; background: #f0f0f0; border-radius: 9px; overflow: hidden; }
.living-demand-fill { height: 100%; border-radius: 9px; transition: width 0.5s; min-width: 4px; }
.living-demand-info { display: flex; gap: 6px; align-items: center; min-width: 120px; justify-content: flex-end; }
.living-demand-label { font-size: 12px; color: #555; }
.living-demand-pct { font-size: 11px; color: #999; font-weight: 500; min-width: 35px; text-align: right; }
.living-more { font-size: 11px; color: #999; text-align: center; margin-top: 4px; }

/* 预算分布 */
.sub-section-title { font-size: 13px; font-weight: 500; color: #666; margin: 0 0 8px; }
.budget-dist-section { margin-bottom: 16px; }
.budget-dist-grid { display: flex; flex-direction: column; gap: 8px; }
.budget-dist-item { display: flex; align-items: center; gap: 10px; }
.budget-dist-bar-container { flex: 1; height: 20px; background: #f0f0f0; border-radius: 10px; overflow: hidden; }
.budget-dist-bar { height: 100%; border-radius: 10px; transition: width 0.5s; min-width: 4px; }
.budget-dist-info { display: flex; gap: 8px; align-items: center; min-width: 160px; justify-content: flex-end; }
.budget-dist-range { font-size: 13px; color: #333; min-width: 60px; }
.budget-dist-pct { font-size: 12px; color: #1890ff; font-weight: 500; min-width: 40px; text-align: right; }
.budget-dist-count { font-size: 11px; color: #999; min-width: 30px; text-align: right; }

/* 价格敏感度 */
.price-section { }
.price-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 12px; }
.price-card { background: #fafafa; border: 1px solid #f0f0f0; border-radius: 10px; padding: 14px; }
.price-card-title { font-size: 14px; font-weight: 600; color: #333; margin-bottom: 10px; padding-bottom: 6px; border-bottom: 1px solid #eee; }
.price-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.price-bar-track { flex: 1; height: 18px; background: #f0f0f0; border-radius: 9px; overflow: hidden; }
.price-bar-fill { height: 100%; border-radius: 9px; transition: width 0.5s; min-width: 4px; }
.price-info { display: flex; gap: 6px; align-items: center; min-width: 140px; justify-content: flex-end; }
.price-option { font-size: 12px; color: #555; min-width: 50px; }
.price-pct { font-size: 11px; color: #1890ff; font-weight: 500; min-width: 35px; text-align: right; }
.price-count { font-size: 11px; color: #999; min-width: 30px; text-align: right; }

/* 安全隐患 */
.safety-container { display: flex; align-items: center; gap: 24px; flex-wrap: wrap; }
.safety-donut-container { flex-shrink: 0; }
.safety-donut { width: 120px; height: 120px; border-radius: 50%; position: relative; display: flex; align-items: center; justify-content: center; }
.safety-donut-center { width: 80px; height: 80px; background: #fff; border-radius: 50%; display: flex; flex-direction: column; align-items: center; justify-content: center; }
.safety-center-label { font-size: 11px; color: #999; }
.safety-center-pct { font-size: 20px; font-weight: 700; color: #ff4d4f; }
.safety-stats { flex: 1; min-width: 200px; }
.safety-stat-item { display: flex; align-items: center; gap: 8px; padding: 8px 0; border-bottom: 1px solid #f0f0f0; flex-wrap: wrap; }
.safety-stat-item:last-child { border-bottom: none; }
.safety-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.safety-label { font-size: 14px; color: #333; min-width: 80px; }
.safety-value { font-size: 14px; font-weight: 600; color: #333; min-width: 40px; }
.safety-pct { font-size: 13px; color: #999; min-width: 40px; }
.safety-conclusion { margin-top: 8px; padding: 8px 12px; background: #fffbe6; border-left: 3px solid #faad14; border-radius: 4px; font-size: 13px; color: #555; line-height: 1.6; }

/* 响应式 */
@media (max-width: 768px) {
  .sug-detail-grid { grid-template-columns: 1fr; }
  .budget-total-range { font-size: 17px; }
  .budget-bar-container { height: 22px; }
  .budget-bar-label { font-size: 10px; }
  .raw-record-field { flex-direction: column; gap: 2px; }
  .raw-field-label { min-width: auto; font-size: 11px; }
  .heatmap-label { width: 80px; font-size: 13px; }
  .heatmap-pct { width: 40px; font-size: 12px; }
  .fix-left { min-width: 80px; font-size: 12px; }
  .age-pct { font-size: 12px; }
  .living-grid { grid-template-columns: 1fr; }
  .price-grid { grid-template-columns: 1fr; }
  .safety-container { flex-direction: column; align-items: flex-start; }
  .safety-donut-container { align-self: center; }
}
</style>