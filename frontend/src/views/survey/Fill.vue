<template>
  <div class="fill-page">
    <!-- 问卷头 -->
    <div class="card" style="margin-bottom:20px;position:sticky;top:0;z-index:10;">
      <h1 style="font-size:20px;font-weight:700;margin-bottom:8px;">{{ survey.title || '问卷加载中...' }}</h1>
      <p style="font-size:14px;color:#666;line-height:1.8;">{{ survey.description }}</p>
      <div class="progress-bar" style="margin-top:12px;">
        <span class="progress-text">已答 {{ answeredCount }} / {{ questions.length }} 题</span>
        <div class="progress-track">
          <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
        </div>
      </div>
    </div>

    <!-- 瀑布流：所有题目一次性展示 -->
    <div v-for="(q, i) in questions" :key="i" class="card question-card" :id="'q_' + i">
      <div class="form-group">
        <div class="form-label">
          <span class="q-num">{{ i + 1 }}.</span> {{ q.title }}
          <span class="required" v-if="q.required">*</span>
        </div>

        <!-- 文本输入 -->
        <div v-if="q.type === 'text'">
          <input v-if="i === 0 || i === 3" v-model="answers[i]" :placeholder="q.title.includes('电话') ? '请输入手机号码' : '请输入您的姓名'" class="waterfall-input" />
          <textarea v-else v-model="answers[i]" placeholder="请输入您的意见..." rows="4" class="waterfall-textarea"></textarea>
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

        <!-- 排序（三项） -->
        <div v-if="q.type === 'rank'">
          <p style="font-size:13px;color:#999;margin-bottom:12px;">请选出您最需要的三项（点击选择，可拖动调整顺序）</p>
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

        <!-- 错误提示 -->
        <p v-if="errors[i]" style="color:#ff4d4f;font-size:13px;margin-top:4px;">
          {{ errors[i] }}
        </p>
      </div>
    </div>

    <!-- 提交按钮 -->
    <div class="card" style="text-align:center;position:sticky;bottom:0;z-index:10;padding:16px;box-shadow:0 -2px 8px rgba(0,0,0,0.08);">
      <button
        class="btn btn-success"
        style="font-size:16px;padding:14px 48px;width:100%;"
        @click="submit"
        :disabled="submitting"
      >
        {{ submitting ? '提交中...' : '提交问卷' }}
      </button>
      <p style="font-size:12px;color:#999;margin-top:8px;">
        ⚠️ 核对无误后点击提交，提交后不可修改
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSurvey, getDefaultTemplate, createSurvey, submitAnswer } from '../../api/index.js'

const route = useRoute()
const router = useRouter()

const survey = ref({})
const questions = ref([])
const answers = ref([])
const errors = ref({})
const submitting = ref(false)
const surveyId = ref(0) // 实际提交到的survey ID

// 排序状态
const rankPools = ref({})
const rankCurrent = ref({})

const answeredCount = computed(() => {
  return questions.value.filter((q, i) => {
    const ans = answers.value[i]
    if (q.type === 'single') return ans != null && ans !== ''
    if (q.type === 'multi') return Array.isArray(ans) && ans.length > 0
    if (q.type === 'rank') return (rankCurrent.value[i] || []).length >= 3
    if (q.type === 'text') return ans != null && ans.trim() !== ''
    return false
  }).length
})

const progressPercent = computed(() => {
  if (!questions.value.length) return 0
  return (answeredCount.value / questions.value.length) * 100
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

const getRankedList = (qi) => rankCurrent.value[qi] || []
const getRankedCount = (qi) => getRankedList(qi).length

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

// 初始化
onMounted(async () => {
  const id = Number(route.params.id) || 0
  surveyId.value = id
  try {
    if (id) {
      const res = await getSurvey(id)
      if (res.data.code === 200 && res.data.data && res.data.data.survey) {
        const data = res.data.data
        survey.value = data.survey
        questions.value = data.questions || []
      } else {
        throw new Error('问卷不存在')
      }
    } else {
      // 加载模板，前端展示用
      const templateRes = await getDefaultTemplate()
      const tpl = templateRes.data.data
      survey.value = {
        title: tpl.title || '社区养老服务需求调研',
        description: tpl.description || '感谢您的参与'
      }
      questions.value = tpl.questions || []
    }

    // 初始化答案数组
    answers.value = questions.value.map(() => null)
    rankPools.value = {}
    rankCurrent.value = {}
    questions.value.forEach((q, i) => {
      if (q.type === 'rank') {
        rankPools.value[i] = [...(q.options || [])]
        rankCurrent.value[i] = []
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

// 验证单个题目
const validateQuestion = (i) => {
  const q = questions.value[i]
  if (!q.required) return true
  const ans = answers.value[i]

  if (q.type === 'single' && !ans) {
    errors.value[i] = '请选择一项'
    return false
  }
  if (q.type === 'multi' && (!Array.isArray(ans) || ans.length === 0)) {
    errors.value[i] = '请至少选择一项'
    return false
  }
  if (q.type === 'rank' && getRankedCount(i) < 3) {
    errors.value[i] = '请至少选择3项并排序'
    return false
  }
  if (q.type === 'text' && (!ans || !ans.trim())) {
    errors.value[i] = '请填写此项'
    return false
  }
  errors.value[i] = null
  return true
}

const submit = async () => {
  // 验证所有必填题
  let firstError = -1
  for (let i = 0; i < questions.value.length; i++) {
    if (!validateQuestion(i)) {
      firstError = i
      break
    }
  }

  if (firstError >= 0) {
    const el = document.getElementById('q_' + firstError)
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
      el.classList.add('error-flash')
      setTimeout(() => el.classList.remove('error-flash'), 1500)
    }
    return
  }

  submitting.value = true
  try {
    let targetSurveyId = surveyId.value

    // 如果是默认模板（surveyId=0），先创建一份问卷
    if (!targetSurveyId) {
      const createRes = await createSurvey({
        title: survey.value.title,
        description: survey.value.description,
        status: 1,
        questions: questions.value.map((q, i) => ({
          type: q.type,
          title: q.title,
          options: q.options || [],
          sortOrder: i,
          required: q.required
        }))
      })
      targetSurveyId = createRes.data.data.id
      surveyId.value = targetSurveyId
    }

    // 构建答案映射 {索引: 值}
    const answerMap = {}
    questions.value.forEach((q, i) => {
      if (q.type === 'rank') {
        answerMap[i] = rankCurrent.value[i] || []
      } else {
        answerMap[i] = answers.value[i]
      }
    })

    await submitAnswer({
      surveyId: targetSurveyId,
      answers: answerMap,
      respondentId: 'anon_' + Date.now(),
      durationSeconds: 0
    })
    router.push(`/survey/${targetSurveyId}/success`)
  } catch (e) {
    alert('提交失败: ' + (e.response?.data?.message || e.message))
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.waterfall-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  font-size: 15px;
  box-sizing: border-box;
  font-family: inherit;
  transition: border-color 0.2s;
}
.waterfall-input:focus {
  border-color: #1677ff;
  outline: none;
  box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.1);
}

.waterfall-textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  box-sizing: border-box;
  resize: vertical;
  transition: border-color 0.2s;
}
.waterfall-textarea:focus {
  border-color: #1677ff;
  outline: none;
  box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.1);
}

.question-card {
  margin-bottom: 16px;
  scroll-margin-top: 16px;
}

.question-card.error-flash {
  animation: errorShake 0.5s ease;
  border-color: #ff4d4f;
}

@keyframes errorShake {
  0%, 100% { transform: translateX(0); }
  10%, 30%, 50%, 70%, 90% { transform: translateX(-4px); }
  20%, 40%, 60%, 80% { transform: translateX(4px); }
}

.q-num {
  color: #1677ff;
  font-weight: 700;
  margin-right: 4px;
}
</style>
