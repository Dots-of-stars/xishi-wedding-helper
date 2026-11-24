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
import { useRoute, useRouter } from 'vue-router';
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
        subtitle: 'ADMINISTRATOR',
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
    <main class="home-shell">
        <header class="home-hero">
            <div class="hero-ornament hero-ornament-left" aria-hidden="true"></div>
            <div class="hero-ornament hero-ornament-right" aria-hidden="true"></div>

            <div class="lion-stage" aria-hidden="true">
                <div class="lion-halo"></div>
                <svg class="lion-svg" viewBox="0 0 240 220" role="img" aria-label="醒狮头像">
                    <defs>
                        <radialGradient id="maneGold" cx="50%" cy="42%" r="62%">
                            <stop offset="0%" stop-color="#fff0b8" />
                            <stop offset="58%" stop-color="#e9b949" />
                            <stop offset="100%" stop-color="#b57a15" />
                        </radialGradient>
                        <radialGradient id="lionRed" cx="48%" cy="35%" r="70%">
                            <stop offset="0%" stop-color="#e34842" />
                            <stop offset="65%" stop-color="#bd1f27" />
                            <stop offset="100%" stop-color="#8a0711" />
                        </radialGradient>
                        <linearGradient id="faceGold" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" stop-color="#ffe9a8" />
                            <stop offset="100%" stop-color="#d39a27" />
                        </linearGradient>
                        <filter id="lionGlow" x="-30%" y="-30%" width="160%" height="160%">
                            <feGaussianBlur stdDeviation="4" result="blur" />
                            <feMerge>
                                <feMergeNode in="blur" />
                                <feMergeNode in="SourceGraphic" />
                            </feMerge>
                        </filter>
                    </defs>
                    <g filter="url(#lionGlow)">
                        <g fill="url(#maneGold)">
                            <circle cx="120" cy="38" r="27" />
                            <circle cx="157" cy="47" r="25" />
                            <circle cx="186" cy="73" r="24" />
                            <circle cx="193" cy="108" r="23" />
                            <circle cx="180" cy="143" r="23" />
                            <circle cx="151" cy="168" r="24" />
                            <circle cx="120" cy="178" r="23" />
                            <circle cx="88" cy="168" r="23" />
                            <circle cx="59" cy="143" r="23" />
                            <circle cx="47" cy="108" r="23" />
                            <circle cx="54" cy="73" r="24" />
                            <circle cx="83" cy="47" r="25" />
                        </g>
                        <circle cx="120" cy="108" r="72" fill="#8e0b14" opacity="0.54" />
                        <path d="M74 76 Q58 54 72 45 Q89 39 96 62" fill="#b21a23" stroke="#e4af3d" stroke-width="3" />
                        <path d="M166 76 Q182 54 168 45 Q151 39 144 62" fill="#b21a23" stroke="#e4af3d" stroke-width="3" />
                        <ellipse cx="120" cy="108" rx="67" ry="62" fill="url(#lionRed)" stroke="#f1c65d" stroke-width="3" />
                        <path d="M71 102 Q76 62 109 58 Q101 82 87 104 Q76 116 71 102Z" fill="#f8e7b0" opacity="0.18" />
                        <ellipse cx="91" cy="105" rx="23" ry="19" fill="#fff4d5" />
                        <ellipse cx="149" cy="105" rx="23" ry="19" fill="#fff4d5" />
                        <ellipse cx="91" cy="106" rx="8.5" ry="10" />
                        <ellipse cx="149" cy="106" rx="8.5" ry="10" />
                        <circle cx="94" cy="102" r="3" fill="#ffffff" />
                        <circle cx="152" cy="102" r="3" fill="#ffffff" />
                        <path d="M72 81 Q82 70 96 77" fill="none" stroke="url(#faceGold)" stroke-width="5" stroke-linecap="round" />
                        <path d="M144 77 Q158 70 168 81" fill="none" stroke="url(#faceGold)" stroke-width="5" stroke-linecap="round" />
                        <path d="M107 123 Q120 114 133 123 Q130 138 120 140 Q110 138 107 123Z" fill="#d69b2b" />
                        <path d="M120 139 Q120 151 105 154" fill="none" stroke="#7f0911" stroke-width="3.4" stroke-linecap="round" />
                        <path d="M120 139 Q120 151 135 154" fill="none" stroke="#7f0911" stroke-width="3.4" stroke-linecap="round" />
                        <ellipse cx="81" cy="133" rx="12" ry="6" fill="#ef7068" opacity="0.6" />
                        <ellipse cx="159" cy="133" rx="12" ry="6" fill="#ef7068" opacity="0.6" />
                        <path d="M103 65 Q111 52 120 65 Q129 52 137 65 Q130 75 120 70 Q110 75 103 65Z" fill="#f6cf66" />
                        <circle cx="120" cy="58" r="5.5" fill="#7c0a12" />
                        <circle cx="120" cy="58" r="2.2" fill="#ffd96e" />
                    </g>
                </svg>
            </div>

            <p class="home-eyebrow">XISHI WEDDING · SPRING GATHERING</p>
            <h1 class="home-title">
                <span>囍事帮</span>
                <span class="title-dot">·</span>
                <span>迎春</span>
            </h1>
            <p class="home-subtitle">一堂喜气，万般周全</p>
            <div class="gold-divider" aria-hidden="true"><span></span><i></i><span></span></div>
        </header>

        <div class="identity-board">
            <section
                v-for="(section, sectionIndex) in roleSections"
                :key="section.mark"
                class="identity-section"
                :aria-labelledby="`section-role-${sectionIndex}`">
                <div class="identity-section-heading">
                    <span class="section-mark">{{ section.mark }}</span>
                    <div>
                        <h2 :id="`section-role-${sectionIndex}`">{{ section.title }}</h2>
                        <p>{{ section.subtitle }}</p>
                    </div>
                    <span class="section-rule"></span>
                </div>
                <p v-if="sectionIndex === 0" class="couple-live-status">{{ coupleStatus }}</p>
                <div class="identity-grid" :class="{ 'identity-grid-single': section.cards.length === 1 }">
                    <button
                        v-for="card in section.cards"
                        :key="card.role"
                        class="role-btn glass-role-card"
                        :class="{ 'glass-role-card-wide': card.wide }"
                        :data-role="card.role"
                        type="button"
                        @click="openAuth(card.role, card.name)">
                        <span class="role-symbol" aria-hidden="true">
                            <RoleGlyph :role="card.role" />
                        </span>
                        <span class="role-copy">
                            <strong>{{ card.name }}</strong>
                            <small>{{ card.subtitle }}</small>
                        </span>
                        <span class="role-access">{{ card.access }}</span>
                        <svg class="role-chevron" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
                            <path d="m9 5 7 7-7 7" />
                        </svg>
                    </button>
                </div>
            </section>
        </div>

        <section class="custom-role-section">
            <button class="custom-role-entry" type="button" @click="openCustomRoleDialog">
                <span class="custom-role-icon" aria-hidden="true">
                    <RoleGlyph role="OTHER" />
                </span>
                <span class="custom-role-copy">
                    <strong>其他亲友 / 选角色</strong>
                    <small>伴郎、摄像师、大姨等亲友，可通过手机号注册加入</small>
                </span>
                <span class="custom-role-action">选择身份</span>
                <svg class="role-chevron" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
                    <path d="m9 5 7 7-7 7" />
                </svg>
            </button>
        </section>

        <footer class="home-footer"><span></span><p>一纸喜帖，一堂周全</p><span></span></footer>
    </main>

    <dialog
        ref="authDialog"
        class="login-dialog"
        @cancel.prevent="closeAuth"
        @click.self="closeAuth">
        <div class="login-card">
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
                    class="auth-tab"
                    :class="{ 'is-active': authMode === 'register' }"
                    type="button"
                    :disabled="!canSelfRegister"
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
        class="login-dialog custom-role-dialog"
        @cancel.prevent="customRoleOpen = false"
        @click.self="customRoleOpen = false">
        <form class="login-card custom-role-card" @submit.prevent="continueWithCustomRole">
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
