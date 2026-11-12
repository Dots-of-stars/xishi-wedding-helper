import './auth-session.js';

// 角色选择、登录与注册交互
document.addEventListener('DOMContentLoaded', function () {
    var roleButtons = document.querySelectorAll('.role-btn');
    var authDialog = document.getElementById('login-dialog');
    var closeButton = document.getElementById('login-close');
    var loginTab = document.getElementById('auth-tab-login');
    var registerTab = document.getElementById('auth-tab-register');
    var smsTab = document.getElementById('auth-tab-sms');
    var loginForm = document.getElementById('login-form');
    var registerForm = document.getElementById('register-form');
    var smsLoginForm = document.getElementById('sms-login-form');
    var roleNameLabel = document.getElementById('login-role-name');
    var authDescription = document.getElementById('auth-description');
    var loginUsername = document.getElementById('login-username');
    var loginPassword = document.getElementById('login-password');
    var loginError = document.getElementById('login-error');
    var loginSubmit = document.getElementById('login-submit');
    var registerUsername = document.getElementById('register-username');
    var registerDisplayName = document.getElementById('register-display-name');
    var registerPhone = document.getElementById('register-phone');
    var registerSmsCode = document.getElementById('register-sms-code');
    var registerSmsStatus = document.getElementById('register-sms-status');
    var registerSendCode = document.getElementById('register-send-code');
    var registerPassword = document.getElementById('register-password');
    var registerConfirmPassword = document.getElementById('register-confirm-password');
    var registerError = document.getElementById('register-error');
    var registerSubmit = document.getElementById('register-submit');
    var smsLoginPhone = document.getElementById('sms-login-phone');
    var smsLoginCode = document.getElementById('sms-login-code');
    var smsLoginStatus = document.getElementById('sms-login-status');
    var smsLoginError = document.getElementById('sms-login-error');
    var smsLoginSendCode = document.getElementById('sms-login-send-code');
    var smsLoginSubmit = document.getElementById('sms-login-submit');
    var customRoleEntry = document.getElementById('custom-role-entry');
    var customRoleDialog = document.getElementById('custom-role-dialog');
    var customRoleForm = document.getElementById('custom-role-form');
    var customRoleInput = document.getElementById('custom-role-input');
    var customRoleError = document.getElementById('custom-role-error');
    var customRoleClose = document.getElementById('custom-role-close');
    var coupleLiveStatus = document.getElementById('couple-live-status');
    var selectedRole = null;
    var selectedCustomRole = null;
    var cooldowns = {};
    var selfRegisterableRoles = {
        SIBLING: true,
        OTHER: true
    };

    function enterWorkspace(profile) {
        window.AuthSession.setProfile(profile);
        window.location.href = '/dashboard/';
    }

    function showMode(mode) {
        if (mode === 'register' && selectedRole && !selfRegisterableRoles[selectedRole]) {
            mode = 'login';
            loginError.textContent = '该身份为系统预置账号，请直接登录';
        }
        var forms = {
            login: loginForm,
            register: registerForm,
            sms: smsLoginForm
        };
        var tabs = {
            login: loginTab,
            register: registerTab,
            sms: smsTab
        };

        Object.keys(forms).forEach(function (key) {
            var active = key === mode;
            forms[key].hidden = !active;
            tabs[key].classList.toggle('is-active', active);
            tabs[key].setAttribute('aria-selected', active ? 'true' : 'false');
        });

        authDescription.textContent = mode === 'login'
            ? '使用账号密码登录'
            : mode === 'register'
                ? '注册时将手机号绑定到家庭成员账号'
                : '通过已绑定手机号和验证码登录';

        var focusTarget = mode === 'login' ? loginUsername
            : mode === 'register' ? registerUsername
                : smsLoginPhone;
        window.setTimeout(function () {
            focusTarget.focus();
        }, 30);
    }

    function clearFeedback() {
        loginError.textContent = '';
        registerError.textContent = '';
        registerSmsStatus.textContent = '';
        registerSmsStatus.classList.remove('is-error');
        smsLoginError.textContent = '';
        smsLoginStatus.textContent = '';
        smsLoginStatus.classList.remove('is-error');
    }

    function openAuth(role, roleName, customRole, mode) {
        selectedRole = role;
        selectedCustomRole = customRole || null;
        roleNameLabel.textContent = roleName;
        var canSelfRegister = Boolean(selfRegisterableRoles[role]);
        registerTab.disabled = !canSelfRegister;
        registerTab.setAttribute('aria-disabled', canSelfRegister ? 'false' : 'true');
        registerTab.title = canSelfRegister ? '' : '该身份为系统预置账号，请直接登录';
        clearFeedback();
        loginPassword.value = '';
        registerPassword.value = '';
        registerConfirmPassword.value = '';
        registerSmsCode.value = '';
        smsLoginCode.value = '';
        if (!authDialog.open) {
            authDialog.showModal();
        }
        showMode(mode || 'login');
    }

    function closeAuth() {
        selectedRole = null;
        selectedCustomRole = null;
        clearFeedback();
        authDialog.close();
    }

    async function readResponseBody(response) {
        try {
            return await response.json();
        } catch (error) {
            return {};
        }
    }

    async function readApiResponse(response) {
        var body = await readResponseBody(response);
        var wrapped = body && Object.prototype.hasOwnProperty.call(body, 'code');
        return {
            response: response,
            message: wrapped ? body.message : (body.message || ''),
            data: wrapped ? body.data : body,
            code: wrapped ? body.code : response.status
        };
    }

    function setHint(element, message, isError) {
        element.textContent = message || '';
        element.classList.toggle('is-error', Boolean(isError));
    }

    function startCooldown(button, seconds, defaultText) {
        if (cooldowns[button.id]) {
            window.clearInterval(cooldowns[button.id]);
        }
        var remaining = Math.max(1, Number(seconds) || 60);
        button.disabled = true;
        button.textContent = remaining + 's 后重试';
        cooldowns[button.id] = window.setInterval(function () {
            remaining--;
            if (remaining <= 0) {
                window.clearInterval(cooldowns[button.id]);
                delete cooldowns[button.id];
                button.disabled = false;
                button.textContent = defaultText;
                return;
            }
            button.textContent = remaining + 's 后重试';
        }, 1000);
    }

    async function requestSmsCode(phone, purpose, button, statusElement) {
        if (!/^1[3-9]\d{9}$/.test(phone)) {
            setHint(statusElement, '请输入正确的 11 位手机号', true);
            return;
        }

        var defaultText = button.textContent;
        button.disabled = true;
        button.textContent = '发送中...';
        setHint(statusElement, '', false);

        try {
            var response = await fetch('/api/auth/sms/send-code', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({ phone: phone, purpose: purpose })
            });
            var result = await readApiResponse(response);
            if (!response.ok || result.code >= 400) {
                setHint(statusElement, result.message || '验证码发送失败', true);
                button.disabled = false;
                button.textContent = defaultText;
                return;
            }

            var smsResult = result.data || {};
            if (smsResult.debugCode) {
                setHint(statusElement, '开发模式验证码：' + smsResult.debugCode, false);
            } else {
                setHint(statusElement, result.message || '验证码已发送', false);
            }
            startCooldown(button, smsResult.retryAfter, defaultText);
        } catch (error) {
            setHint(statusElement, '网络连接失败，请稍后重试', true);
            button.disabled = false;
            button.textContent = defaultText;
        }
    }

    for (var i = 0; i < roleButtons.length; i++) {
        roleButtons[i].addEventListener('click', function () {
            var role = this.getAttribute('data-role');
            var roleNameElement = this.querySelector('.role-copy strong');
            openAuth(role, roleNameElement ? roleNameElement.textContent.trim() : role, null, 'login');
        });
    }

    customRoleEntry.addEventListener('click', function () {
        customRoleError.textContent = '';
        if (!customRoleDialog.open) {
            customRoleDialog.showModal();
        }
        window.setTimeout(function () {
            customRoleInput.focus();
        }, 40);
    });

    customRoleClose.addEventListener('click', function () {
        customRoleDialog.close();
    });

    customRoleDialog.addEventListener('click', function (event) {
        if (event.target === customRoleDialog) {
            customRoleDialog.close();
        }
    });

    customRoleForm.addEventListener('submit', function (event) {
        event.preventDefault();
        var customRole = customRoleInput.value.trim();
        if (!customRole) {
            customRoleError.textContent = '请输入你的身份';
            return;
        }
        customRoleError.textContent = '';
        customRoleDialog.close();
        openAuth('OTHER', customRole, customRole, 'register');
    });

    fetch('/api/public/couple', {
        headers: { 'Accept': 'application/json' }
    })
        .then(function (response) {
            if (!response.ok) {
                throw new Error('HTTP ' + response.status);
            }
            return response.json();
        })
        .then(function (body) {
            var couple = body && Object.prototype.hasOwnProperty.call(body, 'code')
                ? body.data
                : body;
            coupleLiveStatus.textContent =
                '已登记新人：' + (couple.groomName || '新郎') +
                ' × ' + (couple.brideName || '新娘');
        })
        .catch(function () {
            coupleLiveStatus.textContent = '新人席位已备好，静候良辰';
        });

    loginTab.addEventListener('click', function () {
        showMode('login');
    });
    registerTab.addEventListener('click', function () {
        showMode('register');
    });
    smsTab.addEventListener('click', function () {
        showMode('sms');
    });
    closeButton.addEventListener('click', closeAuth);
    authDialog.addEventListener('click', function (event) {
        if (event.target === authDialog) {
            closeAuth();
        }
    });
    authDialog.addEventListener('cancel', function () {
        selectedRole = null;
        selectedCustomRole = null;
        clearFeedback();
    });

    registerSendCode.addEventListener('click', function () {
        requestSmsCode(registerPhone.value.trim(), 'REGISTER', registerSendCode, registerSmsStatus);
    });
    smsLoginSendCode.addEventListener('click', function () {
        requestSmsCode(smsLoginPhone.value.trim(), 'LOGIN', smsLoginSendCode, smsLoginStatus);
    });

    loginForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        var username = loginUsername.value.trim();
        var password = loginPassword.value;
        if (!username || !password) {
            loginError.textContent = '请输入账号和密码';
            return;
        }

        loginError.textContent = '';
        loginSubmit.disabled = true;
        loginSubmit.textContent = '正在登录...';
        try {
            var response = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify({ username: username, password: password })
            });
            var result = await readApiResponse(response);
            var profile = result.data;
            if (response.ok && profile && profile.token) {
                enterWorkspace(profile);
                return;
            }
            loginError.textContent = response.status === 401
                ? '账号或密码不正确'
                : (result.message || '登录失败，请稍后重试');
        } catch (error) {
            loginError.textContent = '网络连接失败，请检查后重试';
        } finally {
            loginSubmit.disabled = false;
            loginSubmit.textContent = '登录并进入工作台';
        }
    });

    registerForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!selectedRole) {
            return;
        }

        var username = registerUsername.value.trim();
        var displayName = registerDisplayName.value.trim();
        var phone = registerPhone.value.trim();
        var smsCode = registerSmsCode.value.trim();
        var password = registerPassword.value;
        var confirmPassword = registerConfirmPassword.value;

        if (!/^[A-Za-z0-9_]{3,30}$/.test(username)) {
            registerError.textContent = '账号需为 3-30 位字母、数字或下划线';
            return;
        }
        if (!displayName) {
            registerError.textContent = '请输入显示姓名';
            return;
        }
        if (!/^1[3-9]\d{9}$/.test(phone)) {
            registerError.textContent = '请输入正确的手机号';
            return;
        }
        if (!/^\d{6}$/.test(smsCode)) {
            registerError.textContent = '请输入 6 位短信验证码';
            return;
        }
        if (password.length < 6 || password.length > 72) {
            registerError.textContent = '密码长度必须为 6-72 位';
            return;
        }
        if (password !== confirmPassword) {
            registerError.textContent = '两次输入的密码不一致';
            return;
        }

        registerError.textContent = '';
        registerSubmit.disabled = true;
        registerSubmit.textContent = '正在注册...';
        try {
            var response = await fetch('/api/auth/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify({
                    username: username,
                    displayName: displayName,
                    role: selectedRole,
                    customRole: selectedCustomRole,
                    phone: phone,
                    smsCode: smsCode,
                    password: password
                })
            });
            var result = await readApiResponse(response);
            var profile = result.data;
            if (response.ok && profile && profile.token) {
                enterWorkspace(profile);
                return;
            }
            registerError.textContent = result.message
                || (response.status === 409 ? '账号、姓名或手机号已被使用' : '注册失败，请检查填写内容');
        } catch (error) {
            registerError.textContent = '网络连接失败，请检查后重试';
        } finally {
            registerSubmit.disabled = false;
            registerSubmit.textContent = '注册并进入工作台';
        }
    });

    smsLoginForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        var phone = smsLoginPhone.value.trim();
        var code = smsLoginCode.value.trim();
        if (!/^1[3-9]\d{9}$/.test(phone) || !/^\d{6}$/.test(code)) {
            smsLoginError.textContent = '请输入正确的手机号和 6 位验证码';
            return;
        }

        smsLoginError.textContent = '';
        smsLoginSubmit.disabled = true;
        smsLoginSubmit.textContent = '正在验证...';
        try {
            var response = await fetch('/api/auth/sms-login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify({ phone: phone, code: code })
            });
            var result = await readApiResponse(response);
            var profile = result.data;
            if (response.ok && profile && profile.token) {
                enterWorkspace(profile);
                return;
            }
            smsLoginError.textContent = result.message || '验证码登录失败';
        } catch (error) {
            smsLoginError.textContent = '网络连接失败，请检查后重试';
        } finally {
            smsLoginSubmit.disabled = false;
            smsLoginSubmit.textContent = '验证码登录';
        }
    });
});
