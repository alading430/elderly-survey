<template>
  <div class="fill-page" style="display:flex;align-items:center;justify-content:center;min-height:80vh;">
    <div class="card" style="text-align:center;padding:40px 24px;">
      <div style="font-size:64px;margin-bottom:16px;">🏠</div>
      <h1 style="font-size:22px;margin-bottom:12px;">社区养老服务需求调研</h1>
      <p style="color:#666;margin-bottom:24px;font-size:15px;">
        亲爱的邻居您好！<br>
        请花3分钟告诉我们您的需求，<br>
        我们将根据您的意见规划养老服务。
      </p>
      <button class="btn btn-success" style="font-size:16px;padding:14px 40px;" @click="startSurvey">
        开始填写
      </button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const startSurvey = () => {
  router.push('/survey/0')
}
</script>
