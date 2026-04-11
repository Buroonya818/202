<template>
  <section class="workspace-container">
    <section class="page-title">
      <h2>在研跟进 (My Workspace)</h2>
      <p>管理您已加入的项目、处理中期意外退组申请，以及在期末填写科研互评问卷。</p>
    </section>

    <!-- Workspace Tabs -->
    <div class="hub-tabs-wrapper">
      <div class="hub-tabs">
        <button class="tab-btn" :class="{ active: viewMode === 'active' }" @click="viewMode = 'active'">
          进行中项目 (Active)
        </button>
        <button class="tab-btn" :class="{ active: viewMode === 'archived' }" @click="viewMode = 'archived'">
          往期/已结项 (Archived)
        </button>
      </div>
    </div>

    <!-- Active Projects List -->
    <transition name="fade-slide" mode="out-in">
      <div v-if="viewMode === 'active'" key="active" class="project-grid">
        <div v-for="project in activeProjects" :key="project.id" class="project-card">
          <!-- Pending Overlay -->
          <div v-if="project.memberStatus === 'PENDING_TERMINATION'" class="pending-overlay">
            <el-icon class="pending-icon"><Lock /></el-icon>
            <span class="pending-text">等待导师审批退组请求</span>
          </div>

          <div class="card-header">
            <h4>{{ project.title }}</h4>
            <span class="status-badge" :class="project.memberStatus.toLowerCase()">
              {{ project.memberStatus }}
            </span>
          </div>
          <p class="teacher-name">导师：{{ project.teacher }}</p>
          
          <div v-if="project.teacherFeedback" class="alert-box error">
            <strong>导师驳回请求反馈：</strong>
            <p>{{ project.teacherFeedback }}</p>
          </div>

          <div class="card-body">
            <p>{{ project.description }}</p>
          </div>

          <div class="card-actions">
            <button class="primary-btn">项目详情</button>
            <button 
              v-if="project.memberStatus === 'ACTIVE'" 
              class="ghost-btn danger" 
              @click="openTerminationDialog(project)"
            >
              申请终止
            </button>
          </div>
        </div>
      </div>

      <!-- Archived Projects List -->
      <div v-else-if="viewMode === 'archived'" key="archived" class="project-grid">
        <div v-for="project in archivedProjects" :key="project.id" class="project-card">
          
          <!-- Successfully Completed Watermark -->
          <div v-if="project.isEvaluated" class="watermark-overlay">
            <span class="watermark-text">✅ Evaluation Completed</span>
          </div>

          <div class="card-header">
            <h4>{{ project.title }}</h4>
            <span class="status-badge closed">CLOSED</span>
          </div>
          <p class="teacher-name">导师：{{ project.teacher }}</p>

          <div class="card-actions">
            <button class="primary-btn" @click="openEvaluationDialog(project)">
              {{ project.isEvaluated ? '查看互评结果 & 导师寄语' : '填写期末评价' }}
            </button>
          </div>
        </div>
      </div>
    </transition>

    <!-- PBI 3: Termination Request Dialog -->
    <el-dialog v-model="terminatingDialog" width="500px" title="申请退出项目">
      <div class="dialog-copy">
        <h3>{{ selectedProject?.title }}</h3>
        <p class="muted">请给出合理的退出缘由，系统将发送给您的导师进行审核处理。如果理由不充分可能会被无情驳回！</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="中止原因 (必填)" :class="{ 'is-error': terminationError }">
          <el-input 
            v-model="terminationReason" 
            type="textarea" 
            :rows="5" 
            placeholder="例如：生病、实习冲突、或者方向不匹配等..." 
            @input="terminationError = false"
          />
          <div v-if="terminationError" class="error-msg">退出原因绝对不可为空白！必须让导师死得瞑目。</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="terminatingDialog = false">取消</el-button>
        <el-button type="danger" @click="submitTermination">提交退组申请</el-button>
      </template>
    </el-dialog>

    <!-- PBI 4: Mutual Evaluation Full-screen Dialog -->
    <el-dialog v-model="evaluationDialog" width="70%" title="项目期末档案卷宗" destroy-on-close align-center>
      <div class="dialog-copy">
        <h3>{{ selectedProject?.title }}</h3>
        <p class="muted">{{ selectedProject?.isEvaluated ? '评估卷宗已归档锁定。' : '填写完成后将永久锁定。您的反馈能极大地帮助我们提升将来的学术体验。' }}</p>
      </div>

      <div class="eval-layout">
        <!-- Teacher Advice Readonly Display if Evaluated -->
        <div v-if="selectedProject?.isEvaluated && selectedProject?.teacherAdvice" class="teacher-advice-box">
          <div class="advice-header">
            <span class="advice-label">导师评语 (Teacher Feedback)</span>
          </div>
          <p class="advice-text">“{{ selectedProject.teacherAdvice }}”</p>
        </div>

        <el-form label-position="top" :disabled="selectedProject?.isEvaluated">
          <!-- Core Rating -->
          <div class="form-section">
            <h4>核心评价指标 (强制必填环节)</h4>
            <el-form-item label="给出您的总体满意度星级打分" required>
              <el-rate v-model="evalForm.rating" />
            </el-form-item>
            <el-form-item label="对项目导师及学术体验进行定性文字评价" required :class="{ 'is-error': evalError }">
              <el-input 
                v-model="evalForm.review" 
                type="textarea" 
                :rows="4" 
                placeholder="这门项目体验如何？" 
                maxlength="2000"
                show-word-limit
                @input="evalError = false"
              />
              <div v-if="evalError" class="error-msg">定性文字评价不能为空缺！</div>
            </el-form-item>
          </div>

          <el-divider />

          <!-- Optional Survey JSON -->
          <div class="form-section optional-survey-box">
            <h4>系统综合问卷调研 (Optional)</h4>
            <el-form-item label="1. 您认为这个系统的组队机制好用吗？">
              <el-radio-group v-model="evalForm.survey.sys_usability">
                <el-radio label="Very Good">非常流畅</el-radio>
                <el-radio label="Good">凑合能用</el-radio>
                <el-radio label="Bad">一团糟</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="2. 您有什么建议吗？">
              <el-input v-model="evalForm.survey.suggestions" type="text" placeholder="..." />
            </el-form-item>
          </div>
        </el-form>
      </div>

      <template #footer>
        <el-button @click="evaluationDialog = false">{{ selectedProject?.isEvaluated ? '关闭卷宗' : '取消' }}</el-button>
        <el-button v-if="!selectedProject?.isEvaluated" type="primary" @click="submitEvaluation">确认填塞入档</el-button>
      </template>
    </el-dialog>

  </section>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const viewMode = ref('active')

// --- Mock Data ---
const activeProjects = ref([
  {
    id: 101,
    title: '智能量化模型分析平台',
    teacher: 'Dr. Jane Smith',
    description: '通过Python和机器学习算法，尝试发掘A股市场里隐藏Alpha的数据工程小组。',
    memberStatus: 'ACTIVE',
    teacherFeedback: ''
  },
  {
    id: 102,
    title: '西浦校园生活自动化脚本集合',
    teacher: 'Prof. Alan Turing',
    description: '一个被很多人申请的项目...',
    memberStatus: 'ACTIVE',
    teacherFeedback: '您因为“考研复习”申请退组的不合理，请继续在小组里搬砖发光！否则挂科处理。'
  },
  {
    id: 103,
    title: '基于深度学习的图像风格迁移系统',
    teacher: 'Dr. Kevin',
    description: '这是一个等待导师通过您的退队流转申请单的项目。',
    memberStatus: 'PENDING_TERMINATION',
    teacherFeedback: ''
  }
])

const archivedProjects = ref([
  {
    id: 201,
    title: '2023届：人工智能强化训练 (PBIDemo)',
    teacher: 'Dr. Robot',
    isEvaluated: false,
    teacherAdvice: ''
  },
  {
    id: 202,
    title: '2024届：大型应用开发实习项目',
    teacher: 'Dr. Vue',
    isEvaluated: true,
    teacherAdvice: '这位同学非常用功努力，未来在前端交互开发领域一定大有作为，继续保持干劲！'
  }
])
// --- End Mock Data ---


// --- PBI 3: Termination Logic ---
const terminatingDialog = ref(false)
const selectedProject = ref(null)
const terminationReason = ref('')
const terminationError = ref(false)

function openTerminationDialog(project) {
  selectedProject.value = project
  terminationReason.value = ''
  terminationError.value = false
  terminatingDialog.value = true
}

function submitTermination() {
  if (!terminationReason.value.trim()) {
    terminationError.value = true
    return
  }
  selectedProject.value.memberStatus = 'PENDING_TERMINATION'
  console.log(`[PBI3] Submitted Termination for ${selectedProject.value.title}. Reason: ${terminationReason.value}`)
  ElMessage.success('成功发动退组技能！现已陷入待审批死循环...')
  terminatingDialog.value = false
}


// --- PBI 4: Evaluation Logic ---
const evaluationDialog = ref(false)
const evalError = ref(false)
const evalForm = reactive({
  rating: 0,
  review: '',
  survey: {
    sys_usability: '',
    suggestions: ''
  }
})

function openEvaluationDialog(project) {
  selectedProject.value = project
  if (!project.isEvaluated) {
    evalForm.rating = 0
    evalForm.review = ''
    evalForm.survey.sys_usability = ''
    evalForm.survey.suggestions = ''
  } else {
    // Faking fetching previous read-only data
    evalForm.rating = 5
    evalForm.review = '太牛了，导师神采飞扬，获益匪浅！'
    evalForm.survey.sys_usability = 'Very Good'
    evalForm.survey.suggestions = '没啥建议了，太强了。'
  }
  evalError.value = false
  evaluationDialog.value = true
}

function submitEvaluation() {
  // PBI4 Scene 1 Validation
  if (!evalForm.rating || !evalForm.review.trim()) {
    evalError.value = true
    ElMessage.warning('评价字写全！星星必须打满分或者低劣分！不可留空。')
    return
  }

  // Faking save
  console.log('[PBI4] Evaluation Submitting: ', evalForm)
  selectedProject.value.isEvaluated = true
  ElMessage.success('提交完毕！表单已上了一把无法修改的铁锁。')
  evaluationDialog.value = false
}
</script>

<style scoped>
.workspace-container {
  display: flex;
  flex-direction: column;
}

.page-title { margin-bottom: 24px; }
.page-title h2 { font-size: 28px; font-weight: 800; color: #111111; margin: 0 0 8px; }
.page-title p { color: #6c7293; margin: 0; font-size: 14px; }

/* HUB TABS STYLE */
.hub-tabs-wrapper { display: flex; justify-content: flex-start; margin-bottom: 30px; }
.hub-tabs { display: inline-flex; background-color: #ececf3; border-radius: 9999px; padding: 6px; }
.tab-btn { border: none; background: transparent; padding: 10px 24px; border-radius: 9999px; font-size: 15px; font-weight: 700; color: #8c90a8; cursor: pointer; transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); }
.tab-btn:hover { color: #28305f; }
.tab-btn.active { background-color: #ffffff; color: #111827; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }

/* CARDS */
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 24px; }
.project-card { position: relative; background: white; border-radius: 20px; padding: 24px; box-shadow: 0 4px 16px rgba(0,0,0,0.03); display: flex; flex-direction: column; overflow: hidden; }
.card-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 8px; }
.card-header h4 { font-size: 18px; color: #1f2452; margin: 0; font-weight: 700; }
.status-badge { font-size: 11px; padding: 4px 10px; border-radius: 999px; font-weight: 700; }
.status-badge.active { background: #e3ffe5; color: #1fb922; }
.status-badge.pending_termination { background: #ffe9d9; color: #ff8c3a; }
.status-badge.closed { background: #e6e9f2; color: #5a6485; }

.teacher-name { color: #9299b8; font-size: 13px; font-weight: 600; margin: 0 0 16px 0; }
.card-body { color: #555b7a; font-size: 14px; line-height: 1.6; flex: 1; margin-bottom: 24px; }

/* ACTIONS */
.card-actions { display: flex; gap: 12px; margin-top: auto; justify-content: flex-end;}
.primary-btn { background: #1f2452; color: white; border: none; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; }
.ghost-btn.danger { background: transparent; color: #ff4757; border: 1px solid #ff4757; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; }

/* OVERLAYS */
.pending-overlay { position: absolute; top: 0; left: 0; right: 0; bottom: 0; background: rgba(255,255,255, 0.85); backdrop-filter: blur(4px); z-index: 10; display: flex; flex-direction: column; justify-content: center; align-items: center; color: #ff8c3a; gap: 12px; }
.pending-icon { font-size: 40px; }
.pending-text { font-weight: 800; font-size: 15px; }

.watermark-overlay { position: absolute; top: 0; left: 0; right: 0; bottom: 0; z-index: 0; pointer-events: none; display: flex; justify-content: center; align-items: center; opacity: 0.12; transform: rotate(-15deg); }
.watermark-text { font-size: 34px; font-weight: 900; color: #2ed573; border: 4px solid #2ed573; padding: 10px 20px; border-radius: 16px; text-transform: uppercase; }

/* EVAL FORM */
.eval-layout { display: flex; flex-direction: column; gap: 24px; }
.form-section { background: #f9f9fc; padding: 24px; border-radius: 16px; }
.form-section h4 { margin-top: 0; color: #111; font-weight: 800;}
.optional-survey-box { background: #fdfdfd; border: 1px dashed #ddd; }

/* Teacher Advice Inside Modal */
.teacher-advice-box { background: #fffcf8; border: 1px solid #f6e6d5; padding: 20px; border-radius: 16px; box-shadow: 0 4px 12px rgba(211,140,75, 0.05); }
.advice-header { margin-bottom: 8px; }
.advice-label { font-size: 14px; font-weight: 800; color: #d38c4b; }
.advice-text { margin: 0; font-size: 16px; font-weight: 600; color: #5f4a38; line-height: 1.6; font-style: italic; }

.error-msg { color: #ff4757; font-size: 12px; margin-top: 4px; }
.alert-box.error { background-color: #ffeef0; color: #ff4757; padding: 12px 16px; border-radius: 12px; margin-bottom: 16px; border-left: 4px solid #ff4757; }

/* Trans */
.fade-slide-enter-active, .fade-slide-leave-active { transition: all 0.3s ease; }
.fade-slide-enter-from { opacity: 0; transform: translateY(10px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-10px); }
</style>
