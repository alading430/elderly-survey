<template>
  <div class="admin-layout">
    <div class="back-link">
      <a href="/admin">&larr; 返回列表</a>
    </div>
    <h1 class="page-title">{{ isEdit ? '编辑问卷' : '新建问卷' }}</h1>

    <!-- 问卷基本信息 -->
    <div class="card">
      <div class="form-group">
        <label class="form-label">问卷标题 <span class="required">*</span></label>
        <input v-model="form.title" class="input-field" placeholder="例如：社区养老服务需求调研" />
      </div>
      <div class="form-group">
        <label class="form-label">问卷说明</label>
        <textarea v-model="form.description" placeholder="请简单介绍问卷的目的和意义" rows="3"></textarea>
      </div>
      <div class="form-group">
        <label class="form-label">问卷状态</label>
        <select v-model="form.status" class="input-field">
          <option :value="0">草稿</option>
          <option :value="1">进行中</option>
        </select>
      </div>
    </div>

    <!-- 题目列表 -->
    <div class="card question-card" v-for="(q, i) in form.questions" :key="i">
      <div class="q-header">
        <h3>题目 {{ i + 1 }}</h3>
        <button class="btn btn-danger btn-sm" @click="removeQuestion(i)">删除</button>
      </div>

      <div class="form-group">
        <label class="form-label">题目内容 <span class="required">*</span></label>
        <input v-model="q.title" class="input-field" placeholder="请输入题目内容" />
      </div>

      <div class="form-group">
        <label class="form-label">题型</label>
        <select v-model="q.type" class="input-field">
          <option value="single">单选</option>
          <option value="multi">多选</option>
          <option value="rank">排序</option>
          <option value="text">文本</option>
        </select>
      </div>

      <div class="form-group" v-if="q.type !== 'text'">
        <label class="form-label">选项</label>
        <div class="option-row" v-for="(opt, oi) in q.options" :key="oi">
          <input v-model="q.options[oi]" class="input-field" placeholder="选项内容" />
          <button class="btn btn-danger btn-sm" @click="removeOption(q, oi)">×</button>
        </div>
        <button class="btn btn-outline btn-sm" @click="addOption(q)" style="margin-top:4px;">+ 添加选项</button>
      </div>

      <div class="form-group">
        <label class="checkbox-label">
          <input type="checkbox" v-model="q.required" />
          必填
        </label>
      </div>
    </div>

    <!-- 操作按钮 -->
    <div class="form-actions">
      <button class="btn btn-outline" @click="addQuestion">+ 添加题目</button>
      <div class="form-actions-right">
        <button class="btn btn-primary" @click="save" :disabled="saving">
          {{ saving ? '保存中...' : '保存问卷' }}
        </button>
        <button class="btn btn-success" @click="saveAndPublish" :disabled="saving">
          {{ saving ? '保存中...' : '保存并发布' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSurvey, createSurvey, updateSurvey, getDefaultTemplate } from '../../api/index.js'

const route = useRoute()
const router = useRouter()
const isEdit = !!route.params.id
const saving = ref(false)

const makeQuestion = () => ({
  type: 'single',
  title: '',
  options: ['选项1', '选项2'],
  sortOrder: 0,
  required: true
})

const form = ref({
  title: '',
  description: '',
  status: 0,
  questions: []
})

const addQuestion = () => form.value.questions.push(makeQuestion())
const removeQuestion = (i) => form.value.questions.splice(i, 1)
const addOption = (q) => q.options.push('')
const removeOption = (q, i) => q.options.splice(i, 1)

onMounted(async () => {
  if (isEdit) {
    try {
      const res = await getSurvey(route.params.id)
      const data = res.data.data
      form.value.title = data.title
      form.value.description = data.description || ''
      form.value.status = data.status
      if (data.questions) {
        form.value.questions = data.questions.map(q => {
          let opts = q.options || [];
          if (typeof opts === 'string') {
            try { opts = JSON.parse(opts); } catch(e) { opts = []; }
          }
          return { ...q, options: opts };
        })
      }
    } catch (e) {
      console.error(e)
    }
  } else {
    try {
      const res = await getDefaultTemplate()
      const data = res.data.data
      form.value.title = data.title
      form.value.description = data.description
      form.value.questions = data.questions.map(q => ({
        type: q.type,
        title: q.title,
        options: [...(q.options || [])],
        sortOrder: q.sortOrder,
        required: q.required
      }))
    } catch (e) {
      console.error(e)
      form.value.questions = [makeQuestion()]
    }
  }
})

const save = async () => {
  saving.value = true
  try {
    if (isEdit) {
      await updateSurvey(route.params.id, form.value)
    } else {
      await createSurvey(form.value)
    }
    router.push('/admin')
  } catch (e) {
    alert('保存失败: ' + (e.response?.data?.message || e.message))
  } finally {
    saving.value = false
  }
}

const saveAndPublish = async () => {
  form.value.status = 1
  await save()
}
</script>

<style scoped>
.back-link {
  margin-bottom: 16px;
}
.back-link a {
  color: #999;
  font-size: 14px;
}

.input-field {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  box-sizing: border-box;
}
.input-field:focus {
  border-color: #1677ff;
  outline: none;
  box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.1);
}

.question-card {
  margin-bottom: 12px;
}

.q-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.q-header h3 {
  font-size: 15px;
}

.option-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}
.option-row .input-field {
  flex: 1;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.form-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 24px;
}

.form-actions-right {
  display: flex;
  gap: 12px;
}

.form-actions-right .btn {
  flex: 1;
}

@media (max-width: 768px) {
  .form-actions {
    flex-direction: column;
  }
  .form-actions-right .btn {
    font-size: 13px;
    padding: 10px 12px;
  }
}
</style>
