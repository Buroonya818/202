<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 1</p>
        <h2>账号删除与级联清理</h2>
        <p class="muted">支持按角色、院系和关键词筛选账号。删除教师会归档项目，删除学生会撤销申请并移除成员关系。</p>
      </div>
      <el-button plain @click="fetchDashboard">刷新</el-button>
    </section>

    <section class="filter-card">
      <el-input v-model="keyword" placeholder="搜索姓名、用户名、学号或工号" clearable />
      <el-select v-model="identityFilter" clearable placeholder="角色筛选">
        <el-option label="学生" value="STUDENT" />
        <el-option label="教师" value="TEACHER" />
        <el-option label="管理员" value="ADMIN" />
      </el-select>
      <el-select v-model="departmentFilter" clearable placeholder="院系筛选">
        <el-option v-for="item in departments" :key="item" :label="item" :value="item" />
      </el-select>
    </section>

    <section class="table-card">
      <div v-for="account in filteredAccounts" :key="account.accountId" class="account-row">
        <div>
          <strong>{{ account.displayName }}</strong>
          <p>{{ identityText(account.identity) }} · {{ account.department || '未填写院系' }} · {{ account.username }}</p>
        </div>
        <div class="action-side">
          <span class="muted">项目 {{ account.projectCount }} · 申请 {{ account.applicationCount }}</span>
          <el-button v-if="account.identity !== 'ADMIN'" type="danger" plain @click="confirmDelete(account)">删除账号</el-button>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { dashboard, fetchDashboard, deleteAccount } = useAdminDashboard()
const keyword = ref('')
const identityFilter = ref('')
const departmentFilter = ref('')
const activeAccounts = computed(() => (dashboard.value.accounts || []).filter((account) => account.active))
const departments = computed(() =>
  [...new Set(activeAccounts.value.map((account) => account.department).filter(Boolean))].sort((a, b) => String(a).localeCompare(String(b)))
)
const filteredAccounts = computed(() =>
  activeAccounts.value.filter((account) => {
    const query = keyword.value.trim().toLowerCase()
    const matchesKeyword =
      !query ||
      [account.displayName, account.username, account.accountId, account.department]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(query))
    const matchesIdentity = !identityFilter.value || account.identity === identityFilter.value
    const matchesDepartment = !departmentFilter.value || account.department === departmentFilter.value
    return matchesKeyword && matchesIdentity && matchesDepartment
  })
)

function identityText(identity) {
  if (identity === 'STUDENT') return '学生'
  if (identity === 'TEACHER') return '教师'
  if (identity === 'ADMIN') return '管理员'
  return identity
}

async function confirmDelete(account) {
  try {
    await ElMessageBox.confirm(
      `确认删除 ${account.displayName}（${identityText(account.identity)}）并执行级联清理吗？`,
      '第一次确认：删除账号',
      { confirmButtonText: '继续', cancelButtonText: '取消', type: 'warning' }
    )
    await ElMessageBox.confirm(
      `这是最后确认。删除 ${account.displayName} 后将无法恢复，并会触发相关项目/申请的级联清理。是否确认执行？`,
      '第二次确认：不可恢复',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'error' }
    )
    const response = await deleteAccount(account.accountId)
    ElMessage.success(response.data?.message || '账号已删除。')
    await fetchDashboard()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || '账号删除失败。')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .table-card, .filter-card { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, p { margin: 0; }
.muted { color: #7d8198; }
.filter-card { display: grid; grid-template-columns: 1.6fr 1fr 1fr; gap: 14px; }
.table-card { display: grid; gap: 14px; }
.account-row {
  display: flex; justify-content: space-between; align-items: center; gap: 16px; padding: 18px;
  border-radius: 18px; background: #fffaf6;
}
.action-side { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; justify-content: flex-end; }
@media (max-width: 720px) {
  .filter-card {
    grid-template-columns: 1fr;
  }
  .hero-card, .account-row { flex-direction: column; align-items: flex-start; }
  .action-side { justify-content: flex-start; }
}
</style>
