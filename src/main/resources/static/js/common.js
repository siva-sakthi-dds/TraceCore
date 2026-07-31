// Shared helpers used by dashboard.js, incidents.js, chaos.js, and the admin/login pages.
// Vanilla JS only — no build step, no bundler (Section 2 locked stack).

const TraceCore = (() => {
    const TOKEN_KEY = 'tracecore_token';
    const ROLE_KEY = 'tracecore_role';
    const USERNAME_KEY = 'tracecore_username';

    function saveSession(loginResponse) {
        sessionStorage.setItem(TOKEN_KEY, loginResponse.token);
        sessionStorage.setItem(ROLE_KEY, loginResponse.role);
        sessionStorage.setItem(USERNAME_KEY, loginResponse.username);
    }

    function getToken() {
        return sessionStorage.getItem(TOKEN_KEY);
    }

    function getRole() {
        return sessionStorage.getItem(ROLE_KEY);
    }

    function getUsername() {
        return sessionStorage.getItem(USERNAME_KEY);
    }

    function isAdmin() {
        return getRole() === 'ADMIN';
    }

    function logout() {
        sessionStorage.clear();
        window.location.href = '/login';
    }

    function requireAuth() {
        if (!getToken()) {
            window.location.href = '/login';
        }
    }

    async function api(path, options = {}) {
        const token = getToken();
        const headers = Object.assign(
            { 'Content-Type': 'application/json' },
            token ? { Authorization: `Bearer ${token}` } : {},
            options.headers || {}
        );

        const response = await fetch(path, Object.assign({}, options, { headers }));

        if (response.status === 401) {
            logout();
            throw new Error('Session expired');
        }

        if (!response.ok) {
            let message = `Request failed (${response.status})`;
            try {
                const body = await response.json();
                message = body.message || message;
            } catch (_) { /* non-JSON error body */ }
            throw new Error(message);
        }

        if (response.status === 204) {
            return null;
        }
        return response.json();
    }

    function showError(container, message) {
        container.innerHTML = `<div class="error-banner">⚠️ ${message}</div>`;
    }

    function showSkeleton(container, count = 3) {
        container.innerHTML = Array.from({ length: count })
            .map(() => '<div class="skeleton" style="margin-bottom:12px"></div>')
            .join('');
    }

    function statusBadgeClass(status) {
        switch (status) {
            case 'SUCCESS':
            case 'RECOVERED':
            case 'VERIFIED':
                return 'success';
            case 'FAILED':
            case 'DETECTED':
                return 'danger';
            case 'PENDING':
            case 'DIAGNOSING':
            case 'RESOLVED':
                return 'warning';
            default:
                return 'neutral';
        }
    }

    // Polls /actuator/health every 15s and reflects it in any element with id="system-status".
    async function pollSystemHealth() {
        const el = document.getElementById('system-status');
        if (!el) return;
        try {
            const res = await fetch('/actuator/health');
            const body = await res.json();
            const healthy = body.status === 'UP';
            el.className = 'status-pill ' + (healthy ? 'healthy' : 'critical');
            el.innerHTML = `<span class="status-dot"></span> ${healthy ? 'All Systems Nominal' : 'System Degraded'}`;
        } catch (e) {
            el.className = 'status-pill critical';
            el.innerHTML = `<span class="status-dot"></span> Status Unknown`;
        }
    }

    return {
        saveSession, getToken, getRole, getUsername, isAdmin, logout, requireAuth,
        api, showError, showSkeleton, statusBadgeClass, pollSystemHealth
    };
})();

document.addEventListener('DOMContentLoaded', () => {
    TraceCore.pollSystemHealth();
    setInterval(TraceCore.pollSystemHealth, 15000);

    const logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', TraceCore.logout);
    }

    const usernameEl = document.getElementById('current-username');
    if (usernameEl) {
        usernameEl.textContent = TraceCore.getUsername() || '';
    }
});
