<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 1</p>
        <h2>Account Cleanup</h2>
        <p class="muted">
          Filter accounts by role, department, or keyword. Deleting a teacher archives their projects; deleting a student withdraws applications and removes team membership.
        </p>
      </div>
      <el-button plain @click="fetchDashboard">Refresh</el-button>
    </section>

    <section class="filter-card">
      <el-input v-model="keyword" placeholder="Search name, username, student ID, or staff ID" clearable />
      <el-select v-model="identityFilter" clearable placeholder="Role">
        <el-option label="Student" value="STUDENT" />
        <el-option label="Teacher" value="TEACHER" />
        <el-option label="Admin" value="ADMIN" />
      </el-select>
      <el-select v-model="departmentFilter" clearable placeholder="Department">
        <el-option v-for="item in departments" :key="item" :label="item" :value="item" />
      </el-select>
    </section>

    <section class="table-card">
      <div v-for="account in filteredAccounts" :key="account.accountId" class="account-row">
        <div>
          <strong>{{ account.displayName }}</strong>
          <p>{{ identityText(account.identity) }} / {{ account.department || 'Department missing' }} / {{ account.username }}</p>
        </div>
        <div class="action-side">
          <span class="muted">Projects {{ account.projectCount }} / Applications {{ account.applicationCount }}</span>
          <el-button v-if="account.identity !== 'ADMIN'" type="danger" plain @click="confirmDelete(account)">Delete Account</el-button>
        </div>
      </div>
      <div v-if="!filteredAccounts.length" class="empty-state">No accounts match the current filters.</div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminDashboard } from './useAdminDashboard'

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
  if (identity === 'STUDENT') return 'Student'
  if (identity === 'TEACHER') return 'Teacher'
  if (identity === 'ADMIN') return 'Admin'
  return identity
}

async function confirmDelete(account) {
  try {
    await ElMessageBox.confirm(
      `Delete ${account.displayName} (${identityText(account.identity)}) and run cascading cleanup?`,
      'First Confirmation',
      { confirmButtonText: 'Continue', cancelButtonText: 'Cancel', type: 'warning' }
    )
    await ElMessageBox.confirm(
      `Final confirmation: deleting ${account.displayName} cannot be undone and will update related projects, applications, and memberships. Continue?`,
      'Permanent Deletion',
      { confirmButtonText: 'Delete', cancelButtonText: 'Cancel', type: 'warning' }
    )
    const response = await deleteAccount(account.accountId)
    ElMessage.success(response.data?.message || 'Account deleted.')
    await fetchDashboard()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || 'Account deletion failed.')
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
.empty-state {
  border: 1px dashed #d8dbe8;
  border-radius: 14px;
  padding: 18px;
  color: #7d8198;
  background: #fff;
  text-align: center;
}
@media (max-width: 720px) {
  .filter-card {
    grid-template-columns: 1fr;
  }
  .hero-card, .account-row { flex-direction: column; align-items: flex-start; }
  .action-side { justify-content: flex-start; }
}
</style>
