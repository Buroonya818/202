<template>
  <section class="teacher-workspace">
    <section class="page-title">
      <h2>组员管理核心区 (Workspace)</h2>
      <p>管理您的在研小组名册，审批异常退组流转，并完成期末的双向评价和问卷调查。</p>
    </section>

    <!-- Workspace Tabs -->
    <div class="hub-tabs-wrapper">
      <div class="hub-tabs">
        <button class="tab-btn" :class="{ active: viewMode === 'active' }" @click="viewMode = 'active'">
          在研组员名册 (Active Members)
        </button>
        <button class="tab-btn" :class="{ active: viewMode === 'archived' }" @click="viewMode = 'archived'">
          历史结课档案 (Archived)
        </button>
      </div>
    </div>

    <transition name="fade-slide" mode="out-in">
      <!-- Active Member List -->
      <div v-if="viewMode === 'active'" key="active" class="project-grid roster-grid">
        <div 
          v-for="member in activeMembers" 
          :key="member.id" 
          class="project-card"
          :class="{'warning-card': member.status === 'PENDING_TERMINATION'}"
        >
          <div class="card-header">
            <h4>{{ member.studentName }}</h4>
            <span class="status-badge" :class="member.status.toLowerCase()">
              {{ member.status === 'PENDING_TERMINATION' ? '异常：正在申请退组' : '状态正常' }}
            </span>
          </div>
          <p class="teacher-name">在研项目：{{ member.projectTitle }}</p>
          
          <div class="card-body">
            <p><strong>学生学号：</strong>{{ member.studentId }}</p>
            <p v-if="member.status === 'ACTIVE'" class="muted-info">
              该名组员状态正常，正跟随项目进度开发中。
            </p>
            <p v-if="member.status === 'PENDING_TERMINATION'" class="alert-text">
              <strong>系统警告：</strong> 该生于今日发起了非正常退队流转单，请尽快审批处理！如果长久不处理将阻塞该生未来的系统投递资格。
            </p>
          </div>

          <div class="card-actions" :class="{'center-action': member.status === 'PENDING_TERMINATION'}">
            <!-- Normal state actions -->
            <button v-if="member.status === 'ACTIVE'" class="secondary-btn">查看该生档案</button>
            <button v-if="member.status === 'ACTIVE'" class="secondary-btn">工作台详情</button>

            <!-- Pending termination actions -->
            <template v-if="member.status === 'PENDING_TERMINATION'">
              <button class="primary-btn danger-pulse" @click="openTerminationDetail(member)">立刻查阅并处理退队凭证</button>
            </template>
          </div>
        </div>
      </div>

      <!-- Closed Member List -->
      <div v-else-if="viewMode === 'archived'" key="archived" class="project-grid">
        <div v-for="member in archivedMembers" :key="member.id" class="project-card">
          
          <div v-if="member.isEvaluated" class="watermark-overlay">
            <span class="watermark-text">✅ Completed</span>
          </div>

          <div class="card-header">
            <h4>{{ member.studentName }}</h4>
            <span class="status-badge closed">CLOSED</span>
          </div>
          <p class="teacher-name">所属历史项目：{{ member.projectTitle }}</p>

          <div class="card-actions center-action">
            <button class="primary-btn" @click="openEvaluationDialog(member)">
              {{ member.isEvaluated ? '重新预览您的结项问卷与评语' : '填写组员结项系统问卷 (必做)' }}
            </button>
          </div>
        </div>
      </div>
    </transition>

    <!-- Handle Termination Review Dialog -->
    <el-dialog v-model="terminationDetailDialog" width="600px" title="组员异常退组审批案卷">
      <div class="dialog-copy">
        <h3>{{ selectedMember?.studentName }} 提交的离队请愿书</h3>
        <p class="muted">审查该组员洋洋洒洒写的长条理由，决定是否予以放行。</p>
      </div>
      
      <div class="reason-paper">
        <strong>“</strong>{{ selectedMember?.terminationReason }}<strong>”</strong>
      </div>

      <template #footer>
        <el-button type="danger" plain @click="openRejectDialog(selectedMember)">无情驳回 (保持组籍)</el-button>
        <el-button type="primary" @click="approveTermination(selectedMember)">批准同意 (释放名额)</el-button>
      </template>
    </el-dialog>


    <!-- Reject Termination Dialog -->
    <el-dialog v-model="rejectDialogVisible" width="500px" title="驳回退组申请" align-center>
      <div class="dialog-copy">
        <h3 style="color: #ff4757;">拒绝 {{ selectedMember?.studentName }}</h3>
        <p class="muted">既然不允许其离开，就必须要用留言告知他您强势驳回的具体原因！</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="导师驳回理由清单 (强制要求)" :class="{ 'is-error': rejectError }">
          <el-input 
            v-model="rejectReason" 
            type="textarea" 
            :rows="4" 
            placeholder="例如：马上交差了现在不能跑路，给我好好搬砖..." 
            @input="rejectError = false"
          />
          <div v-if="rejectError" class="error-msg">驳回收起刀落，但必须要留言留白！</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="submitReject">确认打回申请书</el-button>
      </template>
    </el-dialog>

    <!-- Final Evaluation Dialog (Now Includes Similar Survey to Student) -->
    <el-dialog v-model="evalDialogVisible" width="70%" title="结课综合判定与反馈表" destroy-on-close align-center>
      <div class="dialog-copy">
        <h3>对组成员 {{ selectedMember?.studentName }} 所作所为的归档盘点</h3>
        <p class="muted">{{ selectedMember?.isEvaluated ? '表单已固化存档。' : '填写完成后不可修改，您的长句叮嘱会同步显示在学生端的结项卡片里。您同时可以选择性填写对系统的感受。' }}</p>
      </div>

      <div class="eval-layout">
        <el-form label-position="top" :disabled="selectedMember?.isEvaluated">
          
          <!-- Core Advice -->
          <div class="form-section">
            <h4>学术与合作评价 (学生端可看 · 强制要求)</h4>
            <el-form-item label="写下一段您对该生此年度参与研究过程的定性指导或评价：" :class="{ 'is-error': evalError }">
              <el-input 
                v-model="evalForm.advice" 
                type="textarea" 
                :rows="6" 
                placeholder="这位同学在长达一年的研究里奉献了什么？有何不足与优异？" 
                maxlength="2000"
                show-word-limit
                @input="evalError = false"
              />
              <div v-if="evalError" class="error-msg">给学生留下毕业前的期许与肯定吧，此处不可空白交卷。</div>
            </el-form-item>
          </div>

          <el-divider />

          <!-- Optional Teacher Survey -->
          <div class="form-section optional-survey-box">
            <h4>管理员向反馈问卷 (管理员专用 · 选考)</h4>
            <el-form-item label="1. 您觉得现在的盲审匹配系统和退组风控做得咋样？">
              <el-radio-group v-model="evalForm.survey.sys_efficiency">
                <el-radio label="Very Good">非常智能高效</el-radio>
                <el-radio label="Good">中规中矩勉强行</el-radio>
                <el-radio label="Bad">体验极其反人类</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="2. 请给教务处系统管理大大提几句良言：">
              <el-input v-model="evalForm.survey.suggestions" type="text" placeholder="..." />
            </el-form-item>
          </div>
        </el-form>
      </div>

      <template #footer>
        <el-button @click="evalDialogVisible = false">{{ selectedMember?.isEvaluated ? '关闭归档记录' : '取消' }}</el-button>
        <el-button v-if="!selectedMember?.isEvaluated" type="primary" @click="submitEvaluation">敲下定音锤并上锁存档</el-button>
      </template>
    </el-dialog>

  </section>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const viewMode = ref('active')

// --- Mock Data ---
const activeMembers = ref([
  {
    id: 1,
    studentName: '张三疯',
    studentId: '1902030',
    projectTitle: '基于大语言模型的自然语言交互架构',
    status: 'ACTIVE',
    terminationReason: ''
  },
  {
    id: 2,
    studentName: '李四维',
    studentId: '2019343',
    projectTitle: '基于大语言模型的自然语言交互架构',
    status: 'PENDING_TERMINATION',
    terminationReason: '老师您好，因为我下学期要转院了，实在是非常抱歉占用了您的名额，由于我接下来的课题是研究天文学而且不在该校区了，所以可能连组会都无法来参与了，真的是万分抱歉恳请放行！'
  },
  {
    id: 5,
    studentName: '赵铁柱',
    studentId: '2209121',
    projectTitle: '大数据云原生分析底座搭建',
    status: 'ACTIVE',
    terminationReason: ''
  }
])

const archivedMembers = ref([
  {
    id: 3,
    studentName: '王五缺',
    studentId: '1802931',
    projectTitle: '分布式云盘项目',
    isEvaluated: false,
    teacherAdvice: ''
  },
  {
    id: 4,
    studentName: '赵六条',
    studentId: '1839211',
    projectTitle: '分布式云盘项目',
    isEvaluated: true,
    teacherAdvice: '这位同学非常努力，前后端都信手拈来，非常期望还能看到他更多的作品。'
  }
])
// --- End Mock Data ---

// --- Logic: Terminations ---
const terminationDetailDialog = ref(false)
const selectedMember = ref(null)

function openTerminationDetail(member) {
  selectedMember.value = member
  terminationDetailDialog.value = true
}

function approveTermination(member) {
  ElMessageBox.confirm(
    '如果同意该生的退组，项目将被重新释放出1个可申请的空余名额槽位，这在系统流转上是不可逆的。是否确定核准？',
    '最后核检警告',
    { confirmButtonText: '确定核准', cancelButtonText: '等我再想想', type: 'warning' }
  ).then(() => {
    activeMembers.value = activeMembers.value.filter(m => m.id !== member.id)
    terminationDetailDialog.value = false
    ElMessage.success('已同意离队协议书！项目容量槽回血并更新了全网大厅状态。')
  }).catch(() => {})
}

// --- Logic: Reject Termination ---
const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const rejectError = ref(false)

function openRejectDialog(member) {
  rejectReason.value = ''
  rejectError.value = false
  rejectDialogVisible.value = true
}

function submitReject() {
  if (!rejectReason.value.trim()) {
    rejectError.value = true
    return
  }
  selectedMember.value.status = 'ACTIVE'
  ElMessage.success('已飞出一封退组驳回令，由于强管控，学生已恢复至【状态正常】！')
  rejectDialogVisible.value = false
  terminationDetailDialog.value = false
}

// --- Logic: Evaluation ---
const evalDialogVisible = ref(false)
const evalError = ref(false)
const evalForm = reactive({
  advice: '',
  survey: {
    sys_efficiency: '',
    suggestions: ''
  }
})

function openEvaluationDialog(member) {
  selectedMember.value = member
  if (!member.isEvaluated) {
    evalForm.advice = ''
    evalForm.survey.sys_efficiency = ''
    evalForm.survey.suggestions = ''
  } else {
    // Read-only mock binding
    evalForm.advice = member.teacherAdvice
    evalForm.survey.sys_efficiency = 'Very Good'
    evalForm.survey.suggestions = '界面终于改好看了！'
  }
  evalError.value = false
  evalDialogVisible.value = true
}

function submitEvaluation() {
  if (!evalForm.advice.trim()) {
    evalError.value = true
    return
  }
  selectedMember.value.isEvaluated = true
  selectedMember.value.teacherAdvice = evalForm.advice
  ElMessage.success('系统回写成功！闭环达成，学生此时已能在其主页查验您的评语长信。')
  evalDialogVisible.value = false
}
</script>

<style scoped>
.teacher-workspace { display: flex; flex-direction: column; }
.page-title { margin-bottom: 24px; }
.page-title h2 { font-size: 28px; font-weight: 800; color: #111; margin: 0 0 8px; }
.page-title p { color: #6c7293; margin: 0; font-size: 14px; }

/* HUB TABS */
.hub-tabs-wrapper { display: flex; justify-content: flex-start; margin-bottom: 30px; }
.hub-tabs { display: inline-flex; background-color: #e5cdb2; border-radius: 9999px; padding: 6px; }
.tab-btn { border: none; background: transparent; padding: 10px 24px; border-radius: 9999px; font-size: 15px; font-weight: 700; color: #87613b; cursor: pointer; transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); }
.tab-btn:hover { color: #3b2b20; }
.tab-btn.active { background-color: #ffffff; color: #d35d43; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }

/* CARDS vs ROSTER */
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(350px, 1fr)); gap: 24px; }

/* Special styling for active roster makes healthy members cleaner */
.project-card {
  position: relative; background: white; border-radius: 16px; padding: 24px; display: flex; flex-direction: column; overflow: hidden;
  border: 1px solid #efe7db; transition: box-shadow 0.3s ease; box-shadow: 0 2px 10px rgba(0,0,0,0.02);
}
.warning-card { border: 2px solid #ff4757; box-shadow: 0 8px 24px rgba(255, 71, 87, 0.15); }

.card-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 8px; }
.card-header h4 { font-size: 20px; color: #3b2b20; margin: 0; font-weight: 800; }

.status-badge { font-size: 11px; padding: 4px 10px; border-radius: 999px; font-weight: 700; }
.status-badge.active { background: #effff0; color: #1fb922; border:1px solid #1fb922; }
.status-badge.pending_termination { background: #ffe9d9; color: #ff8c3a; }
.status-badge.closed { background: #f0ece8; color: #9a8a7a; }

.teacher-name { color: #9a8a7a; font-size: 13px; font-weight: 600; margin: 0 0 16px 0; }
.card-body { color: #7f756a; font-size: 14px; line-height: 1.6; flex: 1; margin-bottom: 24px; }
.muted-info { color: #aaa; font-style: italic; }
.alert-text { color: #ff4757; background: #fff0f2; padding: 12px; border-radius: 8px; margin-top: 10px; font-size: 13px;}

/* ACTIONS */
.card-actions { display: flex; gap: 12px; margin-top: auto; justify-content: flex-end;}
.center-action { justify-content: center; width: 100%;}
.primary-btn { background: #d35d43; color: white; border: none; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; transition: 0.2s; }
.primary-btn:hover { background: #b04e38;}
.secondary-btn { background: #faf9f6; color: #7f756a; border: 1px solid #efe7db; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; }
.secondary-btn:hover { background: #f0ece8; }
.danger-pulse { animation: pulseWarning 2s infinite; }

@keyframes pulseWarning {
  0% { box-shadow: 0 0 0 0 rgba(255, 71, 87, 0.4); }
  70% { box-shadow: 0 0 0 10px rgba(255, 71, 87, 0); }
  100% { box-shadow: 0 0 0 0 rgba(255, 71, 87, 0); }
}

/* REASON PAPER STYLING */
.reason-paper { background: #fdfaf6; padding: 20px; border-radius: 8px; color: #3b2b20; font-size: 15px; font-family: serif; border-left: 4px solid #d35d43; margin-bottom: 20px; line-height: 1.7;}

/* WATERMARK */
.watermark-overlay { position: absolute; top: 0; left: 0; right: 0; bottom: 0; z-index: 0; pointer-events: none; display: flex; justify-content: center; align-items: center; opacity: 0.12; transform: rotate(-15deg); }
.watermark-text { font-size: 30px; font-weight: 900; color: #2ed573; border: 4px solid #2ed573; padding: 10px 20px; border-radius: 16px; text-transform: uppercase; }

/* EVAL FORM */
.eval-layout { display: flex; flex-direction: column; gap: 24px; }
.form-section { background: #faf9f6; padding: 24px; border-radius: 16px; border: 1px solid #efe7db;}
.form-section h4 { margin-top: 0; color: #3b2b20; font-weight: 800;}
.optional-survey-box { background: #ffffff; border: 1px dashed #ccc; }

/* Modals */
.error-msg { color: #ff4757; font-size: 12px; margin-top: 4px; }

/* Trans */
.fade-slide-enter-active, .fade-slide-leave-active { transition: all 0.3s ease; }
.fade-slide-enter-from { opacity: 0; transform: translateY(10px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-10px); }
</style>
