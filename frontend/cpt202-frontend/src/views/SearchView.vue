<template>
  <div class="search-view">
    <div class="search-hero">
      <h1 class="hero-title">探索校园机遇</h1>
      <p class="hero-subtitle">搜索项目、科研机会或合作伙伴</p>
      
      <div class="search-box-container">
        <el-input 
          v-model="searchQuery" 
          placeholder="输入关键字搜索..." 
          class="large-search-input"
          size="large"
          clearable
        >
          <template #prefix>
            <el-icon class="search-icon"><Search /></el-icon>
          </template>
          <template #append>
            <el-button type="primary" class="search-btn">搜索</el-button>
          </template>
        </el-input>
      </div>

      <div class="filter-chips">
        <el-tag 
          v-for="tag in quickFilters" 
          :key="tag" 
          round 
          effect="plain" 
          class="filter-tag"
          @click="searchQuery = tag"
        >
          {{ tag }}
        </el-tag>
      </div>
    </div>

    <div class="results-section">
      <div class="section-header">
        <h2>推荐内容</h2>
        <el-link type="primary">查看全部</el-link>
      </div>
      
      <el-empty description="暂无搜索结果，试着输入一些关键字吧" v-if="!hasResults" />
      
      <div class="mock-results" v-else>
        <!-- 这里将来会渲染搜索结果列表 -->
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Search } from '@element-plus/icons-vue'

const searchQuery = ref('')
const hasResults = ref(false)

const quickFilters = ['人工智能', '前端开发', '数据分析', '区块链', '生物工程', '心理学研究']
</script>

<style scoped>
.search-view {
  padding: 40px;
  max-width: 1000px;
  margin: 0 auto;
}

.search-hero {
  text-align: center;
  margin-bottom: 60px;
}

.hero-title {
  font-size: 2.8rem;
  font-weight: 800;
  color: #0f172a;
  margin-bottom: 12px;
}

.hero-subtitle {
  font-size: 1.1rem;
  color: #64748b;
  margin-bottom: 40px;
}

.search-box-container {
  max-width: 600px;
  margin: 0 auto 24px;
}

:deep(.large-search-input .el-input__wrapper) {
  border-radius: 20px 0 0 20px;
  height: 60px;
  font-size: 1.1rem;
  padding-left: 20px;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.08);
}

:deep(.large-search-input .el-input-group__append) {
  border-radius: 0 20px 20px 0 !important;
  background-color: #2563eb !important;
  border: none;
  padding: 0;
}

:deep(.search-btn) {
  height: 60px;
  width: 100px;
  color: white !important;
  font-size: 1.1rem;
  font-weight: 600;
  border: none;
  border-radius: 0 20px 20px 0;
}

.search-icon {
  font-size: 1.4rem;
  color: #94a3b8;
}

.filter-chips {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-tag {
  cursor: pointer;
  padding: 10px 18px;
  font-size: 0.9rem;
  border-color: rgba(37, 99, 235, 0.2);
  color: #2563eb;
  transition: all 0.2s;
}

.filter-tag:hover {
  background-color: #2563eb;
  color: white;
  transform: translateY(-2px);
}

.results-section {
  margin-top: 40px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  border-bottom: 1px solid #f1f5f9;
  padding-bottom: 12px;
}

.section-header h2 {
  font-size: 1.4rem;
  color: #1e293b;
  margin: 0;
}
</style>
