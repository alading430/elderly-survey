<template>
  <div class="fill-page">
    <!-- 问卷头 -->
    <div class="card" style="margin-bottom:20px;">
      <h1 style="font-size:20px;font-weight:700;margin-bottom:8px;">{{ survey.title || '问卷加载中...' }}</h1>
      <p style="font-size:14px;color:#666;line-height:1.8;">{{ survey.description }}</p>
    </div>

    <!-- 进度 -->
    <div class="progress-bar">
      <span class="progress-text">{{ currentIndex + 1 }} / {{ questions.length }}</span>
      <div class="progress-track">
        <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
      </div>
    </div>

    <!-- 每题一屏 -->
    <div v-for="(q, i) in questions" :key="i" v-show="i === currentIndex">
      <div class="card">
        <div class="form-group">
          <div class="form-label">
            {{ q.title }}
            <span class="required" v-if="q.required">*</span>
          </div>

          <!-- 单选 -->
          <div class="form-options" v-if="q.type === 'single'">
            <label
              v-for="(opt, oi) in q.options"
              :key="oi"
              class="option-item"
              :class="{ selected: answers[i] === opt }"
            >
              <input type="radio" :name="'q_' + i" :value="opt" v-model="answers[i]" />
              <span>{{ opt }}</span>
            </label>
          </div>

          <!-- 多选 -->
          <div class="form-options" v-if="q.type === 'multi'">
            <label
              v-for="(opt, oi) in q.options"
              :key="oi"
              class="option-item"
              :class="{ selected: isSelected(i, opt) }"
            >
              <input
                type="checkbox"
                :checked="isSelected(i, opt)"
                @change="toggleMulti(i, opt)"
              />
              <span>{{ opt }}</span>
            </label>
          </div>

          <!-- 排序 -->
          <div v-if="q.type === 'rank'">
            <p style="font-size:13px;color:#999;margin-bottom:12px;">请选出您最需要的三项（点击选择，拖动排序）</p>
            <!-- 已选列表（拖动排序） -->
            <div class="rank-list" v-if="getRankedCount(i) > 0">
              <div
                v-for="(item, ri) in getRankedList(i)"
                :key="ri"
                class="rank-item"
                draggable="true"
                @dragstart="onDragStart($event, i, ri)"
                @dragover.prevent
                @drop="onDrop($event, i, ri)"
                @click="removeRanked(i, item)"
                :title="'移除' + item"
              >
                <div class="rank-num">{{ ri + 1 }}</div>
                <div class="rank-label">{{ item }}</div>
                <span style="color:#999;font-size:12px;margin-left:auto;">✕</span>
              </div>
            </div>
            <!-- 可选项列表 -->
            <div class="pool-list" v-if="getPoolList(i).length > 0">
              <div
                v-for="(opt, oi) in getPoolList(i)"
                :key="oi"
                class="pool-item"
                @click="addRanked(i, opt)"
              >
                <span>+ {{ opt }}</span>
              </div>
            </div>
            <div v-if="getPoolList(i).length === 0 && getRankedCount(i) >= 3" style="text-align:center;color:#52c41a;font-size:14px;margin-top:8px;">
              ✅ 已选3项，可拖动调整排序
            </div>
            <p style="font-size:13px;color:#999;margin-top:8px;">
              已选 {{ getRankedCount(i) }} 项 / 共需3项
              <span v-if="getRankedCount(i) > 0 && getRankedCount(i) < 3" style="color:#faad14;">（还需选 {{ 3 - getRankedCount(i) }} 项）</span>
            </p>
          </div>

          <!-- 文本 -->
          <div v-if="q.type === 'text'">
            <textarea v-model="answers[i]" placeholder="请输入您的意见..." rows="4"></textarea>
          </div>
        </div>

        <!-- 错误提示 -->
        <p v-if="errors[i]" style="color:#ff4d4f;font-size:13px;margin-top:-8px;">
          {{ errors[i] }}
        </p>
      </div>
    </div>

    <!-- 导航按钮 -->
    <div style="display:flex;gap:12px;margin-top:16px;">
      <button
        class="btn btn-outline"
        @click="prevStep"
        :disabled="currentIndex === 0"
        style="flex:1;"
        v-if="currentIndex > 0"
      >
        上一题
      </button>
      <button
        class="btn btn-primary"
        @click="nextStep"
        style="flex:1;"
        v-if="currentIndex < questions.length - 1"
      >
        下一题
      </button>
      <button
        class="btn btn-success"
        @click="submit"
        style="flex:1;"
        :disabled="submitting"
        v-if="currentIndex === questions.length - 1"
      >
        {{ submitting ? '提交中...' : '提交问卷' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSurvey, getDefaultTemplate, submitAnswer } from '../../api/index.js'

const route = useRoute()
const router = useRouter()

const survey = ref({})
const questions = ref([])
const currentIndex = ref(0)
const answers = ref([])
const errors = ref({})
const submitting = ref(false)

// 排序状态：每道排序题的可用选项列表
const rankPools = ref({})
// 排序题目前已选的项目
const rankCurrent = ref({})

const progressPercent = computed(() => {
  if (!questions.value.length) return 0
  return ((currentIndex.value + 1) / questions.value.length) * 100
})

const isSelected = (qi, opt) => {
  const arr = answers.value[qi]
  return Array.isArray(arr) && arr.includes(opt)
}

const toggleMulti = (qi, opt) => {
  if (!Array.isArray(answers.value[qi])) {
    answers.value[qi] = []
  }
  const arr = answers.value[qi]
  const idx = arr.indexOf(opt)
  if (idx >= 0) {
    arr.splice(idx, 1)
  } else {
    arr.push(opt)
  }
}

const getRankedList = (qi) => {
  return rankCurrent.value[qi] || []
}

const getRankedCount = (qi) => {
  return getRankedList(qi).length
}

const getPoolList = (qi) => {
  const pool = rankPools.value[qi] || []
  const selected = new Set(rankCurrent.value[qi] || [])
  return pool.filter(item => !selected.has(item))
}

const addRanked = (qi, opt) => {
  const list = rankCurrent.value[qi] || []
  if (list.length >= 3) return
  rankCurrent.value[qi] = [...list, opt]
}

const removeRanked = (qi, opt) => {
  const list = rankCurrent.value[qi] || []
  rankCurrent.value[qi] = list.filter(item => item !== opt)
}

let dragSourceQi = null
let dragSourceRi = null

const onDragStart = (e, qi, ri) => {
  dragSourceQi = qi
  dragSourceRi = ri
  e.dataTransfer.effectAllowed = 'move'
}

const onDrop = (e, qi, ri) => {
  if (qi !== dragSourceQi) return
  const list = rankCurrent.value[qi] || []
  const item = list.splice(dragSourceRi, 1)[0]
  list.splice(ri, 0, item)
  rankCurrent.value[qi] = [...list]
}

// 初始化数据
onMounted(async () => {
  const id = Number(route.params.id)
  try {
    if (id) {
      // 从实际问卷ID加载
      const res = await getSurvey(id)
      if (res.data.code === 200 && res.data.data && res.data.data.survey) {
        const data = res.data.data
        survey.value = data.survey
        questions.value = data.questions || []
      } else {
        throw new Error('问卷不存在')
      }
    } else {
      // 无ID时回退模板
      const templateRes = await getDefaultTemplate()
      const tpl = templateRes.data.data
      survey.value = {
        title: tpl.title || '社区养老服务需求调研',
        description: tpl.description || '感谢您的参与'
      }
      questions.value = tpl.questions || []
    }

    // 初始化为第0题
    currentIndex.value = 0
    answers.value = questions.value.map(() => null)
    rankPools.value = {}
    rankCurrent.value = {}
    questions.value.forEach((q, i) => {
      if (q.type === 'rank') {
        const pool = [...(q.options || [])]
        rankPools.value[i] = pool
        rankCurrent.value[i] = [] // 初始为空，让用户选
      } else if (q.type === 'multi') {
        answers.value[i] = []
      } else if (q.type === 'text') {
        answers.value[i] = ''
      }
    })
  } catch (e) {
    console.error(e)
    survey.value = { title: '问卷加载失败', description: '请稍后再试' }
  }
})

const validateStep = () => {
  const q = questions.value[currentIndex.value]
  if (!q.required) return true

  const ans = answers.value[currentIndex.value]
  if (q.type === 'single' && !ans) {
    errors.value[currentIndex.value] = '请选择一项'
    return false
  }
  if (q.type === 'multi' && (!Array.isArray(ans) || ans.length === 0)) {
    errors.value[currentIndex.value] = '请至少选择一项'
    return false
  }
  if (q.type === 'rank' && getRankedCount(currentIndex.value) < 3) {
    errors.value[currentIndex.value] = '请至少选择3项并排序'
    return false
  }
  if (q.type === 'text' && (!ans || !ans.trim())) {
    errors.value[currentIndex.value] = '请输入内容'
    return false
  }
  errors.value[currentIndex.value] = null
  return true
}

const nextStep = () => {
  if (!validateStep()) return
  if (currentIndex.value < questions.value.length - 1) {
    currentIndex.value++
  }
}

const prevStep = () => {
  if (currentIndex.value > 0) {
    currentIndex.value--
  }
}

const submit = async () => {
  // 验证所有题目
  let valid = true
  for (let i = 0; i < questions.value.length; i++) {
    currentIndex.value = i
    if (!validateStep()) {
      valid = false
      break
    }
  }
  if (!valid) return

  submitting.value = true
  try {
    // 构建提交数据
    const answerMap = {}
    questions.value.forEach((q, i) => {
      if (q.type === 'rank') {
        answerMap[i] = rankCurrent.value[i] || []
      } else {
        answerMap[i] = answers.value[i]
      }
    })

    await submitAnswer({
      surveyId: route.params.id ? Number(route.params.id) : 0,
      answers: answerMap,
      respondentId: 'anon_' + Date.now(),
      durationSeconds: 0
    })
    router.push(`/fill/${route.params.id}/success`)
  } catch (e) {
    alert('提交失败: ' + (e.response?.data?.message || e.message))
  } finally {
    submitting.value = false
  }
}
</script>
