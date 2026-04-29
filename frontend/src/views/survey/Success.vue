<template>
  <div class="fill-page" style="display:flex;align-items:center;justify-content:center;min-height:80vh;">
    <div class="card" style="text-align:center;padding:40px 24px;">
      <div style="font-size:64px;margin-bottom:16px;">🎉</div>
      <h1 style="font-size:22px;margin-bottom:12px;">提交成功</h1>
      <p style="color:#666;margin-bottom:24px;font-size:15px;">
        感谢您的参与！您的意见对我们非常重要，<br>
        将直接为社区养老服务中心的建设提供参考。
      </p>
      <div style="color:#999;font-size:13px;margin-bottom:24px;">
        <p>问卷编号：{{ surveyId }}</p>
        <p>提交时间：{{ submitTime }}</p>
      </div>
      <button class="btn btn-primary" @click="closePage">关闭</button>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const surveyId = route.params.id || '-'
const submitTime = ref(new Date().toLocaleString('zh-CN'))

const closePage = () => {
  window.close()
  // 如果window.close无效，回退到首页
  window.location.href = '/'
}
</script>
