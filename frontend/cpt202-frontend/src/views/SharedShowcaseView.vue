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
                :key="project.projectCode"
                class="project-card"
            >
                <div class="card-cover-wrap" style="overflow: hidden; width: 100%;">
                    <iframe v-if="project.cover && project.cover.endsWith('.pdf')" :src="project.cover + '#toolbar=0&navpanes=0&scrollbar=0&view=Fit'" class="card-cover pdf-cover" scrolling="no" frameborder="0" style="pointer-events: none; border: none;"></iframe>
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
                            :disabled="likeSubmittingMap[project.projectCode]"
                            @click="toggleLike(project)"
                        >
                            <svg
                                class="heart-icon"
                                viewBox="0 0 24 24"
                                aria-hidden="true"
                                fill="none"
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
                        <button class="secondary-btn" style="flex:1;" @click="goDetail(project.projectCode)">查看详情</button>
                    </div>
                </div>
            </article>
        </section>

        <div class="pagination-wrapper" v-if="filteredProjects.length > 0">
            <el-pagination
                background
                layout="prev, pager, next"
                :total="filteredProjects.length"
                :page-size="8"
                v-model:current-page="currentPage"
                @current-change="handleCurrentChange"
            />
        </div>
    </section>
</template>

<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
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
const likeSubmittingMap = reactive({})
const isTeacher = computed(() => userStore.identity === 'TEACHER')

function unwrapResult(response, fallbackMessage) {
    const payload = response?.data
    if (payload && typeof payload === 'object' && 'code' in payload && payload.code !== 200) {
        throw new Error(payload.message || fallbackMessage)
    }
    return payload?.data ?? payload
}

function normalizeProject(project) {
    return {
        ...project,
        tags: Array.isArray(project?.tags) ? project.tags : [],
        team: Array.isArray(project?.team) ? project.team : [],
        likes: Number(project?.likes || 0),
        liked: project?.liked === true,
        isExcellent: project?.isExcellent === true
    }
}

async function fetchShowcase() {
    try {
        const response = await api.get('/flow/showcase', {
            params: {
                keyword: keywordQuery.value,
                year: selectedYear.value === 'all' ? null : selectedYear.value
            }
        })
        const data = unwrapResult(response, isChinese.value ? '加载优秀作品失败。' : 'Failed to load showcase projects.')
        projects.value = (data?.projects || []).map(normalizeProject)
        yearOptions.value = data?.availableYears || []
        currentPage.value = 1
    } catch (e) {
        console.error('Failed to fetch showcase projects', e)
        ElMessage.error(e.response?.data?.message || e.message || (isChinese.value ? '加载优秀作品失败。' : 'Failed to load showcase projects.'))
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
    const start = (currentPage.value - 1) * 8
    return filteredProjects.value.slice(start, start + 8)
})

function handleCurrentChange(val) {
    currentPage.value = val
    window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function toggleLike(project) {
    const target = projects.value.find(item => item.projectCode === project.projectCode)
    if (!target || likeSubmittingMap[project.projectCode]) return

    likeSubmittingMap[project.projectCode] = true
    const previousLiked = target.liked === true
    const previousLikes = Number(target.likes || 0)

    target.liked = !previousLiked
    target.likes = Math.max(0, previousLikes + (previousLiked ? -1 : 1))

    try {
        const response = previousLiked
            ? await api.delete(`/flow/showcase/${project.projectCode}/like`)
            : await api.post(`/flow/showcase/${project.projectCode}/like`)
        unwrapResult(response, isChinese.value ? '点赞更新失败。' : 'Failed to update like status.')
    } catch (error) {
        target.liked = previousLiked
        target.likes = previousLikes
        ElMessage.error(error.response?.data?.message || error.message || (isChinese.value ? '点赞更新失败。' : 'Failed to update like status.'))
    } finally {
        likeSubmittingMap[project.projectCode] = false
    }
}

function goDetail(projectCode) {
    if (!projectCode) return
    const routeName = isTeacher.value ? 'teacher-project-detail' : 'student-project-detail'
    router.push({ name: routeName, params: { projectCode } })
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
    border-radius: 12px;
    border: 1px solid #d2dceb;
    padding: 8px 12px;
    color: #183b63;
}

.toolbar-left {
    display: flex;
    align-items: center;
    gap: 18px;
    flex-wrap: wrap;
}

.project-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 22px;
}

.project-card {
    border-radius: 24px;
    overflow: hidden;
    display: flex;
    flex-direction: column;
}

.card-cover-wrap {
    position: relative;
    height: 240px;
    background: #f4f7fb;
}

.card-cover {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
}

.pdf-cover {
    width: 100%;
    height: 100%;
    background: #ffffff;
}

.excellent-badge,
.year-badge {
    position: absolute;
    top: 14px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border-radius: 999px;
    padding: 8px 14px;
    font-size: 13px;
    font-weight: 700;
    backdrop-filter: blur(8px);
}

.excellent-badge {
    left: 14px;
    background: rgba(255, 235, 170, 0.72);
    color: #8a6700;
    border: 1px solid rgba(214, 176, 66, 0.45);
    box-shadow: 0 6px 16px rgba(214, 176, 66, 0.14);
}

.year-badge {
    right: 14px;
    background: rgba(255, 255, 255, 0.92);
    color: #183b63;
}

.card-body {
    padding: 22px;
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.card-top {
    display: flex;
    justify-content: space-between;
    gap: 14px;
}

.title-block h4 {
    margin: 0 0 8px;
    font-size: 22px;
    line-height: 1.3;
    color: #183b63;
}

.title-block p,
.project-summary,
.team-row {
    margin: 0;
    color: #6d7b91;
    line-height: 1.7;
}

.like-btn {
    border: none;
    background: #fff4f4;
    color: #d96969;
    border-radius: 18px;
    padding: 10px 14px;
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-weight: 700;
    cursor: pointer;
    flex-shrink: 0;
}

.like-btn.liked {
    background: #ffebeb;
    color: #ff6767;
}

.like-btn:disabled {
    opacity: 0.7;
    cursor: not-allowed;
}

.heart-icon {
    width: 18px;
    height: 18px;
    fill: transparent;
    stroke: currentColor;
    stroke-width: 1.8;
}

.like-btn.liked .heart-icon {
    fill: currentColor;
}

.tag-row {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
}

.tag-row span {
    padding: 8px 14px;
    border-radius: 999px;
    background: #eef4ff;
    color: #36598d;
    font-size: 13px;
    font-weight: 600;
}

.team-label {
    font-weight: 700;
    color: #2a4566;
}

.card-actions {
    margin-top: auto;
    display: flex;
    gap: 12px;
}

.secondary-btn {
    border: 1px solid #d7e2f1;
    background: #ffffff;
    color: #183b63;
    border-radius: 14px;
    padding: 12px 16px;
    font-weight: 700;
    cursor: pointer;
}

.pagination-wrapper {
    display: flex;
    justify-content: center;
    padding: 10px 0 4px;
}

.year-search-box {
    position: relative;
    min-width: 260px;
}

.year-search-box input {
    width: 100%;
    box-sizing: border-box;
    border-radius: 14px;
    border: 1px solid #d4deeb;
    padding: 12px 40px 12px 40px;
    font-size: 14px;
    color: #183b63;
    background: #ffffff;
}

.year-search-icon {
    position: absolute;
    top: 50%;
    left: 14px;
    transform: translateY(-50%);
    width: 18px;
    height: 18px;
    color: #94a3b8;
}

.year-search-icon svg {
    width: 18px;
    height: 18px;
    stroke: currentColor;
    stroke-width: 1.8;
}

.year-clear-btn {
    position: absolute;
    top: 50%;
    right: 10px;
    transform: translateY(-50%);
    border: none;
    background: transparent;
    color: #94a3b8;
    font-size: 20px;
    line-height: 1;
    cursor: pointer;
}

@media (max-width: 900px) {
    .timeline-top,
    .toolbar-panel {
        flex-direction: column;
        align-items: stretch;
    }

    .toolbar-right {
        justify-content: space-between;
    }

    .timeline-wrap {
        overflow-x: auto;
        padding-bottom: 12px;
    }

    .project-grid {
        grid-template-columns: 1fr;
    }
}
</style>
