document.addEventListener('DOMContentLoaded', function () {
    var memberRoles = ['GROOM', 'BRIDE', 'SIBLING'];
    var roleButtons = document.querySelectorAll('.role-btn');
    var loginDialog = document.getElementById('login-dialog');
    var loginForm = document.getElementById('login-form');
    var loginRoleName = document.getElementById('login-role-name');
    var passwordInput = document.getElementById('login-password');
    var loginError = document.getElementById('login-error');
    var loginSubmit = document.getElementById('login-submit');
    var closeButton = document.getElementById('login-close');
    var selectedRole = null;

    function enterWorkspace(role) {
        localStorage.setItem('role', role);
        window.location.href = '/dashboard';
    }

    function setLoginError(message) {
        loginError.textContent = message || '';
    }

    function openLogin(role, roleName) {
        selectedRole = role;
        loginRoleName.textContent = roleName;
        passwordInput.value = '';
        setLoginError('');
        loginDialog.showModal();
        window.setTimeout(function () {
            passwordInput.focus();
        }, 50);
    }

    function closeLogin() {
        selectedRole = null;
        setLoginError('');
        loginDialog.close();
    }

    for (var i = 0; i < roleButtons.length; i++) {
        roleButtons[i].addEventListener('click', function () {
            var role = this.getAttribute('data-role');
            if (memberRoles.indexOf(role) !== -1) {
                openLogin(role, this.textContent.trim());
                return;
            }
            enterWorkspace(role);
        });
    }

    closeButton.addEventListener('click', closeLogin);

    loginDialog.addEventListener('click', function (event) {
        if (event.target === loginDialog) {
            closeLogin();
        }
    });

    loginDialog.addEventListener('cancel', function () {
        selectedRole = null;
        setLoginError('');
    });

    loginForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!selectedRole) {
            return;
        }

        var password = passwordInput.value;
        if (!password) {
            setLoginError('请输入密码');
            passwordInput.focus();
            return;
        }

        setLoginError('');
        loginSubmit.disabled = true;
        loginSubmit.textContent = '验证中...';

        try {
            var response = await fetch('/api/auth/login', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({
                    role: selectedRole,
                    password: password
                })
            });

            if (response.ok) {
                enterWorkspace(selectedRole);
                return;
            }
            if (response.status === 401) {
                setLoginError('密码不正确，请重新输入');
                passwordInput.select();
                return;
            }
            setLoginError('登录服务暂时不可用，请稍后再试');
        } catch (error) {
            setLoginError('网络连接失败，请检查后重试');
        } finally {
            loginSubmit.disabled = false;
            loginSubmit.textContent = '进入工作台';
        }
    });
});
