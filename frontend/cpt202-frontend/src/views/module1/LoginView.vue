<template>
    <div class="auth-page">
        <div class="auth-shell split-layout">
            <div class="auth-left">
                <div class="auth-form-wrap">
                    <div class="auth-title-wrap">
                        <h1 class="auth-title">PROJEX PORTAL</h1>
                    </div>

                    <p class="auth-subtitle">Welcome! Please enter your details.</p>

                    <el-form class="auth-form" @submit.prevent="handleLogin">
                        <el-form-item class="login-input-item">
                            <el-input
                                v-model="form.account"
                                size="large"
                                placeholder="Username / Email / Phone"
                                :prefix-icon="User"
                                @keyup.enter="handleLogin"
                            />
                        </el-form-item>

                        <el-form-item class="login-input-item">
                            <el-input
                                v-model="form.password"
                                size="large"
                                type="password"
                                show-password
                                placeholder="Password"
                                :prefix-icon="Lock"
                                @keyup.enter="handleLogin"
                            />
                        </el-form-item>

                        <el-button
                            class="primary-action"
                            type="primary"
                            size="large"
                            :loading="loading"
                            @click="handleLogin"
                        >
                            Sign in
                        </el-button>

                        <div class="secondary-row">
                            <span>
                                No account yet?
                                <router-link to="/register">Sign up!</router-link>
                            </span>

                            <el-button class="forgot-btn" type="primary" link @click="forgotVisible = true">
                                Forgot Password?
                            </el-button>
                        </div>

                        <div v-if="hintState.visible" class="hint-card">
                            <strong>Password hint keyword</strong>
                            <p>{{ hintState.keyword }}</p>
                            <span>Triggered after 3 failed login attempts.</span>
                        </div>
                    </el-form>
                </div>
            </div>

            <div class="auth-right">
                <img src="@/assets/login-cover.jpg" alt="Campus view" />
            </div>
        </div>

        <ForgotPasswordDialog v-model="forgotVisible" />
    </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import ForgotPasswordDialog from './ForgotPasswordDialog.vue'
import { fetchCurrentUser, login } from './authApi'
import { resolveIdentityRoute } from './authRouting'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const forgotVisible = ref(false)

const form = reactive({
    account: '',
    password: ''
})

const hintState = reactive({
    visible: false,
    keyword: ''
})

async function handleLogin() {
    if (loading.value) return

    if (!form.account.trim() || !form.password.trim()) {
        ElMessage.warning('Please enter both account and password.')
        return
    }

    loading.value = true
    hintState.visible = false
    hintState.keyword = ''

    try {
        const response = await login({
            loginId: form.account.trim(),
            password: form.password
        })

        const { code, message, data } = response.data || {}

        if (code !== 200 || !data?.token) {
            await handleLoginFailure(message, data)
            return
        }

        userStore.setToken(data.token)
        await hydrateCurrentUser(data)

        const targetRoute = resolveIdentityRoute(data.identity)

        if (!targetRoute) {
            ElMessage.error(`Unsupported identity: ${data.identity || 'EMPTY'}`)
            userStore.logout()
            return
        }

        ElMessage.success(message || 'Login successful.')

        const redirect = router.currentRoute.value.query.redirect

        if (redirect && typeof redirect === 'string' && redirect.startsWith('/')) {
            await router.push(redirect)
        } else {
            await router.push(targetRoute)
        }
    } catch (error) {
        const responseData = error.response?.data

        await handleLoginFailure(
            responseData?.message || error.message || 'Login request failed.',
            responseData?.data
        )
    } finally {
        loading.value = false
    }
}

async function hydrateCurrentUser(loginData) {
    try {
        const meResponse = await fetchCurrentUser()
        const meData = meResponse.data?.data

        if (meResponse.data?.code === 200 && meData) {
            userStore.setUserInfo(meData)
            return
        }
    } catch {
        // Fall back to the login response below.
    }

    userStore.setUserInfo({
        accountId: loginData.accountId,
        identity: loginData.identity,
        username: loginData.displayName || loginData.username
    })
}

async function handleLoginFailure(message, data) {
    ElMessage.error(message || 'Login failed.')

    if (data?.hintTriggered && data?.passwordHintKeyword) {
        hintState.visible = true
        hintState.keyword = data.passwordHintKeyword

        await ElMessageBox.alert(
            `Password hint keyword: ${data.passwordHintKeyword}`,
            'Password hint triggered',
            {
                confirmButtonText: 'OK',
                type: 'info'
            }
        )
    }
}
</script>

<style scoped>
.auth-page {
    min-height: 100vh;
    width: 100vw;
    background: #f3f3f3;
    overflow: hidden;
}

.auth-shell.split-layout {
    min-height: 100vh;
    width: 100vw;
    display: grid;
    grid-template-columns: 51% 49%;
    background: #f3f3f3;
    overflow: hidden;
}

.auth-left,
.auth-right {
    min-width: 0;
}

.auth-left {
    display: flex;
    justify-content: center;
    align-items: center;
    padding: 48px;
    background: #f3f3f3;
}

.auth-form-wrap {
    width: 100%;
    max-width: 400px;
}

.auth-title-wrap {
    position: relative;
    left: 50%;
    transform: translateX(-50%);
    width: max-content;
}

.auth-title {
    margin: 0;
    color: #000;
    font-size: 60px;
    font-weight: 600;
    line-height: 1.05;
    letter-spacing: 0;
    text-align: center;
    white-space: nowrap;
}

.auth-subtitle {
    margin: 18px 0 36px;
    color: #8a8a8a;
    font-size: 18px;
    line-height: 1.5;
    text-align: center;
}

.auth-form {
    text-align: left;
}

.auth-right {
    height: 100vh;
    overflow: hidden;
}

.auth-right img {
    width: 100%;
    height: 100%;
    display: block;
    object-fit: cover;
    object-position: right center;
}

:deep(.el-form-item) {
    margin-bottom: 22px;
}

:deep(.login-input-item .el-form-item__label) {
    display: none;
}

:deep(.login-input-item .el-input__wrapper) {
    min-height: 72px;
    padding: 0 20px;
    border-radius: 22px;
    background: #f3f3f3;
    box-shadow: inset 0 0 0 1px #c5c5c9;
    transition: box-shadow 0.18s ease, background 0.18s ease;
}

:deep(.login-input-item .el-input__wrapper:hover) {
    box-shadow: inset 0 0 0 1px #aeb1ba;
}

:deep(.login-input-item .el-input__wrapper.is-focus) {
    background: #f7f7f7;
    box-shadow: inset 0 0 0 1px #ef4b4f;
}

:deep(.login-input-item .el-input__inner) {
    color: #333;
    font-size: 18px;
}

:deep(.login-input-item .el-input__inner::placeholder) {
    color: #7b7e86;
}

:deep(.login-input-item .el-input__prefix-inner) {
    color: #797070;
    font-size: 20px;
}

:deep(.login-input-item .el-input__suffix-inner) {
    color: #797070;
}

:deep(.login-input-item .el-input__icon) {
    color: #797070 !important;
    font-size: 22px !important;
}

:deep(.login-input-item .el-input__icon svg) {
    width: 22px !important;
    height: 22px !important;
}

.primary-action {
    width: 100%;
    height: 58px;
    margin-top: 12px;
    border: none;
    border-radius: 18px;
    background: #ef4b4f;
    color: #fff;
    font-size: 18px;
    font-weight: 600;
    box-shadow: none;
}

.primary-action:hover,
.primary-action:focus {
    background: #e14145;
}

.primary-action:active {
    background: #cf363a;
}

.secondary-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 14px;
    margin-top: 22px;
    color: #666;
    font-size: 16px;
}

.secondary-row a {
    margin-left: 4px;
    color: #ef4b4f;
    font-weight: 600;
    text-decoration: none;
}

.secondary-row a:hover {
    text-decoration: underline;
}

.forgot-btn {
    height: auto;
    padding: 0;
    color: #ef4b4f;
    font-size: 16px;
    font-weight: 600;
}

.hint-card {
    display: grid;
    gap: 6px;
    margin-top: 22px;
    padding: 16px 18px;
    border: 1px solid #f4dfb7;
    border-radius: 18px;
    background: #fff8ea;
    color: #7d5a00;
    font-size: 15px;
}

.hint-card strong {
    font-weight: 700;
}

.hint-card p,
.hint-card span {
    margin: 0;
}

.hint-card p {
    font-size: 18px;
    font-weight: 700;
}

.hint-card span {
    color: #9a7620;
}

@media (max-width: 1100px) {
    .auth-shell.split-layout {
        grid-template-columns: 51.5% 48.5%;
    }

    .auth-left {
        padding: 40px;
    }

    .auth-title {
        font-size: 52px;
    }
}

@media (max-width: 960px) {
    .auth-shell.split-layout {
        grid-template-columns: 1fr;
    }

    .auth-right {
        display: none;
    }

    .auth-left {
        min-height: 100vh;
        padding: 24px;
    }

    .auth-form-wrap {
        max-width: 420px;
    }

    .auth-title {
        font-size: 42px;
        letter-spacing: -1px;
    }
}

@media (max-width: 560px) {
    .auth-left {
        padding: 22px;
    }

    .auth-form-wrap {
        max-width: 100%;
    }

    .auth-title-wrap {
        width: 100%;
    }

    .auth-title {
        font-size: 36px;
        white-space: normal;
    }

    .auth-subtitle {
        margin-bottom: 30px;
        font-size: 16px;
    }

    :deep(.login-input-item .el-input__wrapper) {
        min-height: 64px;
        border-radius: 18px;
    }

    .secondary-row {
        align-items: center;
        flex-direction: column;
        gap: 10px;
    }
}
</style>
