<template>
  <section class="page-wrap">
    <section class="hero-panel">
      <div>
        <p class="eyebrow">Project Hall</p>
        <h2>项目管理中心</h2>
        <p class="subcopy">
          这里管理的是“项目本身”的状态，而不是单个学生申请。
        </p>
      </div>
      <el-button plain @click="fetchDashboard">刷新</el-button>
    </section>

    <section class="project-grid">
      <article v-for="project in dashboard.projects || []" :key="project.projectCode" class="project-card">
        <div class="card-head">
          <div>
            <h3>{{ project.title }}</h3>
            <p>{{ project.projectCode }}</p>
          </div>
          <el-tag :type="project.currentMembers < project.capacity ? 'warning' : 'success'" effect="plain">
            {{ project.currentMembers < project.capacity ? '有缺额' : '已满额' }}
          </el-tag>
        </div>

        <div class="metrics">
          <div class="metric-box">
            <span>项目名额</span>
            <strong>{{ project.capacity }}</strong>
          </div>
          <div class="metric-box">
            <span>当前成员</span>
            <strong>{{ project.currentMembers }}</strong>
          </div>
          <div class="metric-box">
            <span>Offer 上限</span>
            <strong>{{ project.offerLimit }}</strong>
          </div>
          <div class="metric-box">
            <span>已发 Offer</span>
            <strong>{{ project.activeOfferCount || project.issuedOffers || 0 }}</strong>
          </div>
        </div>

        <div class="project-copy">
          <p v-if="dashboard.policy?.secondRoundEnabled && project.currentMembers < project.capacity">
            当前平台已支持二轮征集，可继续补足项目名额。
          </p>
          <p v-else>
            可在此查看项目容量、是否需要开启二轮，以及审批权代理情况。
          </p>
        </div>

        <div class="actions">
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

          <p v-if="project.delegatedReviewerName" class="delegate-copy">
            当前审批代理人：{{ project.delegatedReviewerName }}
          </p>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
    import { onMounted, reactive, ref } from 'vue'
    import { ElMessage } from 'element-plus'
    import api from '@/lib/api'
    import { teacherDemoDashboard } from '@/mock/teacherDemoData'

    const dashboard = ref({})
    const delegateDrafts = reactive({})
    const DEMO_MODE = false

    async function fetchDashboard() {
      try {
        if (DEMO_MODE) {
          dashboard.value = JSON.parse(JSON.stringify(teacherDemoDashboard))
        } else {
          const response = await api.get('/flow/teacher/dashboard')
          dashboard.value = response.data?.data || {}
        }

        for (const project of dashboard.value.projects || []) {
          delegateDrafts[project.projectCode] = project.delegatedReviewerAccountId || null
        }
      } catch {
        dashboard.value = JSON.parse(JSON.stringify(teacherDemoDashboard))
      }
    }

    async function requestSecondRound(project) {
      if (DEMO_MODE) {
        project.secondRoundRequested = true
        ElMessage.success('已提交二轮请求。')
        return
      }

      try {
        const response = await api.post(`/flow/teacher/projects/${project.projectCode}/second-round-request`)
        ElMessage.success(response.data?.message || '二轮请求已提交。')
        await fetchDashboard()
      } catch (error) {
        ElMessage.error(error.response?.data?.message || '二轮请求提交失败。')
      }
    }

    async function delegate(project) {
      if (DEMO_MODE) {
        project.delegatedReviewerName = delegateDrafts[project.projectCode] ? 'Demo Reviewer' : ''
        ElMessage.success('审批代理已更新。')
        return
      }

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
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --border: #e6ddd0;
  --border-strong: #d9cdbd;

  --text-main: #2f312f;
  --text-strong: #2a2a28;
  --text-muted: #736b61;
  --text-soft: #988d7f;

  --primary: #7a6856;
  --primary-soft: #efe5d8;

  --success-soft: #edf4ee;
  --success-text: #4f6c57;

  --warning-soft: #f8f1e6;
  --warning-text: #8a6a43;

  --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);

  display: grid;
  gap: 18px;
  background: transparent;
}

.hero-panel,
.project-card {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  padding: 22px;
  box-shadow: var(--shadow-soft);
}

.hero-panel {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--text-soft);
  font-weight: 700;
}

h2,
h3,
p {
  margin: 0;
}

.hero-panel h2,
.card-head h3 {
  color: var(--text-strong);
}

.subcopy,
.project-copy p,
.delegate-copy {
  color: var(--text-muted);
  line-height: 1.7;
}

.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 18px;
}

.project-card {
  display: grid;
  gap: 16px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
}

.card-head p {
  color: var(--text-soft);
  margin-top: 6px;
}

.metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.metric-box {
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface-soft);
  padding: 16px;
  display: grid;
  gap: 8px;
}

.metric-box span {
  color: var(--text-muted);
  font-weight: 700;
}

.metric-box strong {
  color: var(--text-strong);
  font-size: 28px;
}

.actions {
  display: grid;
  gap: 12px;
}

.delegate-copy {
  font-size: 14px;
}

@media (max-width: 720px) {
  .hero-panel,
  .card-head {
    flex-direction: column;
  }

  .metrics {
    grid-template-columns: 1fr;
  }
}
</style>