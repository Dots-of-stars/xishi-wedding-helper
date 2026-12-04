<script setup lang="ts">
import {
    computed,
    nextTick,
    onBeforeUnmount,
    onMounted,
    reactive,
    ref,
    watch
} from 'vue';
import { RouterLink, useRoute, useRouter } from 'vue-router';
import RoleGlyph from '../components/RoleGlyph.vue';
import { ApiError } from '../api/client';
import { getCoupleInfo } from '../api/auth';
import { useAuthStore } from '../stores/auth';

type AuthMode = 'login' | 'register' | 'sms';

interface RoleCard {
    role: string;
    name: string;
    subtitle: string;
    access: string;
    wide?: boolean;
}

interface RoleSection {
    mark: string;
    title: string;
    subtitle: string;
    cards: RoleCard[];
}

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();

const roleSections: RoleSection[] = [
    {
        mark: '壹',
        title: '核心新人',
        subtitle: 'THE COUPLE',
        cards: [
            {
                role: 'GROOM',
                name: '新郎',
                subtitle: '整装迎亲 · 共赴良辰',
                access: '预置账号登录'
            },
            {
                role: 'BRIDE',
                name: '新娘',
                subtitle: '凤冠霞帔 · 共谱良缘',
                access: '预置账号登录'
            }
        ]
    },
    {
        mark: '贰',
        title: '长辈专区',
        subtitle: 'ELDERS',
        cards: [
            {
                role: 'FATHER',
                name: '爸爸',
                subtitle: '掌礼纳福 · 家业安康',
                access: '预置账号登录'
            },
            {
                role: 'MOTHER',
                name: '妈妈',
                subtitle: '慈心纳吉 · 喜乐满堂',
                access: '预置账号登录'
            }
        ]
    },
    {
        mark: '叁',
        title: '兄弟姐妹',
        subtitle: 'COMPANIONS',
        cards: [
            {
                role: 'SIBLING',
                name: '兄弟姐妹',
                subtitle: '奔走相帮 · 喜事同心',
                access: '登录 / 注册',
                wide: true
            }
        ]
    },
    {
        mark: '肆',
        title: '管理员',
        subtitle: 'ADMIN CONSOLE',
        cards: [
            {
                role: 'HOST',
                name: '管理员',
                subtitle: '统筹全局 · 喜宴有序',
                access: '预置账号登录',
                wide: true
            }
        ]
    }
];

const defaultUsernames: Record<string, string> = {
    GROOM: 'groom',
    BRIDE: 'bride',
    FATHER: 'father',
    MOTHER: 'mother',
    SIBLING: 'sibling',
    HOST: 'host'
};

const authMode = ref<AuthMode>('login');
const authOpen = ref(false);
const customRoleOpen = ref(false);
const selectedRole = ref<string | null>(null);
const selectedRoleName = ref('家庭成员');
const selectedCustomRole = ref<string | null>(null);
const coupleStatus = ref('正在读取新人信息...');
const authDialog = ref<HTMLDialogElement | null>(null);
const customRoleDialog = ref<HTMLDialogElement | null>(null);
const customRoleInput = ref('');
const customRoleError = ref('');
const cooldownTimers: number[] = [];
const cooldowns = reactive({
    register: 0,
    sms: 0
});

const loginForm = reactive({
    username: '',
    password: ''
});
const registerForm = reactive({
    username: '',
    displayName: '',
    phone: '',
    smsCode: '',
    password: '',
    confirmPassword: ''
});
const smsForm = reactive({
    phone: '',
    code: ''
});

const loginError = ref('');
const registerError = ref('');
const smsError = ref('');
const registerSmsStatus = ref('');
const smsStatus = ref('');
const registerSubmitting = ref(false);
const loginSubmitting = ref(false);
const smsSubmitting = ref(false);

const canSelfRegister = computed(() => (
    selectedRole.value === 'SIBLING' || selectedRole.value === 'OTHER'
));

const authDescription = computed(() => {
    if (authMode.value === 'login') {
        return '使用账号密码登录';
    }
    if (authMode.value === 'register') {
        return '注册时将手机号绑定到家庭成员账号';
    }
    return '通过已绑定手机号和验证码登录';
});

watch(authOpen, async (open) => {
    await nextTick();
    if (open && authDialog.value && !authDialog.value.open) {
        authDialog.value.showModal();
    } else if (!open && authDialog.value?.open) {
        authDialog.value.close();
    }
});

watch(customRoleOpen, async (open) => {
    await nextTick();
    if (open && customRoleDialog.value && !customRoleDialog.value.open) {
        customRoleDialog.value.showModal();
        window.setTimeout(() => {
            customRoleDialog.value?.querySelector('input')?.focus();
        }, 40);
    } else if (!open && customRoleDialog.value?.open) {
        customRoleDialog.value.close();
    }
});

function setError(target: typeof loginError, error: unknown): void {
    if (error instanceof ApiError) {
        target.value = error.message;
        return;
    }
    target.value = error instanceof Error ? error.message : '操作失败，请稍后重试';
}

function clearFeedback(): void {
    loginError.value = '';
    registerError.value = '';
    smsError.value = '';
    registerSmsStatus.value = '';
    smsStatus.value = '';
}

function openAuth(
    role: string,
    roleName: string,
    customRole: string | null = null,
    mode: AuthMode = 'login'
): void {
    selectedRole.value = role;
    selectedRoleName.value = roleName;
    selectedCustomRole.value = customRole;
    clearFeedback();
    loginForm.username = defaultUsernames[role] || '';
    loginForm.password = '';
    registerForm.password = '';
    registerForm.confirmPassword = '';
    authMode.value = mode;
    authOpen.value = true;
}

function closeAuth(): void {
    authOpen.value = false;
    selectedRole.value = null;
    selectedCustomRole.value = null;
    clearFeedback();
}

function showMode(mode: AuthMode): void {
    if (mode === 'register' && !canSelfRegister.value) {
        authMode.value = 'login';
        loginError.value = '该身份为系统预置账号，请直接登录';
        return;
    }
    authMode.value = mode;
}

function openCustomRoleDialog(): void {
    customRoleInput.value = '';
    customRoleError.value = '';
    customRoleOpen.value = true;
}

function continueWithCustomRole(): void {
    const customRole = customRoleInput.value.trim();
    if (!customRole) {
        customRoleError.value = '请输入你的身份';
        return;
    }
    customRoleOpen.value = false;
    openAuth('OTHER', customRole, customRole, 'register');
}

function redirectTarget(): string {
    const redirect = route.query.redirect;
    if (
        typeof redirect === 'string'
        && redirect.startsWith('/')
        && !redirect.startsWith('//')
    ) {
        return redirect;
    }
    return '/dashboard';
}

async function enterWorkspace(profile: unknown): Promise<void> {
    if (!profile) {
        return;
    }
    await router.replace(redirectTarget());
}

async function submitLogin(): Promise<void> {
    if (!loginForm.username.trim() || !loginForm.password) {
        loginError.value = '请输入账号和密码';
        return;
    }
    loginError.value = '';
    loginSubmitting.value = true;
    try {
        const profile = await auth.login({
            username: loginForm.username.trim(),
            password: loginForm.password
        });
        await enterWorkspace(profile);
    } catch (error) {
        setError(loginError, error);
    } finally {
        loginSubmitting.value = false;
    }
}

async function submitRegister(): Promise<void> {
    if (!selectedRole.value) {
        return;
    }
    const username = registerForm.username.trim();
    const displayName = registerForm.displayName.trim();
    const phone = registerForm.phone.trim();
    const smsCode = registerForm.smsCode.trim();
    if (!/^[A-Za-z0-9_]{3,30}$/.test(username)) {
        registerError.value = '账号需为 3-30 位字母、数字或下划线';
        return;
    }
    if (!displayName) {
        registerError.value = '请输入显示姓名';
        return;
    }
    if (!/^1[3-9]\d{9}$/.test(phone)) {
        registerError.value = '请输入正确的手机号';
        return;
    }
    if (!/^\d{6}$/.test(smsCode)) {
        registerError.value = '请输入 6 位短信验证码';
        return;
    }
    if (registerForm.password.length < 6 || registerForm.password.length > 72) {
        registerError.value = '密码长度必须为 6-72 位';
        return;
    }
    if (registerForm.password !== registerForm.confirmPassword) {
        registerError.value = '两次输入的密码不一致';
        return;
    }

    registerError.value = '';
    registerSubmitting.value = true;
    try {
        const profile = await auth.register({
            username,
            displayName,
            role: selectedRole.value,
            customRole: selectedCustomRole.value,
            phone,
            smsCode,
            password: registerForm.password
        });
        await enterWorkspace(profile);
    } catch (error) {
        setError(registerError, error);
    } finally {
        registerSubmitting.value = false;
    }
}

async function submitSmsLogin(): Promise<void> {
    const phone = smsForm.phone.trim();
    const code = smsForm.code.trim();
    if (!/^1[3-9]\d{9}$/.test(phone) || !/^\d{6}$/.test(code)) {
        smsError.value = '请输入正确的手机号和 6 位验证码';
        return;
    }
    smsError.value = '';
    smsSubmitting.value = true;
    try {
        const profile = await auth.loginWithSms({ phone, code });
        await enterWorkspace(profile);
    } catch (error) {
        setError(smsError, error);
    } finally {
        smsSubmitting.value = false;
    }
}

function startCooldown(key: 'register' | 'sms', seconds: number): void {
    cooldowns[key] = Math.max(1, Math.round(seconds || 60));
    const timer = window.setInterval(() => {
        cooldowns[key] -= 1;
        if (cooldowns[key] <= 0) {
            window.clearInterval(timer);
            cooldowns[key] = 0;
        }
    }, 1000);
    cooldownTimers.push(timer);
}

async function requestCode(
    phone: string,
    purpose: 'REGISTER' | 'LOGIN',
    key: 'register' | 'sms'
): Promise<void> {
    const statusTarget = key === 'register' ? registerSmsStatus : smsStatus;
    if (!/^1[3-9]\d{9}$/.test(phone)) {
        statusTarget.value = '请输入正确的 11 位手机号';
        return;
    }
    statusTarget.value = '验证码发送中...';
    try {
        const result = await auth.sendSmsCode(phone, purpose);
        statusTarget.value = result.debugCode
            ? `开发模式验证码：${result.debugCode}`
            : '验证码已发送';
        startCooldown(key, result.retryAfter || 60);
    } catch (error) {
        statusTarget.value = error instanceof Error
            ? error.message
            : '验证码发送失败';
    }
}

onMounted(async () => {
    if (route.query.reason === 'expired') {
        loginError.value = '登录状态已失效，请重新登录';
    }
    try {
        const couple = await getCoupleInfo();
        coupleStatus.value = `已登记新人：${couple.groomName || '新郎'} × ${couple.brideName || '新娘'}`;
    } catch {
        coupleStatus.value = '新人席位已备好，静候良辰';
    }
});

onBeforeUnmount(() => {
    for (const timer of cooldownTimers) {
        window.clearInterval(timer);
    }
});
</script>

<template>
    <main class="identity-page">
        <div class="identity-glow identity-glow-a" aria-hidden="true"></div>
        <div class="identity-glow identity-glow-b" aria-hidden="true"></div>

        <section class="identity-shell">
            <header class="identity-topbar">
                <RouterLink class="identity-brand" to="/" aria-label="返回主题展示页">
                    <span class="identity-seal">囍</span>
                    <span>
                        <strong>囍事帮 · XI SHI</strong>
                        <small>WEDDING COMPANION</small>
                    </span>
                </RouterLink>
                <span class="identity-online">迎宾中</span>
            </header>

            <section class="identity-hero">
                <div class="identity-hero-art" aria-hidden="true">
                    <span></span>
                    <svg viewBox="0 0 170 120">
                        <circle cx="66" cy="61" r="35" />
                        <circle cx="106" cy="61" r="35" />
                        <path d="M95 30 106 18l11 12-11 11Z" />
                        <path d="m78 23 8-13 8 13" />
                    </svg>
                </div>
                <p>WELCOME BACK · 欢囍相逢</p>
                <h1>欢迎囍归</h1>
                <span>请选择你的身份，继续共同筹备这场喜事</span>
                <div class="identity-couple">
                    <i aria-hidden="true">囍</i>
                    <strong>{{ coupleStatus }}</strong>
                </div>
            </section>

            <p class="identity-scroll-hint">
                <span aria-hidden="true">↓</span>
                下滑查看更多身份
            </p>

            <div class="identity-panel">
                <section
                    v-for="(section, sectionIndex) in roleSections"
                    :key="section.mark"
                    class="identity-section"
                    :aria-labelledby="`section-role-${sectionIndex}`">
                    <header class="identity-section-heading">
                        <span>{{ section.mark }}</span>
                        <div>
                            <h2 :id="`section-role-${sectionIndex}`">{{ section.title }}</h2>
                            <small>{{ section.subtitle }}</small>
                        </div>
                        <i></i>
                    </header>

                    <div class="identity-grid" :class="{ 'is-single': section.cards.length === 1 }">
                        <button
                            v-for="card in section.cards"
                            :key="card.role"
                            class="role-btn identity-role-card"
                            :data-role="card.role"
                            type="button"
                            @click="openAuth(card.role, card.name)">
                            <span class="identity-role-icon" aria-hidden="true">
                                <RoleGlyph :role="card.role" />
                            </span>
                            <span class="identity-role-copy">
                                <strong>{{ card.name }}</strong>
                                <small>{{ card.subtitle }}</small>
                            </span>
                            <span class="identity-role-access">{{ card.access }}</span>
                            <svg viewBox="0 0 24 24" aria-hidden="true">
                                <path d="m9 5 7 7-7 7" />
                            </svg>
                        </button>
                    </div>
                </section>

                <section class="identity-custom">
                    <button type="button" @click="openCustomRoleDialog">
                        <span class="identity-role-icon" aria-hidden="true">
                            <RoleGlyph role="OTHER" />
                        </span>
                        <span class="identity-role-copy">
                            <strong>其他亲友 / 选角色</strong>
                            <small>伴郎、摄像师、大姨等亲友，可通过手机号注册加入</small>
                        </span>
                        <span class="identity-role-access">选择身份</span>
                        <svg viewBox="0 0 24 24" aria-hidden="true">
                            <path d="m9 5 7 7-7 7" />
                        </svg>
                    </button>
                </section>
            </div>

            <footer class="identity-footer">
                <span></span>
                一纸喜帖 · 一堂周全
                <span></span>
            </footer>
        </section>
    </main>

    <dialog
        ref="authDialog"
        class="login-dialog identity-auth-dialog"
        @cancel.prevent="closeAuth"
        @click.self="closeAuth">
        <div class="login-card identity-login-card">
            <button class="dialog-close" type="button" aria-label="关闭" @click="closeAuth">×</button>
            <div class="login-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none" stroke="#ffd76a" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                    <rect x="4.5" y="9.5" width="15" height="11" rx="2.4" />
                    <path d="M8 9.5V7a4 4 0 0 1 8 0v2.5" />
                    <circle cx="12" cy="14.5" r="1.5" />
                    <path d="M12 16v2" />
                </svg>
            </div>
            <p class="login-eyebrow">家庭成员账号</p>
            <h2><span>{{ selectedRoleName }}</span>账号</h2>
            <p class="login-description">{{ authDescription }}</p>

            <div class="auth-tabs" role="tablist" aria-label="账号操作">
                <button class="auth-tab" :class="{ 'is-active': authMode === 'login' }" type="button" @click="showMode('login')">登录</button>
                <button
                    v-if="canSelfRegister"
                    class="auth-tab"
                    :class="{ 'is-active': authMode === 'register' }"
                    type="button"
                    @click="showMode('register')">
                    注册
                </button>
                <button class="auth-tab" :class="{ 'is-active': authMode === 'sms' }" type="button" @click="showMode('sms')">手机号登录</button>
            </div>

            <form v-show="authMode === 'login'" class="auth-form" @submit.prevent="submitLogin">
                <label class="password-label" for="vue-login-username">登录账号</label>
                <input id="vue-login-username" v-model="loginForm.username" class="auth-input" type="text" autocomplete="username" placeholder="请输入账号" maxlength="50">
                <label class="password-label auth-password-label" for="vue-login-password">登录密码</label>
                <input id="vue-login-password" v-model="loginForm.password" class="password-input" type="password" autocomplete="current-password" placeholder="请输入密码" maxlength="72">
                <p class="login-error" role="alert">{{ loginError }}</p>
                <button class="login-submit" type="submit" :disabled="loginSubmitting">
                    {{ loginSubmitting ? '正在登录...' : '登录并进入工作台' }}
                </button>
            </form>

            <form v-show="authMode === 'register'" class="auth-form" @submit.prevent="submitRegister">
                <label class="password-label" for="vue-register-username">登录账号</label>
                <input id="vue-register-username" v-model="registerForm.username" class="auth-input" type="text" autocomplete="username" placeholder="3-30 位字母、数字或下划线" maxlength="30">
                <label class="password-label auth-password-label" for="vue-register-name">显示姓名</label>
                <input id="vue-register-name" v-model="registerForm.displayName" class="auth-input" type="text" autocomplete="name" placeholder="例如：二哥" maxlength="50">
                <label class="password-label auth-password-label" for="vue-register-phone">绑定手机号</label>
                <div class="auth-code-row">
                    <input id="vue-register-phone" v-model="registerForm.phone" class="auth-input" type="tel" inputmode="numeric" autocomplete="tel" placeholder="11 位手机号" maxlength="11">
                    <button class="sms-send-btn" type="button" :disabled="cooldowns.register > 0" @click="requestCode(registerForm.phone.trim(), 'REGISTER', 'register')">
                        {{ cooldowns.register > 0 ? `${cooldowns.register}s 后重试` : '获取验证码' }}
                    </button>
                </div>
                <label class="password-label auth-password-label" for="vue-register-code">短信验证码</label>
                <input id="vue-register-code" v-model="registerForm.smsCode" class="auth-input" type="text" inputmode="numeric" autocomplete="one-time-code" placeholder="6 位验证码" maxlength="6">
                <p class="auth-hint">{{ registerSmsStatus }}</p>
                <label class="password-label auth-password-label" for="vue-register-password">设置密码</label>
                <input id="vue-register-password" v-model="registerForm.password" class="password-input" type="password" autocomplete="new-password" placeholder="至少 6 位" maxlength="72">
                <label class="password-label auth-password-label" for="vue-register-confirm">确认密码</label>
                <input id="vue-register-confirm" v-model="registerForm.confirmPassword" class="password-input" type="password" autocomplete="new-password" placeholder="再次输入密码" maxlength="72">
                <p class="login-error" role="alert">{{ registerError }}</p>
                <button class="login-submit" type="submit" :disabled="registerSubmitting">
                    {{ registerSubmitting ? '正在注册...' : '注册并进入工作台' }}
                </button>
            </form>

            <form v-show="authMode === 'sms'" class="auth-form" @submit.prevent="submitSmsLogin">
                <label class="password-label" for="vue-sms-phone">已绑定手机号</label>
                <div class="auth-code-row">
                    <input id="vue-sms-phone" v-model="smsForm.phone" class="auth-input" type="tel" inputmode="numeric" autocomplete="tel" placeholder="11 位手机号" maxlength="11">
                    <button class="sms-send-btn" type="button" :disabled="cooldowns.sms > 0" @click="requestCode(smsForm.phone.trim(), 'LOGIN', 'sms')">
                        {{ cooldowns.sms > 0 ? `${cooldowns.sms}s 后重试` : '获取验证码' }}
                    </button>
                </div>
                <label class="password-label auth-password-label" for="vue-sms-code">短信验证码</label>
                <input id="vue-sms-code" v-model="smsForm.code" class="auth-input" type="text" inputmode="numeric" autocomplete="one-time-code" placeholder="6 位验证码" maxlength="6">
                <p class="auth-hint">{{ smsStatus }}</p>
                <p class="login-error" role="alert">{{ smsError }}</p>
                <button class="login-submit" type="submit" :disabled="smsSubmitting">
                    {{ smsSubmitting ? '正在验证...' : '验证码登录' }}
                </button>
            </form>
        </div>
    </dialog>

    <dialog
        ref="customRoleDialog"
        class="login-dialog custom-role-dialog identity-auth-dialog"
        @cancel.prevent="customRoleOpen = false"
        @click.self="customRoleOpen = false">
        <form class="login-card custom-role-card identity-login-card" @submit.prevent="continueWithCustomRole">
            <button class="dialog-close" type="button" aria-label="关闭" @click="customRoleOpen = false">×</button>
            <div class="login-icon" aria-hidden="true"><RoleGlyph role="OTHER" /></div>
            <p class="login-eyebrow">其他亲友</p>
            <h2>选择你的身份</h2>
            <p class="login-description">填写一个便于识别的身份名称，注册后将使用通用亲友权限。</p>
            <label class="password-label" for="vue-custom-role">你的身份</label>
            <input id="vue-custom-role" v-model="customRoleInput" class="auth-input" type="text" maxlength="50" placeholder="例如：伴郎、摄像师、大姨">
            <p class="login-error" role="alert">{{ customRoleError }}</p>
            <button class="login-submit" type="submit">继续注册</button>
        </form>
    </dialog>
</template>

<style scoped>
:global(body.home-body) {
    color: #3b252d;
    background:
        radial-gradient(circle at 50% -5%, #fff 0%, transparent 34rem),
        linear-gradient(155deg, #f7f2ff, #fff3f7 52%, #edf5ff);
    font-family: "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", sans-serif;
}

:global(body.home-body::before) {
    background:
        radial-gradient(circle at 14% 20%, rgba(148, 112, 183, 0.09) 0 1px, transparent 2px),
        radial-gradient(circle at 82% 31%, rgba(224, 104, 141, 0.08) 0 1px, transparent 2px);
    background-size: 44px 44px, 62px 62px;
    opacity: 1;
}

:global(body.home-body::after) {
    top: -20rem;
    width: 45rem;
    height: 45rem;
    border-color: rgba(151, 115, 181, 0.08);
    box-shadow:
        0 0 0 5rem rgba(161, 124, 190, 0.025),
        0 0 0 10rem rgba(225, 113, 148, 0.018);
}

.identity-page {
    position: relative;
    z-index: 1;
    min-height: 100dvh;
    overflow: hidden;
    padding: 28px 18px 44px;
}

.identity-glow {
    position: fixed;
    z-index: -1;
    border-radius: 50%;
    filter: blur(55px);
    pointer-events: none;
}

.identity-glow-a {
    top: -10rem;
    left: -8rem;
    width: 28rem;
    height: 28rem;
    background: rgba(190, 159, 224, 0.25);
}

.identity-glow-b {
    right: -10rem;
    bottom: -13rem;
    width: 31rem;
    height: 31rem;
    background: rgba(242, 157, 184, 0.2);
}

.identity-shell {
    width: min(100%, 900px);
    margin: 0 auto;
    padding: 18px;
    border: 1px solid rgba(136, 98, 144, 0.12);
    border-radius: 34px;
    background: rgba(255, 255, 255, 0.78);
    box-shadow: 0 28px 70px rgba(82, 55, 99, 0.15);
    backdrop-filter: blur(20px);
}

.identity-topbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 14px;
    padding: 2px 4px 16px;
}

.identity-brand {
    display: flex;
    align-items: center;
    gap: 9px;
    color: #4b364f;
    text-decoration: none;
}

.identity-seal {
    width: 34px;
    height: 34px;
    display: grid;
    place-items: center;
    border-radius: 10px;
    color: #fff;
    background: linear-gradient(145deg, #da6b8e, #9078c4);
    font-family: "KaiTi", serif;
    font-size: 18px;
}

.identity-brand strong,
.identity-brand small {
    display: block;
}

.identity-brand strong {
    font-size: 12px;
    letter-spacing: 0.08em;
}

.identity-brand small {
    margin-top: 2px;
    color: #6e5a73;
    font-size: 11px;
    letter-spacing: 0.12em;
}

.identity-online {
    padding: 5px 9px;
    border-radius: 999px;
    color: #6e5e72;
    background: #f4edf8;
    font-size: 12px;
}

.identity-hero {
    position: relative;
    min-height: 250px;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
    overflow: hidden;
    padding: 24px 22px;
    border-radius: 27px;
    color: #fff;
    background:
        linear-gradient(180deg, rgba(60, 30, 70, 0.32), rgba(60, 30, 70, 0.42)),
        radial-gradient(circle at 82% 18%, rgba(255, 255, 255, 0.22), transparent 10rem),
        linear-gradient(135deg, #df7ca7, #a184ce 58%, #7d9bdc);
}

.identity-hero::after {
    position: absolute;
    right: -65px;
    bottom: -90px;
    width: 230px;
    height: 230px;
    border: 1px solid rgba(255, 255, 255, 0.17);
    border-radius: 50%;
    content: "";
}

.identity-hero-art {
    position: absolute;
    top: 18px;
    right: 18px;
    width: 180px;
    height: 180px;
    border: 1px solid rgba(255, 255, 255, 0.16);
    border-radius: 50%;
}

.identity-hero-art > span {
    position: absolute;
    inset: 24px;
    border: 1px solid rgba(255, 255, 255, 0.12);
    border-radius: 50%;
}

.identity-hero-art svg {
    position: absolute;
    top: 22px;
    right: 4px;
    width: 150px;
    fill: none;
    stroke: rgba(255, 255, 255, 0.47);
    stroke-width: 2.2;
}

.identity-hero > p,
.identity-hero > h1,
.identity-hero > span,
.identity-couple {
    position: relative;
    z-index: 1;
}

.identity-hero > p {
    margin: 0 0 7px;
    color: #fff;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.2em;
}

.identity-hero h1 {
    margin: 0;
    font-family: "STKaiti", "KaiTi", serif;
    font-size: clamp(2.4rem, 10vw, 4rem);
    font-weight: 500;
    line-height: 1;
}

.identity-hero > span {
    margin-top: 11px;
    color: rgba(255, 255, 255, 0.92);
    font-size: 12px;
}

.identity-couple {
    display: flex;
    align-items: center;
    gap: 8px;
    width: fit-content;
    margin-top: 17px;
    padding: 8px 11px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    border-radius: 999px;
    color: rgba(255, 255, 255, 0.92);
    background: rgba(255, 255, 255, 0.11);
    font-size: 12px;
    backdrop-filter: blur(8px);
}

.identity-couple i {
    width: 24px;
    height: 24px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    color: #8e4f7e;
    background: rgba(255, 255, 255, 0.82);
    font-family: "KaiTi", serif;
    font-style: normal;
}

.identity-couple strong {
    font-weight: 600;
}

.identity-panel {
    display: grid;
    gap: 22px;
    padding: 23px 2px 12px;
}

.identity-scroll-hint {
    display: none;
}

.identity-section {
    min-width: 0;
}

.identity-section-heading {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 10px;
    padding: 0 4px;
}

.identity-section-heading > span {
    width: 28px;
    height: 28px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border: 1px solid rgba(154, 105, 157, 0.2);
    border-radius: 50%;
    color: #9b678f;
    background: #fbf2f9;
    font-family: "Songti SC", serif;
    font-size: 12px;
}

.identity-section-heading div {
    min-width: 0;
}

.identity-section-heading h2 {
    margin: 0;
    color: #4b354e;
    font-family: "Songti SC", "STSong", serif;
    font-size: 16px;
    font-weight: 700;
    letter-spacing: 0.06em;
}

.identity-section-heading small {
    display: block;
    margin-top: 2px;
    color: #6e5a73;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.14em;
}

.identity-section-heading i {
    height: 1px;
    flex: 1;
    background: linear-gradient(90deg, rgba(164, 119, 169, 0.18), transparent);
}

.identity-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
}

.identity-grid.is-single {
    grid-template-columns: 1fr;
}

.identity-role-card {
    display: grid;
    grid-template-columns: 48px minmax(0, 1fr) auto 14px;
    align-items: center;
    gap: 11px;
    width: 100%;
    padding: 13px 14px;
    border: 1px solid rgba(139, 96, 146, 0.1);
    border-radius: 18px;
    color: #4f3b52;
    text-align: left;
    background: rgba(255, 255, 255, 0.8);
    box-shadow: 0 9px 20px rgba(89, 60, 98, 0.06);
    cursor: pointer;
    transition:
        transform 180ms ease,
        box-shadow 180ms ease,
        border-color 180ms ease;
}

.identity-role-card:hover,
.identity-role-card:focus-visible {
    border-color: rgba(199, 109, 145, 0.32);
    outline: none;
    transform: translateY(-2px);
    box-shadow: 0 14px 28px rgba(114, 64, 111, 0.12);
}

.identity-role-icon {
    width: 48px;
    height: 48px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 15px;
    color: #a25e8b;
    background: linear-gradient(145deg, #fbeef7, #efe7fb);
}

.identity-role-icon svg {
    width: 27px;
    height: 27px;
}

.identity-role-copy {
    min-width: 0;
}

.identity-role-copy strong,
.identity-role-copy small {
    display: block;
}

.identity-role-copy strong {
    font-family: "Songti SC", "STSong", serif;
    font-size: 15px;
    letter-spacing: 0.04em;
}

.identity-role-copy small {
    margin-top: 4px;
    overflow: hidden;
    color: #6e5a73;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.identity-role-access {
    padding: 4px 7px;
    border: 1px solid rgba(153, 105, 155, 0.14);
    border-radius: 999px;
    color: #6e5a73;
    background: #faf4fb;
    font-size: 12px;
    white-space: nowrap;
}

.identity-role-card > svg,
.identity-custom button > svg {
    width: 14px;
    fill: none;
    stroke: #b49ab7;
    stroke-width: 1.8;
    stroke-linecap: round;
    stroke-linejoin: round;
}

.identity-custom button {
    display: grid;
    width: 100%;
    grid-template-columns: 48px minmax(0, 1fr) auto 14px;
    align-items: center;
    gap: 11px;
    padding: 13px 14px;
    border: 1px dashed rgba(153, 105, 155, 0.28);
    border-radius: 18px;
    color: #4f3b52;
    text-align: left;
    background: rgba(255, 255, 255, 0.52);
    cursor: pointer;
}

.identity-footer {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 17px 14px 1px;
    color: #6e5a73;
    font-family: "Songti SC", serif;
    font-size: 12px;
    letter-spacing: 0.18em;
}

.identity-footer span {
    height: 1px;
    flex: 1;
    background: linear-gradient(90deg, transparent, rgba(151, 112, 158, 0.22));
}

.identity-footer span:last-child {
    background: linear-gradient(90deg, rgba(151, 112, 158, 0.22), transparent);
}

.identity-auth-dialog {
    width: min(92vw, 470px);
    max-height: calc(100dvh - 28px);
    padding: 0;
    overflow: visible;
    border: 0;
    background: transparent;
}

.identity-auth-dialog::backdrop {
    background: rgba(45, 27, 50, 0.38);
    backdrop-filter: blur(7px);
}

.identity-auth-dialog[open] {
    animation: identity-dialog-in 200ms ease both;
}

.identity-login-card {
    position: relative;
    width: 100%;
    max-height: calc(100dvh - 28px);
    overflow-y: auto;
    padding: 27px 24px;
    border: 1px solid rgba(145, 101, 151, 0.14);
    border-radius: 27px;
    color: #4b374f;
    background:
        radial-gradient(circle at 92% 2%, rgba(229, 147, 178, 0.16), transparent 13rem),
        rgba(255, 253, 255, 0.97);
    box-shadow: 0 28px 70px rgba(60, 34, 68, 0.26);
}

dialog.identity-auth-dialog .identity-login-card {
    border-color: rgba(145, 101, 151, 0.14) !important;
    background:
        radial-gradient(circle at 92% 2%, rgba(229, 147, 178, 0.18), transparent 13rem),
        radial-gradient(circle at 8% 100%, rgba(161, 127, 211, 0.12), transparent 12rem),
        #fffafd !important;
    box-shadow: 0 28px 70px rgba(60, 34, 68, 0.26) !important;
}

.identity-login-card .dialog-close {
    color: #9c809f;
}

.identity-login-card .login-icon {
    color: #a55f8e;
    border-color: rgba(155, 100, 151, 0.15);
    background: linear-gradient(145deg, #fcecf6, #eee6fb);
}

.identity-login-card .login-icon svg {
    stroke: #a56599;
}

.identity-login-card .login-eyebrow {
    color: #ae8aab;
}

.identity-login-card h2 {
    color: #4b354e;
}

.identity-login-card .login-description {
    color: #9f88a3;
}

.identity-login-card .auth-tabs {
    border-color: rgba(149, 104, 153, 0.11);
    background: #f6f0f8;
}

.identity-login-card .auth-tab {
    color: #9a809e;
}

.identity-login-card .auth-tab.is-active {
    color: #a54c7d;
}

.identity-login-card .auth-input,
.identity-login-card .password-input {
    border-color: rgba(136, 98, 144, 0.16);
    color: #4b374f;
    background: #fbf7fc;
}

.identity-login-card .auth-input:focus,
.identity-login-card .password-input:focus {
    border-color: #cb6b91;
    box-shadow: 0 0 0 4px rgba(203, 107, 145, 0.1);
}

.identity-login-card .login-submit {
    color: #fff;
    background: linear-gradient(135deg, #df678e, #a17cca 60%, #7e9bdc);
    box-shadow: 0 12px 25px rgba(171, 88, 143, 0.22);
}

.identity-login-card .sms-send-btn {
    border-color: rgba(169, 82, 129, 0.2);
    color: #a54c7d;
    background: #fbf0f7;
}

@keyframes identity-dialog-in {
    from {
        opacity: 0;
        transform: translateY(10px) scale(0.98);
    }
}

@media (max-width: 700px) {
    .identity-page {
        padding: 11px 10px 28px;
    }

    .identity-shell {
        padding: 12px;
        border-radius: 28px;
    }

    .identity-hero {
        min-height: 220px;
        padding: 20px 18px;
        border-radius: 23px;
    }

    .identity-hero-art {
        width: 150px;
        height: 150px;
    }

    .identity-panel {
        gap: 17px;
        padding: 15px 0 8px;
    }

    .identity-scroll-hint {
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 6px;
        margin: 12px 0 -4px;
        color: #6e5a73;
        font-size: 12px;
    }

    .identity-scroll-hint span {
        display: grid;
        width: 22px;
        height: 22px;
        place-items: center;
        border-radius: 50%;
        color: #9b678f;
        background: #f8edf7;
    }

    .identity-grid {
        grid-template-columns: 1fr;
    }

    .identity-role-card {
        grid-template-columns: 44px minmax(0, 1fr) 13px;
        padding: 12px;
    }

    .identity-role-access {
        display: none;
    }

    .identity-role-icon {
        width: 44px;
        height: 44px;
    }

    .identity-custom button {
        grid-template-columns: 44px minmax(0, 1fr) 13px;
        padding: 12px;
    }

    .identity-custom .identity-role-access {
        display: none;
    }

    .identity-login-card {
        padding: 24px 18px;
        border-radius: 23px;
    }
}
</style>
