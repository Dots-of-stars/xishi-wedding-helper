// Access Token 仅保存在当前页面内存，刷新页面后通过 HttpOnly Cookie 续签
(function () {
    var accessToken = null;
    var refreshPromise = null;

    function storeProfile(profile) {
        if (!profile) {
            return;
        }
        localStorage.removeItem('authToken');
        localStorage.setItem('role', profile.role || 'GUEST');
        localStorage.setItem('memberName', profile.displayName || '访客');
        if (profile.customRole) {
            localStorage.setItem('customRole', profile.customRole);
        } else {
            localStorage.removeItem('customRole');
        }
    }

    function clearProfile() {
        accessToken = null;
        localStorage.removeItem('authToken');
        localStorage.removeItem('role');
        localStorage.removeItem('memberName');
        localStorage.removeItem('customRole');
    }

    async function readResponse(response) {
        try {
            var body = await response.json();
            return body && Object.prototype.hasOwnProperty.call(body, 'code')
                ? body.data
                : body;
        } catch (error) {
            return null;
        }
    }

    async function refreshAccessToken() {
        if (refreshPromise) {
            return refreshPromise;
        }
        refreshPromise = (async function () {
            try {
                var response = await fetch('/api/auth/refresh', {
                    method: 'POST',
                    credentials: 'same-origin',
                    headers: { 'Accept': 'application/json' }
                });
                if (!response.ok) {
                    clearProfile();
                    return null;
                }
                var profile = await readResponse(response);
                if (!profile || !profile.token) {
                    clearProfile();
                    return null;
                }
                accessToken = profile.token;
                storeProfile(profile);
                return profile;
            } catch (error) {
                clearProfile();
                return null;
            }
        })().finally(function () {
            refreshPromise = null;
        });
        return refreshPromise;
    }

    async function authenticatedFetch(url, options, allowRetry) {
        if (!accessToken) {
            var refreshed = await refreshAccessToken();
            if (!refreshed) {
                return handleUnauthorized();
            }
        }

        var requestOptions = Object.assign({}, options || {});
        var headers = new Headers(requestOptions.headers || {});
        headers.set('Authorization', 'Bearer ' + accessToken);
        requestOptions.headers = headers;
        requestOptions.credentials = 'same-origin';

        var response = await fetch(url, requestOptions);
        if (response.status === 401 && allowRetry !== false) {
            accessToken = null;
            var profile = await refreshAccessToken();
            if (profile) {
                return authenticatedFetch(url, options, false);
            }
            return handleUnauthorized();
        }
        return response;
    }

    function handleUnauthorized() {
        clearProfile();
        if (window.location.pathname !== '/' && window.location.pathname !== '/select-role/') {
            window.location.replace('/select-role/');
        }
        return Promise.resolve(new Response(
            JSON.stringify({ code: 401, message: '登录已失效，请重新登录', data: null }),
            {
                status: 401,
                headers: { 'Content-Type': 'application/json' }
            }));
    }

    async function ensureSession() {
        var response = await authenticatedFetch('/api/auth/session', {
            method: 'GET',
            headers: { 'Accept': 'application/json' }
        });
        if (!response.ok) {
            return null;
        }
        var profile = await readResponse(response);
        storeProfile(profile);
        return profile;
    }

    async function logout() {
        try {
            await fetch('/api/auth/logout', {
                method: 'POST',
                credentials: 'same-origin',
                headers: { 'Accept': 'application/json' }
            });
        } finally {
            clearProfile();
        }
    }

    window.AuthSession = {
        setProfile: function (profile) {
            accessToken = profile && profile.token ? profile.token : accessToken;
            storeProfile(profile);
        },
        clear: clearProfile,
        fetch: authenticatedFetch,
        ensure: ensureSession,
        logout: logout
    };
})();
