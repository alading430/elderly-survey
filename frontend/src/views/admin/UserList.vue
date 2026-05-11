<template>
  <div class="admin-layout">
    <div class="header-actions">
      <div class="header-left">
        <h1 class="page-title">👤 账号管理</h1>
        <span class="current-user" v-if="currentUser">
          {{ currentUser.name || currentUser.username }}
          <span class="role-badge">{{ roleLabel(currentUser.role) }}</span>
        </span>
      </div>
      <div class="header-right">
        <button class="btn btn-primary" @click="showAddDialog = true" v-if="isSuperAdmin">+ 添加账号</button>
        <button class="btn btn-outline" @click="showPwdDialog = true">修改密码</button>
        <button class="btn btn-outline" @click="handleLogout">退出</button>
      </div>
    </div>

    <!-- 用户列表 -->
    <div class="card">
      <table class="data-table" v-if="users.length">
        <thead>
          <tr>
            <th>用户名</th>
            <th>姓名</th>
            <th>角色</th>
            <th>创建时间</th>
            <th v-if="isSuperAdmin">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in users" :key="u.id">
            <td><strong>{{ u.username }}</strong></td>
            <td>{{ u.name || '-' }}</td>
            <td><span class="role-badge" :class="u.role">{{ roleLabel(u.role) }}</span></td>
            <td class="td-time">{{ u.createTime }}</td>
            <td v-if="isSuperAdmin">
              <div class="action-btns" v-if="u.id !== currentUser.id">
                <button class="btn btn-outline btn-sm" @click="editUser(u)">编辑</button>
                <button class="btn btn-danger btn-sm" @click="handleDelete(u)">删除</button>
              </div>
              <span v-else style="color:#999;font-size:12px;">当前用户</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else style="text-align:center;padding:40px;color:#999;">加载中...</div>
    </div>

    <!-- 添加/编辑账号弹窗 -->
    <div class="modal-overlay" v-if="showAddDialog || showEditDialog" @click.self="closeDialogs">
      <div class="modal-card">
        <h3>{{ showEditDialog ? '编辑账号' : '添加账号' }}</h3>
        <form @submit.prevent="handleSaveUser">
          <div class="form-group">
            <label>用户名</label>
            <input v-model="formUser.username" class="form-input" placeholder="登录用户名" :disabled="showEditDialog" required />
          </div>
          <div class="form-group">
            <label>姓名</label>
            <input v-model="formUser.name" class="form-input" placeholder="显示名称" />
          </div>
          <div class="form-group" v-if="!showEditDialog">
            <label>密码</label>
            <input v-model="formUser.password" type="password" class="form-input" placeholder="至少6位" required minlength="6" />
          </div>
          <div class="form-group" v-if="showEditDialog">
            <label>新密码（留空不修改）</label>
            <input v-model="formUser.password" type="password" class="form-input" placeholder="留空则不变" />
          </div>
          <div class="form-group">
            <label>角色</label>
            <select v-model="formUser.role" class="form-input">
              <option value="admin">管理员</option>
              <option value="viewer">只读用户</option>
              <option value="super_admin">超级管理员</option>
            </select>
          </div>
          <p v-if="formError" class="error-msg">{{ formError }}</p>
          <div class="modal-actions">
            <button type="button" class="btn btn-outline" @click="closeDialogs">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="formLoading">
              {{ formLoading ? '保存中...' : '保存' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- 修改密码弹窗 -->
    <div class="modal-overlay" v-if="showPwdDialog" @click.self="showPwdDialog = false">
      <div class="modal-card">
        <h3>修改密码</h3>
        <form @submit.prevent="handleChangePassword">
          <div class="form-group">
            <label>原密码</label>
            <input v-model="pwdForm.oldPassword" type="password" class="form-input" required />
          </div>
          <div class="form-group">
            <label>新密码</label>
            <input v-model="pwdForm.newPassword" type="password" class="form-input" placeholder="至少6位" required minlength="6" />
          </div>
          <p v-if="pwdError" class="error-msg">{{ pwdError }}</p>
          <p v-if="pwdSuccess" class="success-msg">{{ pwdSuccess }}</p>
          <div class="modal-actions">
            <button type="button" class="btn btn-outline" @click="showPwdDialog = false">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="pwdLoading">
              {{ pwdLoading ? '修改中...' : '修改' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { listUsers, createUser, updateUser, deleteUser, changePassword, getMe } from '../../api/index.js'

const router = useRouter()
const users = ref([])
const currentUser = ref(null)
const loading = ref(true)

const showAddDialog = ref(false)
const showEditDialog = ref(false)
const showPwdDialog = ref(false)
const formUser = ref({ username: '', name: '', password: '', role: 'admin' })
const formLoading = ref(false)
const formError = ref('')
const pwdForm = ref({ oldPassword: '', newPassword: '' })
const pwdLoading = ref(false)
const pwdError = ref('')
const pwdSuccess = ref('')

const isSuperAdmin = computed(() => currentUser.value?.role === 'super_admin')

function roleLabel(role) {
  return { super_admin: '超级管理员', admin: '管理员', viewer: '只读用户' }[role] || role
}

onMounted(async () => {
  try {
    const savedUser = localStorage.getItem('survey_admin_user')
    if (savedUser) currentUser.value = JSON.parse(savedUser)
    const res = await listUsers()
    users.value = res.data.data || []
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})

function closeDialogs() {
  showAddDialog.value = false
  showEditDialog.value = false
}

function editUser(u) {
  formUser.value = { ...u, password: '' }
  showEditDialog.value = true
}

async function handleSaveUser() {
  formError.value = ''
  formLoading.value = true
  try {
    if (showEditDialog.value) {
      await updateUser(formUser.value.id, formUser.value)
    } else {
      await createUser(formUser.value)
    }
    // 刷新列表
    const res = await listUsers()
    users.value = res.data.data || []
    closeDialogs()
  } catch (e) {
    formError.value = e.response?.data?.message || '操作失败'
  } finally {
    formLoading.value = false
  }
}

async function handleDelete(u) {
  if (!confirm(`确定删除账号「${u.username}」？`)) return
  try {
    await deleteUser(u.id)
    users.value = users.value.filter(x => x.id !== u.id)
  } catch (e) {
    alert(e.response?.data?.message || '删除失败')
  }
}

async function handleChangePassword() {
  pwdError.value = ''
  pwdSuccess.value = ''
  pwdLoading.value = true
  try {
    await changePassword(pwdForm.value)
    pwdSuccess.value = '密码修改成功'
    pwdForm.value = { oldPassword: '', newPassword: '' }
    setTimeout(() => { showPwdDialog.value = false }, 1500)
  } catch (e) {
    pwdError.value = e.response?.data?.message || '修改失败'
  } finally {
    pwdLoading.value = false
  }
}

function handleLogout() {
  if (!confirm('确定退出登录？')) return
  localStorage.removeItem('survey_admin_auth')
  localStorage.removeItem('survey_admin_user')
  router.push('/admin/login')
}
</script>

<style scoped>
.header-actions {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 12px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.header-right {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.current-user {
  font-size: 14px;
  color: #666;
  background: #f5f5f5;
  padding: 4px 12px;
  border-radius: 20px;
}
.role-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  background: #e6f7ff;
  color: #1890ff;
}
.role-badge.super_admin {
  background: #fff7e6;
  color: #fa8c16;
}
.role-badge.viewer {
  background: #f6f8fa;
  color: #666;
}
.action-btns {
  display: flex;
  gap: 6px;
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

/* 模态弹窗 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0,0,0,0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 20px;
}
.modal-card {
  background: #fff;
  border-radius: 12px;
  padding: 28px;
  width: 100%;
  max-width: 420px;
  box-shadow: 0 10px 40px rgba(0,0,0,0.2);
}
.modal-card h3 {
  margin: 0 0 20px;
  font-size: 18px;
}
.form-group {
  margin-bottom: 16px;
}
.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: #333;
  margin-bottom: 4px;
}
.form-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
}
.form-input:focus {
  border-color: #1890ff;
}
.modal-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 20px;
}
.error-msg {
  color: #ff4d4f;
  font-size: 13px;
  margin: 0 0 8px;
}
.success-msg {
  color: #52c41a;
  font-size: 13px;
  margin: 0 0 8px;
}

@media (max-width: 768px) {
  .header-right {
    width: 100%;
  }
  .header-right .btn {
    flex: 1;
    font-size: 13px;
    padding: 8px 10px;
  }
}
</style>
