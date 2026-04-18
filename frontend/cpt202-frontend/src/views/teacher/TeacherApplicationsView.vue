<template>
  <section class="page-wrap">
    <section class="page-hero">
      <div>
        <p class="eyebrow">Application Center</p>
        <h2>申请控制台</h2>
      </div>

      <div class="hero-side">
        <div v-if="dashboard.policy?.blindRecruiting" class="status-pill">盲审开启</div>
        <div v-if="dashboard.policy?.secondRoundEnabled" class="status-pill soft">一轮开启</div>
        <el-button plain @click="fetchDashboard">刷新</el-button>
      </div>
    </section>

    <section class="project-filter-bar capsule-rail">
      <button
        type="button"
        class="project-chip inset-chip"
        :class="{ active: activeProjectCode === '' }"
        @click="activeProjectCode = ''"
      >
        All applicants
      </button>

      <button
        v-for="project in dashboard.projects || []"
        :key="project.projectCode"
        type="button"
        class="project-chip inset-chip"
        :class="{ active: activeProjectCode === project.projectCode }"
        @click="activeProjectCode = project.projectCode"
      >
        {{ project.title }}
      </button>

      <button
        type="button"
        class="project-chip inset-chip publish-chip"
        :class="{ active: activeProjectCode === '__publish__' }"
        @click="activeProjectCode = '__publish__'"
      >
        + 发布项目
      </button>
    </section>

    <template v-if="activeProjectCode === '__publish__'">
      <section class="publish-panel">
        <div class="section-head">
          <div>
            <h3>发布新项目</h3>
            <p>在这里录入项目基础配置，并补充附加问题。</p>
          </div>
          <div class="publish-actions">
            <el-button plain @click="resetPublishForm">重置</el-button>
            <el-button type="primary" @click="submitPublishProject">发布项目</el-button>
          </div>
        </div>

        <div class="publish-grid">
          <article class="card-panel">
            <h4>基础信息</h4>

            <div class="form-grid">
              <el-input v-model="publishForm.title" placeholder="项目名称" />
              <el-input v-model="publishForm.projectCode" placeholder="项目编号" />
              <el-input-number v-model="publishForm.capacity" :min="1" :max="100" controls-position="right" />
              <el-input-number v-model="publishForm.offerLimit" :min="1" :max="200" controls-position="right" />
              <el-input v-model="publishForm.department" placeholder="所属院系" />
              <el-input v-model="publishForm.location" placeholder="地点 / 线上说明" />
            </div>

            <div class="field-block">
              <label>项目简介</label>
              <el-input
                v-model="publishForm.description"
                type="textarea"
                :rows="6"
                placeholder="请输入项目背景、预期目标、技能要求、面试偏好等。"
              />
            </div>
          </article>

          <article class="card-panel">
            <div class="card-head-row">
              <h4>附加问题</h4>
              <el-button plain @click="addAdditionalQuestion">+ 添加问题</el-button>
            </div>

            <div class="question-list">
              <div
                v-for="(item, index) in publishForm.additionalQuestions"
                :key="index"
                class="question-item"
              >
                <el-input
                  v-model="publishForm.additionalQuestions[index]"
                  :placeholder="`附加问题 ${index + 1}`"
                />
                <el-button text type="danger" @click="removeAdditionalQuestion(index)">删除</el-button>
              </div>

              <div v-if="!publishForm.additionalQuestions.length" class="empty-lite">
                当前还没有附加问题。
              </div>
            </div>
          </article>
        </div>
      </section>
    </template>

    <template v-else>
      <section class="applicants-layout single-column" v-if="subView !== 'schedule'">
        <section class="card-panel table-card">
          <div class="section-head compact">
            <div>
              <h3>申请列表</h3>
            </div>
          </div>

          <div class="table-toolbar">
            <div class="table-toolbar-left">
              <el-checkbox v-model="checkAllVisible" @change="toggleSelectAll">
                全选当前视图
              </el-checkbox>
              <span class="selected-inline">当前已选 {{ selectedRows.length }} 名学生</span>
            </div>

            <div class="table-toolbar-actions">
              <el-button plain @click="openBatchSchedule" :disabled="!selectedRows.length">安排面试</el-button>
              <el-button plain @click="batchMoveWaitlist" :disabled="!selectedRows.length">划入候补</el-button>
              <el-button type="success" plain @click="batchOffer" :disabled="!selectedRows.length">Offer</el-button>
              <el-button type="danger" plain @click="batchReject" :disabled="!selectedRows.length">Reject</el-button>
              <el-button @click="exportAdmittedStudents">导出录取名单</el-button>
            </div>
          </div>

          <div v-if="!filteredApplications.length" class="empty-lite large">
            当前筛选条件下没有申请记录。
          </div>

          <div v-else class="table-wrap">
            <table class="app-table">
              <thead>
                <tr>
                  <th class="w-check"></th>
                  <th>申请人</th>
                  <th>目标项目</th>
                  <th>专业 / 年级</th>
                  <th>状态</th>
                  <th class="align-right">简历</th>
                </tr>
              </thead>

              <tbody>
                <tr v-for="application in filteredApplications" :key="application.applicationId">
                  <td>
                    <el-checkbox
                      :model-value="selectedIds.includes(application.applicationId)"
                      @change="toggleSelectOne(application)"
                    />
                  </td>

                  <td>
                    <div class="student-cell">
                      <div class="avatar">
                        {{ (application.student?.name || '匿').slice(0, 1) }}
                      </div>
                      <div>
                        <strong>{{ application.student?.name || '匿名候选人' }}</strong>
                        <p>{{ application.student?.studentId || application.student?.id || '-' }}</p>
                      </div>
                    </div>
                  </td>

                  <td>
                    <span class="project-tag">
                      {{ application.projectTitle || application.projectCode || '未命名项目' }}
                    </span>
                  </td>

                  <td>
                    <div class="meta-stack">
                      <span>{{ academicLine(application.student) }}</span>
                      <span class="skill-chip" v-if="joinList(application.student?.skills)">
                        {{ joinList(application.student?.skills) }}
                      </span>
                    </div>
                  </td>

                  <td>
                    <el-tag :type="statusType(application.status)" effect="plain">
                      {{ displayStatus(application.status) }}
                    </el-tag>
                  </td>

                  <td class="align-right">
                    <div class="row-actions row-actions-single">
                      <el-button plain @click="openProfile(application)">档案</el-button>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </section>

      <section v-else class="schedule-panel">
        <div class="section-head">
          <div>
            <h3>安排面试</h3>
            <p>把面试流程作为 Application 内的一个工作区，而不是独立页面。</p>
          </div>
          <el-button plain @click="backToList">返回申请列表</el-button>
        </div>

        <div class="schedule-grid">
          <article class="card-panel">
            <h4>参与学生</h4>
            <div class="target-list">
              <div v-for="item in selectedRows" :key="item.applicationId" class="target-item">
                <strong>{{ item.student?.name || '匿名学生' }}</strong>
                <span>{{ item.projectTitle || item.projectCode }}</span>
              </div>
            </div>
          </article>

          <article class="card-panel">
            <h4>会议配置</h4>

            <div class="mode-switch">
              <button
                type="button"
                class="schedule-mode-btn"
                :class="{ active: scheduleForm.mode === 'online' }"
                @click="scheduleForm.mode = 'online'"
              >
                在线模式
              </button>
              <button
                type="button"
                class="schedule-mode-btn"
                :class="{ active: scheduleForm.mode === 'offline' }"
                @click="scheduleForm.mode = 'offline'"
              >
                线下模式
              </button>
            </div>

            <el-input
              v-if="scheduleForm.mode === 'online'"
              v-model="scheduleForm.link"
              placeholder="请输入会议链接"
            />

            <el-input
              v-else
              v-model="scheduleForm.location"
              placeholder="请输入地点 / 门牌号"
            />
          </article>

          <article class="card-panel">
            <div class="card-head-row">
              <h4>备选时段</h4>
              <el-button plain @click="appendEmptySlot">+ 添加备选时段</el-button>
            </div>

            <div class="slot-shortcuts">
              <button type="button" class="shortcut-btn" @click="fillShortcut('本周五 14:00-14:30')">
                本周五 14:00
              </button>
              <button type="button" class="shortcut-btn" @click="fillShortcut('下周一 10:00-10:45')">
                下周一 10:00
              </button>
              <button type="button" class="shortcut-btn" @click="fillShortcut('下周三 15:00-15:30')">
                下周三 15:00
              </button>
            </div>

            <div class="slot-list">
              <div v-for="(slot, index) in scheduleForm.slots" :key="index" class="slot-item">
                <el-input
                  v-model="scheduleForm.slots[index]"
                  :placeholder="`备选时段 ${index + 1}`"
                />
                <el-button text type="danger" @click="removeScheduleSlot(index)">删除</el-button>
              </div>
            </div>
          </article>

          <article class="card-panel">
            <h4>排期确认</h4>
            <p class="panel-copy">
              提交后会将所选备选时段发送给当前选中的学生。
            </p>
            <el-button type="primary" @click="submitBatchSchedule">发送排期邀请</el-button>
          </article>
        </div>
      </section>
    </template>

    <div v-if="profileVisible && currentProfile" class="profile-overlay">
      <div class="profile-shell">
        <div class="profile-topbar">
          <div class="profile-title">
            <el-button plain @click="closeProfile">返回列表</el-button>
            <div>
              <h3>学生独立档案</h3>
              <p>{{ currentProfile.projectTitle || currentProfile.projectCode }}</p>
            </div>
          </div>

          <div class="profile-actions">
            <el-button plain @click="moveSingleWaitlist(currentProfile)">候补名单</el-button>
            <el-button type="success" @click="submitDecision(currentProfile, 'offer')">发 Offer</el-button>
            <el-button type="primary" plain @click="openSingleSchedule(currentProfile)">直接排期</el-button>
          </div>
        </div>

        <div class="profile-grid">
          <div class="profile-left">
            <div class="profile-card identity-card">
              <div class="identity-avatar">
                {{ (currentProfile.student?.name || '匿').slice(0, 1) }}
              </div>
              <div>
                <h4>{{ currentProfile.student?.name || '匿名候选人' }}</h4>
                <p>{{ academicLine(currentProfile.student) }}</p>
                <span class="identity-chip">
                  {{ joinList(currentProfile.student?.skills) || '暂无技能标签' }}
                </span>
              </div>
            </div>

            <div class="profile-card">
              <h4>自我介绍</h4>
              <p>
                {{ currentProfile.student?.selfIntroduction || currentProfile.coverLetter || '暂无自我介绍。' }}
              </p>
            </div>

            <div class="profile-card">
              <h4>申请动因</h4>
              <p>{{ currentProfile.coverLetter || '暂无申请理由。' }}</p>
            </div>

            <div class="profile-card">
              <h4>附加问题回应</h4>
              <div class="qa-list">
                <div
                  v-for="(item, index) in profileAnswers(currentProfile)"
                  :key="index"
                  class="qa-item"
                >
                  <strong>{{ item.question }}</strong>
                  <p>{{ item.answer }}</p>
                </div>

                <div v-if="!profileAnswers(currentProfile).length" class="empty-lite">
                  当前没有附加问题回答。
                </div>
              </div>
            </div>
          </div>

          <div class="profile-right">
            <div class="resume-head">
              <strong>{{ resumeFileName(currentProfile.selectedResumeUrl) }}</strong>
              <span>Preview</span>
            </div>

            <div class="resume-body">
              <div class="resume-paper">
                <h2>{{ currentProfile.student?.name || 'Student Resume' }}</h2>
                <p>{{ academicLine(currentProfile.student) }}</p>
                <div class="mock-line long"></div>
                <div class="mock-line"></div>
                <div class="mock-line"></div>
                <div class="mock-line long"></div>
                <div class="mock-line short"></div>
                <div class="mock-line"></div>
                <div class="mock-line long"></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
    import { computed, onMounted, reactive, ref, watch } from 'vue'
    import { ElMessage, ElMessageBox } from 'element-plus'
    import api from '@/lib/api'
    import { teacherDemoDashboard } from '@/mock/teacherDemoData'

    const DEMO_MODE = true

    const dashboard = ref({})
    const activeProjectCode = ref('')
    const subView = ref('list')

    const filters = reactive({
      department: '',
      major: '',
      grade: ''
    })

    const selectedIds = ref([])
    const checkAllVisible = ref(false)

    const profileVisible = ref(false)
    const currentProfile = ref(null)

    const publishForm = reactive({
      title: '',
      projectCode: '',
      capacity: 1,
      offerLimit: 1,
      department: '',
      location: '',
      description: '',
      additionalQuestions: []
    })

    const scheduleForm = reactive({
      mode: 'online',
      link: '',
      location: '',
      slots: ['', '']
    })

    const rawApplications = computed(() => dashboard.value.applications || [])

    const filteredApplications = computed(() => {
      return rawApplications.value.filter((application) => {
        const student = application.student || {}

        const realProjectFilter =
          activeProjectCode.value && activeProjectCode.value !== '__publish__'
            ? activeProjectCode.value
            : ''

        const matchesProject = !realProjectFilter || application.projectCode === realProjectFilter
        const matchesDepartment = !filters.department || student.department === filters.department
        const matchesMajor = !filters.major || student.major === filters.major
        const matchesGrade = !filters.grade || student.grade === filters.grade

        return matchesProject && matchesDepartment && matchesMajor && matchesGrade
      })
    })

    const selectedRows = computed(() =>
      filteredApplications.value.filter((item) => selectedIds.value.includes(item.applicationId))
    )

    const pendingCount = computed(() =>
      filteredApplications.value.filter((item) => item.status === 'PENDING').length
    )

    const waitlistCount = computed(() =>
      filteredApplications.value.filter((item) => item.status === 'WAITLIST').length
    )

    const admittedCount = computed(() =>
      filteredApplications.value.filter((item) =>
        ['ADMITTED', 'ACCEPTED', 'PROVISIONAL_ACCEPTED'].includes(item.status)
      ).length
    )

    const activeProjectLabel = computed(() => {
      if (!activeProjectCode.value) return 'All'
      if (activeProjectCode.value === '__publish__') return 'Publish Project'

      const project = (dashboard.value.projects || []).find(
        (item) => item.projectCode === activeProjectCode.value
      )
      return project?.title || activeProjectCode.value
    })

    watch(filteredApplications, () => {
      const visibleIds = filteredApplications.value.map((item) => item.applicationId)
      selectedIds.value = selectedIds.value.filter((id) => visibleIds.includes(id))
      checkAllVisible.value =
        !!visibleIds.length && visibleIds.every((id) => selectedIds.value.includes(id))
    })

    async function fetchDashboard() {
      try {
        if (DEMO_MODE) {
          dashboard.value = JSON.parse(JSON.stringify(teacherDemoDashboard))
          return
        }

        const response = await api.get('/flow/teacher/dashboard')
        const data = response.data?.data || {}
        dashboard.value = data?.applications?.length
          ? data
          : JSON.parse(JSON.stringify(teacherDemoDashboard))
      } catch {
        dashboard.value = JSON.parse(JSON.stringify(teacherDemoDashboard))
        ElMessage.warning('当前使用演示数据预览教师端功能。')
      }
    }

    function clearFilters() {
      filters.department = ''
      filters.major = ''
      filters.grade = ''
    }

    function toggleSelectAll(value) {
      if (value) {
        selectedIds.value = filteredApplications.value.map((item) => item.applicationId)
      } else {
        selectedIds.value = []
      }
    }

    function toggleSelectOne(application) {
      const id = application.applicationId
      if (selectedIds.value.includes(id)) {
        selectedIds.value = selectedIds.value.filter((item) => item !== id)
      } else {
        selectedIds.value = [...selectedIds.value, id]
      }

      const visibleIds = filteredApplications.value.map((item) => item.applicationId)
      checkAllVisible.value =
        !!visibleIds.length && visibleIds.every((item) => selectedIds.value.includes(item))
    }

    function joinList(values) {
      return (values || []).filter(Boolean).join('、')
    }

    function academicLine(student = {}) {
      return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || '盲审模式下已隐藏'
    }

    function statusType(status) {
      if (['ACCEPTED', 'ADMITTED'].includes(status)) return 'success'
      if (['PROVISIONAL_ACCEPTED', 'WAITLIST'].includes(status)) return 'warning'
      if (['REJECTED', 'WITHDRAWN'].includes(status)) return 'danger'
      return 'info'
    }

    function displayStatus(status) {
      const map = {
        PENDING: '待审',
        WAITLIST: '候补',
        ACCEPTED: '已接受',
        ADMITTED: '已录取',
        PROVISIONAL_ACCEPTED: '暂录',
        REJECTED: '已拒绝',
        WITHDRAWN: '已撤回'
      }
      return map[status] || status
    }

    async function submitDecision(application, decision) {
      if (DEMO_MODE) {
        const target = dashboard.value.applications.find(
          (item) => item.applicationId === application.applicationId
        )
        if (target) {
          target.status = decision === 'offer' ? 'ADMITTED' : 'REJECTED'
        }

        ElMessage.success(
          decision === 'offer'
            ? `已向 ${application.student?.name || '该学生'} 发出 Offer。`
            : `已拒绝 ${application.student?.name || '该学生'}。`
        )
        closeProfile()
        return
      }

      try {
        const response = await api.post('/flow/teacher/offers', {
          projectCode: application.projectCode,
          offerApplicationIds: decision === 'offer' ? [application.applicationId] : [],
          rejectApplicationIds: decision === 'reject' ? [application.applicationId] : []
        })
        ElMessage.success(response.data?.message || '审批结果已保存。')
        await fetchDashboard()
      } catch (error) {
        ElMessage.error(error.response?.data?.message || '审批失败。')
      }
    }

    async function batchOffer() {
      if (!selectedRows.value.length) {
        ElMessage.warning('请先选择学生。')
        return
      }

      if (DEMO_MODE) {
        for (const item of selectedRows.value) {
          const target = dashboard.value.applications.find(
            (row) => row.applicationId === item.applicationId
          )
          if (target) target.status = 'ADMITTED'
        }
        ElMessage.success(`已为 ${selectedRows.value.length} 名学生发出 Offer。`)
        selectedIds.value = []
        return
      }
    }

    async function batchReject() {
      if (!selectedRows.value.length) {
        ElMessage.warning('请先选择学生。')
        return
      }

      if (DEMO_MODE) {
        for (const item of selectedRows.value) {
          const target = dashboard.value.applications.find(
            (row) => row.applicationId === item.applicationId
          )
          if (target) target.status = 'REJECTED'
        }
        ElMessage.success(`已拒绝 ${selectedRows.value.length} 名学生。`)
        selectedIds.value = []
        return
      }
    }

    async function batchMoveWaitlist() {
      if (!selectedRows.value.length) {
        ElMessage.warning('请先选择学生。')
        return
      }

      for (const item of selectedRows.value) {
        const target = dashboard.value.applications.find(
          (row) => row.applicationId === item.applicationId
        )
        if (target) target.status = 'WAITLIST'
      }

      ElMessage.success(`已将 ${selectedRows.value.length} 名学生划入候补名单。`)
      selectedIds.value = []
    }

    async function moveSingleWaitlist(application) {
      const target = dashboard.value.applications.find(
        (item) => item.applicationId === application.applicationId
      )
      if (target) {
        target.status = 'WAITLIST'
      }
      ElMessage.success(`已将 ${application.student?.name || '该学生'} 划入候补名单。`)
      closeProfile()
    }

    function exportAdmittedStudents() {
      const admitted = filteredApplications.value.filter((item) =>
        ['ADMITTED', 'ACCEPTED', 'PROVISIONAL_ACCEPTED'].includes(item.status)
      )

      if (!admitted.length) {
        ElMessage.warning('当前视图下没有可导出的已录取学生。')
        return
      }

      const rows = admitted.map((item) => ({
        姓名: item.student?.name || '匿名候选人',
        学号: item.student?.studentId || item.student?.id || '-',
        专业: item.student?.major || '-',
        录取状态: displayStatus(item.status)
      }))

      ElMessageBox.alert(
        rows.map((row) => `${row.姓名} | ${row.学号} | ${row.专业} | ${row.录取状态}`).join('<br>'),
        '模拟导出 Excel',
        {
          dangerouslyUseHTMLString: true,
          confirmButtonText: '知道了'
        }
      )
    }

    function openBatchSchedule() {
      if (!selectedRows.value.length) {
        ElMessage.warning('请先勾选学生。')
        return
      }
      subView.value = 'schedule'
    }

    function openSingleSchedule(application) {
      selectedIds.value = [application.applicationId]
      checkAllVisible.value = false
      subView.value = 'schedule'
      closeProfile()
    }

    function backToList() {
      subView.value = 'list'
    }

    function appendEmptySlot() {
      scheduleForm.slots.push('')
    }

    function removeScheduleSlot(index) {
      if (scheduleForm.slots.length <= 1) {
        ElMessage.warning('至少保留一个时段。')
        return
      }
      scheduleForm.slots.splice(index, 1)
    }

    function fillShortcut(value) {
      const emptyIndex = scheduleForm.slots.findIndex((item) => !item)
      if (emptyIndex >= 0) {
        scheduleForm.slots[emptyIndex] = value
      } else {
        scheduleForm.slots.push(value)
      }
    }

    async function submitBatchSchedule() {
      const validSlots = scheduleForm.slots.map((item) => item.trim()).filter(Boolean)

      if (!selectedRows.value.length) {
        ElMessage.warning('当前没有排期对象。')
        return
      }

      if (validSlots.length < 2) {
        ElMessage.warning('请至少提供两个备选时段。')
        return
      }

      if (DEMO_MODE) {
        for (const application of selectedRows.value) {
          const target = dashboard.value.applications.find(
            (item) => item.applicationId === application.applicationId
          )
          if (target) {
            target.interviewAccepted = true
            target.selectedInterviewSlot = validSlots[0]
          }
        }

        ElMessage.success('面试排期邀请已发送。')
        subView.value = 'list'
        scheduleForm.link = ''
        scheduleForm.location = ''
        scheduleForm.slots = ['', '']
        return
      }
    }

    function openProfile(application) {
      currentProfile.value = application
      profileVisible.value = true
    }

    function closeProfile() {
      profileVisible.value = false
      currentProfile.value = null
    }

    function profileAnswers(application) {
      const raw = application.additionalQuestionAnswers || application.extraAnswers || []
      return Array.isArray(raw) ? raw : []
    }

    function resumeFileName(url) {
      if (!url) return 'Resume Preview'
      return String(url).split('/').pop()
    }

    function addAdditionalQuestion() {
      publishForm.additionalQuestions.push('')
    }

    function removeAdditionalQuestion(index) {
      publishForm.additionalQuestions.splice(index, 1)
    }

    function resetPublishForm() {
      publishForm.title = ''
      publishForm.projectCode = ''
      publishForm.capacity = 1
      publishForm.offerLimit = 1
      publishForm.department = ''
      publishForm.location = ''
      publishForm.description = ''
      publishForm.additionalQuestions = []
    }

    function submitPublishProject() {
      ElMessage.success('发布项目表单已完成（当前为前端演示提交）。')
      activeProjectCode.value = ''
    }

    onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --surface-muted: #efedf0;
  --border: #e6ddd0;
  --border-strong: #d9cdbd;

  --text-main: #2f312f;
  --text-strong: #2a2a28;
  --text-muted: #736b61;
  --text-soft: #988d7f;

  --primary: #7a6856;
  --primary-hover: #675746;
  --primary-soft: #efe5d8;

  --success-soft: #edf4ee;
  --success-text: #4f6c57;

  --warning-soft: #f8f1e6;
  --warning-text: #8a6a43;

  --danger-soft: #faece8;
  --danger-text: #a24d45;

  --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);

  display: grid;
  gap: 18px;
  background: transparent;
}

.page-hero,
.project-filter-bar,
.summary-strip,
.publish-panel,
.card-panel,
.schedule-panel {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
}

.page-hero {
  padding: 22px;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  box-shadow: var(--shadow-soft);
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
h4,
p {
  margin: 0;
}

.page-hero h2,
.section-head h3,
.card-panel h4,
.profile-card h4 {
  color: var(--text-strong);
}

.subcopy,
.section-head p,
.panel-copy {
  color: var(--text-muted);
  line-height: 1.7;
}

.hero-side {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.status-pill {
  height: 38px;
  padding: 0 14px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary);
  display: inline-flex;
  align-items: center;
  font-weight: 700;
}

.status-pill.soft {
  background: var(--surface-soft);
  color: var(--text-muted);
}

.project-filter-bar,
.summary-strip {
  padding: 10px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  box-shadow: var(--shadow-soft);
}

.capsule-rail {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border: 1px solid #d5d2da;
  border-radius: 999px;
  background: #f1f1f3;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.45);
  width: fit-content;
  max-width: 100%;
  flex-wrap: wrap;
}

.project-filter-bar {
  align-items: center;
}

.project-chip,
.schedule-mode-btn,
.shortcut-btn {
  border: 1px solid transparent;
  background: transparent;
  color: #656a79;
  border-radius: 999px;
  padding: 12px 22px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  transition: 0.18s ease;
  white-space: nowrap;
}

.project-chip:hover,
.schedule-mode-btn:hover,
.shortcut-btn:hover {
  color: var(--text-main);
}

.project-chip.active,
.schedule-mode-btn.active {
  background: var(--surface);
  color: #ff6b57;
  box-shadow: 0 1px 2px rgba(31, 41, 55, 0.06);
}

.publish-chip {
  color: #6d7488;
}

.summary-strip {
  padding: 16px;
  gap: 14px;
}

.mini-stat {
  min-width: 140px;
  flex: 1;
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface);
  padding: 14px 16px;
  display: grid;
  gap: 8px;
}

.mini-stat span {
  color: var(--text-muted);
  font-weight: 700;
  font-size: 13px;
}

.mini-stat strong {
  color: var(--text-strong);
  font-size: 26px;
}

.publish-panel,
.schedule-panel {
  padding: 22px;
  display: grid;
  gap: 18px;
  box-shadow: var(--shadow-soft);
}

.publish-grid {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 18px;
}

.card-panel {
  padding: 18px;
  display: grid;
  gap: 16px;
  box-shadow: var(--shadow-soft);
}

.field-block {
  display: grid;
  gap: 8px;
}

.field-block label {
  color: var(--text-main);
  font-weight: 700;
}

.form-grid,
.filter-grid {
  display: grid;
  gap: 14px;
}

.form-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.filter-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.section-head,
.card-head-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.section-head.compact {
  border-bottom: 1px solid var(--border);
  padding-bottom: 12px;
}

.question-list,
.slot-list,
.target-list,
.qa-list,
.action-stack {
  display: grid;
  gap: 12px;
}

.question-item,
.slot-item,
.target-item,
.qa-item {
  display: flex;
  gap: 12px;
  align-items: center;
  border: 1px solid var(--border);
  background: var(--surface);
  border-radius: 16px;
  padding: 12px;
}

.target-item,
.qa-item {
  display: grid;
}

.applicants-layout {
  display: grid;
  gap: 18px;
}

.applicants-layout.single-column {
  grid-template-columns: 1fr;
}

.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 14px 0 18px;
  border-bottom: 1px solid var(--border);
  margin-bottom: 6px;
  flex-wrap: wrap;
}

.table-toolbar-left {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.selected-inline {
  color: var(--text-muted);
  font-size: 14px;
  font-weight: 700;
}

.table-toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.table-wrap {
  overflow-x: auto;
}

.app-table {
  width: 100%;
  border-collapse: collapse;
}

.app-table th,
.app-table td {
  border-bottom: 1px solid var(--border);
  padding: 15px 12px;
  text-align: left;
  vertical-align: middle;
}

.app-table th {
  background: var(--surface-soft);
  color: var(--text-soft);
  font-size: 13px;
  font-weight: 800;
}

.w-check {
  width: 54px;
}

.align-right {
  text-align: right !important;
}

.student-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.student-cell strong,
.target-item strong,
.qa-item strong {
  color: var(--text-strong);
}

.student-cell p,
.target-item span,
.qa-item p {
  color: var(--text-muted);
}

.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--surface-soft);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.project-tag,
.skill-chip,
.identity-chip {
  display: inline-flex;
  align-items: center;
  width: fit-content;
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 12px;
  font-weight: 700;
}

.project-tag {
  background: var(--surface-soft);
  border: 1px solid var(--border);
  color: var(--text-main);
}

.meta-stack {
  display: grid;
  gap: 8px;
}

.meta-stack > span:first-child {
  color: var(--text-muted);
}

.skill-chip,
.identity-chip {
  background: var(--primary-soft);
  color: var(--primary);
}

.row-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}

.schedule-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.mode-switch,
.slot-shortcuts {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.profile-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(246, 242, 236, 0.84);
  backdrop-filter: blur(6px);
  padding: 22px;
  overflow-y: auto;
}

.profile-shell {
  min-height: calc(100vh - 44px);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 28px;
  padding: 24px;
  display: grid;
  gap: 18px;
}

.profile-topbar {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.profile-title {
  display: flex;
  gap: 16px;
  align-items: center;
}

.profile-title p {
  margin-top: 6px;
  color: var(--text-muted);
}

.profile-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.profile-grid {
  display: grid;
  grid-template-columns: 0.95fr 1.1fr;
  gap: 18px;
}

.profile-left {
  display: grid;
  gap: 16px;
  align-content: start;
}

.profile-right {
  border: 1px solid var(--border);
  border-radius: 22px;
  background: var(--surface-soft);
  overflow: hidden;
  display: grid;
  grid-template-rows: auto 1fr;
}

.profile-card {
  border: 1px solid var(--border);
  border-radius: 20px;
  background: var(--surface);
  padding: 18px;
  display: grid;
  gap: 10px;
}

.profile-card p {
  color: var(--text-muted);
  line-height: 1.75;
}

.identity-card {
  grid-template-columns: auto 1fr;
  align-items: center;
  gap: 16px;
}

.identity-avatar {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  background: var(--surface-soft);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  font-weight: 800;
}

.identity-card h4 {
  font-size: 24px;
}

.resume-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: var(--surface-muted);
  padding: 14px 18px;
  color: var(--text-main);
  border-bottom: 1px solid var(--border);
}

.resume-body {
  padding: 22px;
  overflow-y: auto;
}

.resume-paper {
  width: min(720px, 100%);
  min-height: 980px;
  margin: 0 auto;
  background: #ffffff;
  border-radius: 10px;
  box-shadow: 0 18px 36px rgba(60, 46, 32, 0.08);
  padding: 38px;
}

.resume-paper h2 {
  margin-bottom: 8px;
  color: var(--text-strong);
}

.resume-paper p {
  color: var(--text-soft);
  margin-bottom: 22px;
}

.mock-line {
  height: 12px;
  border-radius: 999px;
  background: #ede5da;
  margin-bottom: 14px;
}

.mock-line.long {
  width: 100%;
}

.mock-line.short {
  width: 56%;
}

.empty-lite {
  border: 1px dashed var(--border-strong);
  border-radius: 18px;
  padding: 18px;
  background: var(--surface-soft);
  color: var(--text-soft);
  text-align: center;
}

.empty-lite.large {
  padding: 32px 16px;
}

@media (max-width: 1180px) {
  .publish-grid,
  .schedule-grid,
  .profile-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 860px) {
  .page-hero,
  .section-head,
  .card-head-row,
  .profile-topbar {
    flex-direction: column;
    align-items: stretch;
  }

  .form-grid,
  .filter-grid {
    grid-template-columns: 1fr;
  }

  .profile-title {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 720px) {
  .project-filter-bar,
  .summary-strip,
  .row-actions,
  .profile-actions,
  .table-toolbar,
  .table-toolbar-left,
  .table-toolbar-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .question-item,
  .slot-item {
    flex-direction: column;
    align-items: stretch;
  }

  .app-table th,
  .app-table td {
    white-space: nowrap;
  }
}
</style>