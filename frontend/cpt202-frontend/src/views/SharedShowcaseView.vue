<template>
    <section class="showcase-page">
        <section class="page-title plain-title">
            <h2>Past Showcase</h2>
            <p>
                {{ isChinese
                    ? '查看往届项目成果、优秀作品与项目详情。'
                    : 'Browse past projects, outstanding works, and project details.' }}
            </p>
        </section>

        <section class="timeline-section">
            <div class="timeline-top">
                <div class="timeline-heading">
                    <h3>{{ isChinese ? '年份时间轴' : 'Year Timeline' }}</h3>
                    <p>
                        {{ isChinese
                            ? '点击年份节点切换项目展示，或直接输入具体年份。'
                            : 'Click a year on the timeline or search by a specific year.' }}
                    </p>
                </div>

                <div class="year-search-box">
                    <span class="year-search-icon" aria-hidden="true">
                        <svg viewBox="0 0 24 24" fill="none">
                            <circle cx="11" cy="11" r="6.5"></circle>
                            <path d="M16 16L21 21"></path>
                        </svg>
                    </span>

                    <input
                        v-model="keywordQuery"
                        type="text"
                        :placeholder="isChinese ? '输入关键字搜索...' : 'Search keywords...'"
                        @keyup.enter="fetchShowcase"
                    >

                    <button
                        v-if="keywordQuery"
                        class="year-clear-btn"
                        type="button"
                        @click="keywordQuery = ''; fetchShowcase()"
                    >
                        ×
                    </button>
                </div>
            </div>

            <div class="timeline-wrap">
                <span class="timeline-line"></span>

                <button
                    class="timeline-node"
                    :class="{ active: selectedYear === 'all' }"
                    @click="selectedYear = 'all'; fetchShowcase()"
                >
                    <span class="dot"></span>
                    <span class="year-text">{{ isChinese ? '全部' : 'All' }}</span>
                </button>

                <button
                    v-for="year in yearOptions"
                    :key="year"
                    class="timeline-node"
                    :class="{ active: selectedYear === year }"
                    @click="selectedYear = year; fetchShowcase()"
                >
                    <span class="dot"></span>
                    <span class="year-text">{{ year }}</span>
                </button>
            </div>
        </section>

        <section class="toolbar-panel">
            <div class="toolbar-left">
                <label class="checkbox-row">
                    <input v-model="showExcellentOnly" type="checkbox">
                    <span>{{ isChinese ? '仅看优秀作品' : 'Outstanding only' }}</span>
                </label>

                <label class="checkbox-row">
                    <input v-model="showLikedOnly" type="checkbox">
                    <span>{{ isChinese ? '仅看已喜欢作品' : 'Liked only' }}</span>
                </label>
            </div>

            <div class="toolbar-right">
                <label for="sortSelect">{{ isChinese ? '排序方式' : 'Sort by' }}</label>
                <select id="sortSelect" v-model="sortBy">
                    <option value="likes">{{ isChinese ? '按点赞数' : 'By likes' }}</option>
                    <option value="year">{{ isChinese ? '按年份' : 'By year' }}</option>
                    <option value="title">{{ isChinese ? '按标题' : 'By title' }}</option>
                </select>
            </div>
        </section>

        <section class="project-grid">
            <article
                v-for="project in paginatedProjects"
                :key="project.id"
                class="project-card"
            >
                <div class="card-cover-wrap" style="overflow: hidden; width: 100%;">
                    <iframe v-if="project.cover && project.cover.endsWith('.pdf')" :src="project.cover + '#toolbar=0&navpanes=0&scrollbar=0&view=FitH'" class="card-cover" scrolling="no" frameborder="0" style="pointer-events: none; width: calc(100% + 24px); border: none;"></iframe>
                    <img v-else :src="project.cover" :alt="project.title" class="card-cover">

                    <span v-if="project.isExcellent" class="excellent-badge">
                        {{ isChinese ? '优秀作品' : 'Top 5%' }}
                    </span>

                    <span class="year-badge">{{ project.year }}</span>
                </div>

                <div class="card-body">
                    <div class="card-top">
                        <div class="title-block">
                            <h4>{{ project.title }}</h4>
                            <p>{{ project.department }} · {{ project.supervisor }}</p>
                        </div>

                        <button
                            class="like-btn"
                            :class="{ liked: project.liked }"
                            @click="toggleLike(project)"
                        >
                            <svg
                                class="heart-icon"
                                viewBox="0 0 24 24"
                                aria-hidden="true"
                            >
                                <path
                                    d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5C2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3C19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"
                                />
                            </svg>

                            <strong>{{ project.likes }}</strong>
                        </button>
                    </div>

                    <p class="project-summary">{{ project.summary }}</p>

                    <div class="tag-row">
                        <span v-for="tag in project.tags" :key="tag">{{ tag }}</span>
                    </div>

                    <div class="team-row">
                        <span class="team-label">{{ isChinese ? '团队成员' : 'Team' }}</span>
                        <span class="team-value">{{ project.team.join(', ') }}</span>
                    </div>

                    <div class="card-actions">
                        <button class="secondary-btn" style="flex:1;" @click="router.push({ name: 'student-project-detail', params: { projectCode: project.projectCode } })">查看详情</button>
                    </div>
                </div>
            </article>
        </section>

        <div class="pagination-wrapper" v-if="filteredProjects.length > 0">
            <el-pagination
                background
                layout="prev, pager, next"
                :total="filteredProjects.length"
                :page-size="6"
                v-model:current-page="currentPage"
                @current-change="handleCurrentChange"
            />
        </div>
    </section>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import api from '@/lib/api'

const router = useRouter()
const userStore = useUserStore()

const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const selectedYear = ref('all')
const keywordQuery = ref('')
const showExcellentOnly = ref(false)
const showLikedOnly = ref(false)
const sortBy = ref('likes')
const currentPage = ref(1)

const projects = ref([])
const yearOptions = ref([])

async function fetchShowcase() {
    try {
        const response = await api.get('/flow/showcase', {
            params: {
                keyword: keywordQuery.value,
                year: selectedYear.value === 'all' ? null : selectedYear.value
            }
        })
        projects.value = response.data?.data?.projects || []
        yearOptions.value = response.data?.data?.availableYears || []
        currentPage.value = 1
    } catch (e) {
        console.error('Failed to fetch showcase projects', e)
    }
}

const filteredProjects = computed(() => {
    let list = projects.value.map(project => ({ ...project }))

    if (showExcellentOnly.value) {
        list = list.filter(project => project.isExcellent)
    }

    if (showLikedOnly.value) {
        list = list.filter(project => project.liked)
    }

    if (sortBy.value === 'likes') {
        list.sort((a, b) => b.likes - a.likes)
    } else if (sortBy.value === 'year') {
        list.sort((a, b) => b.year - a.year)
    } else if (sortBy.value === 'title') {
        list.sort((a, b) => a.title.localeCompare(b.title))
    }

    return list
})

const paginatedProjects = computed(() => {
    const start = (currentPage.value - 1) * 6
    return filteredProjects.value.slice(start, start + 6)
})

function handleCurrentChange(val) {
    currentPage.value = val
    window.scrollTo({ top: 0, behavior: 'smooth' })
}

function toggleLike(project) {
    const target = projects.value.find(item => item.projectCode === project.projectCode)
    if (!target) return

    if (target.liked) {
        target.likes -= 1
        target.liked = false
    } else {
        target.likes += 1
        target.liked = true
    }
}

function goDetail(projectCode) {
    if (!projectCode) return
    
    // Determine the correct route based on user identity (though this is SharedShowcase, usually accessed by students here)
    const userInfo = JSON.parse(localStorage.getItem('user-info') || '{}')
    const role = userInfo.identity || 'STUDENT'
    
    if (role === 'STUDENT') {
        router.push({ name: 'student-project-detail', params: { projectCode } })
    } else {
        // Teachers might not have a detail view yet, or it's different. 
        // For now, let's just stick to student navigation as requested for the Student workflow.
        ElMessage.info('Detail view for teachers is under development.')
    }
}

onMounted(() => {
    fetchShowcase()
})
</script>

<style scoped>
.showcase-page {
    display: flex;
    flex-direction: column;
    gap: 22px;
    color: #1f2f46;
}

.page-title {
    padding: 4px 2px 2px;
}

.page-title h2 {
    margin: 0 0 12px;
    font-size: 45px;
    line-height: 1.05;
    font-weight: 400;
    letter-spacing: -1px;
    color: #23357a;
}

.page-title p {
    margin: 0;
    font-size: 18px;
    color: #7f8fb0;
    line-height: 1.6;
}

.plain-title {
    background: transparent;
    border: none;
    border-radius: 0;
    box-shadow: none;
}

.timeline-section {
    background: #ffffff;
    border: 1px solid #e2eaf2;
    border-radius: 22px;
    padding: 22px 24px 18px;
    box-shadow: 0 10px 24px rgba(25, 60, 110, 0.06);
}

.timeline-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 18px;
}

.timeline-top h3 {
    margin: 0 0 6px;
    color: #183b63;
}

.timeline-top p {
    margin: 0;
    color: #7a8ca3;
}

.timeline-wrap {
    position: relative;
    display: flex;
    align-items: flex-start;
    gap: 0;
    padding: 10px 0 0;
    width: 100%;
}

.timeline-line {
    position: absolute;
    top: 18px;
    left: 36px;
    right: 0;
    height: 3px;
    background: linear-gradient(90deg, #f6b4b4 0%, #f77575 100%);
    border-radius: 999px;
    z-index: 0;
}

.timeline-node {
    position: relative;
    z-index: 1;
    width: 90px;
    flex: 0 0 90px;
    border: none;
    background: transparent;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    cursor: pointer;
    padding: 0;
}

.timeline-node .dot {
    width: 18px;
    height: 18px;
    border-radius: 50%;
    background: #fff7ef;
    border: 3px solid #e7857a;
    box-shadow: 0 0 0 4px #fff;
    transition: all 0.2s ease;
}

.timeline-node .year-text {
    font-size: 15px;
    font-weight: 700;
    color: #9b7b63;
    transition: all 0.2s ease;
}

.timeline-node.active .dot {
    background: #ff6767;
    border-color: #ff6767;
    box-shadow: 0 0 0 4px #fff, 0 8px 20px rgba(217, 130, 43, 0.25);
}

.timeline-node.active .year-text {
    color: #b6651a;
}

.toolbar-panel,
.project-card {
    background: #ffffff;
    border: 1px solid #e2eaf2;
    box-shadow: 0 10px 24px rgba(25, 60, 110, 0.06);
}

.toolbar-panel {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    border-radius: 22px;
    padding: 22px 24px;
}

.checkbox-row {
    display: flex;
    align-items: center;
    gap: 10px;
    color: #334a66;
    font-weight: 600;
}

.checkbox-row input {
    accent-color: #d9822b;
}

.toolbar-right {
    display: flex;
    align-items: center;
    gap: 10px;
    color: #516982;
}

.toolbar-right select {
    height: 40px;
    border: 1px solid #d8e4f0;
    border-radius: 12px;
    padding: 0 12px;
    color: #27476a;
    background: #ffffff;
}

.project-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 20px;
}

.project-card {
    border-radius: 24px;
    overflow: hidden;
}

.card-cover-wrap {
    position: relative;
    height: 540px;
    background: #dce8f4;
}

.card-cover {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
}

.excellent-badge,
.year-badge {
    position: absolute;
    top: 16px;
    border-radius: 999px;
    padding: 7px 12px;
    font-size: 12px;
    font-weight: 700;
}

.excellent-badge {
    left: 16px;
    background: linear-gradient(135deg, #ffdc91 0%, #f0b64d 100%);
    color: #5c3e00;
}

.year-badge {
    right: 16px;
    background: rgba(15, 33, 58, 0.72);
    color: #ffffff;
}

.card-body {
    padding: 20px;
}

.card-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 14px;
}

.title-block h4 {
    margin: 0 0 8px;
    font-size: 20px;
    color: #193a61;
}

.title-block p {
    margin: 0;
    color: #72859b;
    font-size: 14px;
}

.like-btn {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    border: 1px solid #ffd0d0;
    background: #fff8f8;
    color: #ff6767;
    border-radius: 14px;
    padding: 10px 14px;
    cursor: pointer;
    font-weight: 700;
    transition: all 0.2s ease;
}

.like-btn .heart-icon {
    width: 18px;
    height: 18px;
    flex-shrink: 0;
}

.like-btn .heart-icon path {
    fill: transparent;
    stroke: #ff6767;
    stroke-width: 2;
    transition: all 0.2s ease;
}

.like-btn.liked {
    background: #fff1f1;
    color: #ff6767;
    border-color: #ffb3b3;
}

.like-btn.liked .heart-icon path {
    fill: #ff6767;
    stroke: #ff6767;
}

.project-summary {
    margin: 0 0 16px;
    color: #53677f;
    line-height: 1.75;
}

.tag-row {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    margin-bottom: 16px;
}

.tag-row span {
    background: #eef4fb;
    color: #365d86;
    border-radius: 999px;
    padding: 8px 12px;
    font-size: 12px;
    font-weight: 700;
}

.team-row {
    margin-bottom: 18px;
    color: #5d7188;
    line-height: 1.7;
}

.team-label {
    font-weight: 700;
    margin-right: 8px;
    color: #294b72;
}

.card-actions {
    display: flex;
    gap: 12px;
}

.primary-btn,
.secondary-btn {
    flex: 1;
    border: none;
    border-radius: 14px;
    padding: 12px 16px;
    font-weight: 700;
    cursor: pointer;
}

.primary-btn {
    background: linear-gradient(135deg, #2f5f91 0%, #4c79aa 100%);
    color: #ffffff;
}

.secondary-btn {
    background: #edf4fb;
    color: #2d567f;
}

.preview-box {
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.preview-cover {
    width: 100%;
    height: 260px;
    object-fit: cover;
    border-radius: 16px;
}

.preview-content h3 {
    margin: 0 0 8px;
    color: #193a61;
}

.preview-meta {
    margin: 0 0 12px;
    color: #71859b;
}

.preview-text {
    margin: 0 0 14px;
    color: #566b83;
    line-height: 1.8;
}

.preview-team {
    margin: 0;
    color: #566b83;
}

.toolbar-left {
    display: flex;
    align-items: center;
    gap: 24px;
    flex-wrap: wrap;
}

.timeline-heading {
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.year-search-box {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 220px;
    height: 46px;
    padding: 0 14px;
    background: #ffffff;
    border: 1px solid #f0c8a2;
    border-radius: 999px;
    flex-shrink: 0;
    transition: all 0.2s ease;
}

.year-search-box:focus-within {
    border-color: #d9822b;
    box-shadow: 0 0 0 3px rgba(217, 130, 43, 0.12);
}

.year-search-icon {
    width: 16px;
    height: 16px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: #c98b55;
    flex-shrink: 0;
}

.year-search-icon svg {
    width: 16px;
    height: 16px;
    stroke: currentColor;
    stroke-width: 1.8;
    stroke-linecap: round;
    stroke-linejoin: round;
}

.year-search-box input {
    flex: 1;
    min-width: 0;
    height: 100%;
    border: none;
    background: transparent;
    color: #b6651a;
    font-size: 15px;
    font-weight: 600;
    outline: none;
}

.year-search-box input::placeholder {
    color: #de6800;
    font-weight: 500;
}

.year-clear-btn {
    border: none;
    background: transparent;
    color: #c98b55;
    font-size: 18px;
    line-height: 1;
    cursor: pointer;
    padding: 0;
    flex-shrink: 0;
}

@media (max-width: 1100px) {
    .project-grid {
        grid-template-columns: 1fr;
    }
}

@media (max-width: 760px) {
    .timeline-top,
    .toolbar-panel,
    .card-top,
    .card-actions {
        flex-direction: column;
        align-items: stretch;
    }

    .timeline-line {
        left: 40px;
        right: 40px;
    }

    .timeline-node {
        width: 96px;
        flex-basis: 96px;
    }

    .year-search-box input {
        width: 100%;
    }
}

.pagination-wrapper {
    display: flex;
    justify-content: center;
    padding: 24px 0;
}
</style>