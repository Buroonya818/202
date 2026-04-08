<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">教师项目</p>
        <h2>项目容量与二轮管理</h2>
        <p class="muted">查看项目缺额、Offer 使用情况以及二轮征集和审批权下放状态。</p>
      </div>
      <el-button plain @click="fetchDashboard">刷新</el-button>
    </section>

    <section class="project-grid">
      <article v-for="project in dashboard.projects || []" :key="project.projectCode" class="project-card">
        <div class="top-row">
          <div>
            <h3>{{ project.title }}</h3>
            <p>{{ project.projectCode }}</p>
          </div>
          <el-tag :type="project.currentMembers < project.capacity ? 'warning' : 'success'">
            {{ project.currentMembers < project.capacity ? '有缺额' : '已满额' }}
          </el-tag>
        </div>
        <div class="metric-grid">
          <div class="metric"><span>名额</span><strong>{{ project.capacity }}</strong></div>
          <div class="metric"><span>成员数</span><strong>{{ project.currentMembers }}</strong></div>
          <div class="metric"><span>Offer 上限</span><strong>{{ project.offerLimit }}</strong></div>
          <div class="metric"><span>已发 Offer</span><strong>{{ project.activeOfferCount }}</strong></div>
        </div>
        <div class="footer-copy">
          <p v-if="dashboard.policy?.secondRoundEnabled && project.currentMembers < project.capacity">
            当前项目已进入二轮征集可申请状态。
          </p>
          <p v-else>如项目尚未招满，可先提交二轮征集请求给管理员。</p>
        </div>

        <div class="control-stack">
          <el-button
            plain
            :disabled="project.currentMembers >= project.capacity || project.secondRoundRequested"
            @click="requestSecondRound(project)"
          >
            {{ project.secondRoundRequested ? '已提交二轮请求' : '申请开放二轮征集' }}
          </el-button>

          <el-select
            v-if="dashboard.policy?.secondRoundEnabled"
            v-model="delegateDrafts[project.projectCode]"
            clearable
            placeholder="下放给已录取学生审批"
            @change="delegate(project)"
          >
            <el-option
              v-for="option in project.reviewerOptions || []"
              :key="option.accountId"
              :label="option.displayName"
              :value="option.accountId"
            />
          </el-select>
          <p v-if="project.delegatedReviewerName" class="delegate-copy">当前审批代理人：{{ project.delegatedReviewerName }}</p>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const dashboard = ref({})
const delegateDrafts = reactive({})

async function fetchDashboard() {
  const response = await api.get('/flow/teacher/dashboard')
  dashboard.value = response.data?.data || {}
  for (const project of dashboard.value.projects || []) {
    delegateDrafts[project.projectCode] = project.delegatedReviewerAccountId || null
  }
}

async function requestSecondRound(project) {
  try {
    const response = await api.post(`/flow/teacher/projects/${project.projectCode}/second-round-request`)
    ElMessage.success(response.data?.message || '二轮请求已提交。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '二轮请求提交失败。')
  }
}

async function delegate(project) {
  try {
    const response = await api.post(`/flow/teacher/projects/${project.projectCode}/delegate`, {
      delegateAccountId: delegateDrafts[project.projectCode] || null
    })
    ElMessage.success(response.data?.message || '审批权下放已更新。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '审批权下放失败。')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .project-card {
  border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px;
}
.hero-card { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #c98a4b; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.project-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 16px; }
.project-card { background: linear-gradient(180deg, #fff, #fffaf6); display: grid; gap: 16px; }
.top-row { display: flex; justify-content: space-between; gap: 14px; }
.metric-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.metric { border-radius: 18px; background: #f8f9ff; padding: 16px; display: grid; gap: 8px; }
.metric span, .footer-copy { color: #7d8198; }
.metric strong { font-size: 28px; color: #243168; }
.control-stack { display: grid; gap: 12px; }
.delegate-copy { color: #7d8198; }
@media (max-width: 720px) {
  .hero-card, .top-row { flex-direction: column; }
  .metric-grid { grid-template-columns: 1fr; }
}
</style>
