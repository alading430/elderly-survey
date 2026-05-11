<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <h1>👋 管理登录</h1>
        <p class="login-sub">社区养老调研管理系统</p>
      </div>
      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label>用户名</label>
          <input v-model="username" type="text" class="form-input" placeholder="输入用户名" autocomplete="username" required />
        </div>
        <div class="form-group">
          <label>密码</label>
          <input v-model="password" type="password" class="form-input" placeholder="输入密码" autocomplete="current-password" required />
        </div>
        <p v-if="error" class="error-msg">{{ error }}</p>
        <button type="submit" class="btn btn-primary login-btn" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
        </button>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const username = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

function btoa(str) {
  return window.btoa(unescape(encodeURIComponent(str)))
}

async function handleLogin() {
  error.value = ''
  loading.value = true
  try {
    const res = await fetch('/survey/api/admin/me', {
      headers: {
        'Authorization': 'Basic ' + btoa(username.value + ':' + password.value)
      }
    })
    const data = await res.json()
    if (data.code === 200) {
      // 保存到 localStorage
      localStorage.setItem('survey_admin_auth', btoa(username.value + ':' + password.value))
      localStorage.setItem('survey_admin_user', JSON.stringify(data.data))
      router.push('/admin')
    } else {
      error.value = data.message || '登录失败'
    }
  } catch (e) {
    error.value = '网络错误，请稍后重试'
    console.error(e)
  } finally {
    loading.value = false
  }
}

// 如果已登录直接跳转
const saved = localStorage.getItem('survey_admin_auth')
if (saved) {
  router.push('/admin')
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}
.login-card {
  background: #fff;
  border-radius: 16px;
  padding: 40px 32px;
  width: 100%;
  max-width: 400px;
  box-shadow: 0 20px 60px rgba(0,0,0,0.15);
}
.login-header {
  text-align: center;
  margin-bottom: 32px;
}
.login-header h1 {
  margin: 0 0 8px;
  font-size: 24px;
  color: #1a1a1a;
}
.login-sub {
  margin: 0;
  color: #888;
  font-size: 14px;
}
.form-group {
  margin-bottom: 20px;
}
.form-group label {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 6px;
}
.form-input {
  width: 100%;
  padding: 12px 14px;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  font-size: 15px;
  outline: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
}
.form-input:focus {
  border-color: #1890ff;
  box-shadow: 0 0 0 2px rgba(24,144,255,0.15);
}
.login-btn {
  width: 100%;
  padding: 12px;
  font-size: 16px;
  border-radius: 8px;
  margin-top: 8px;
}
.error-msg {
  color: #ff4d4f;
  font-size: 13px;
  margin: 0 0 8px;
}
</style>
