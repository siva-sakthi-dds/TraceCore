document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('login-form');
    const errorBox = document.getElementById('login-error');

    if (TraceCore.getToken()) {
        window.location.href = '/dashboard';
        return;
    }

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        errorBox.style.display = 'none';

        const username = document.getElementById('username').value.trim();
        const password = document.getElementById('password').value;

        try {
            const response = await fetch('/api/v1/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ username, password })
            });

            if (!response.ok) {
                const body = await response.json().catch(() => ({}));
                throw new Error(body.message || 'Invalid username or password');
            }

            const loginResponse = await response.json();
            TraceCore.saveSession(loginResponse);
            window.location.href = '/dashboard';
        } catch (err) {
            errorBox.textContent = '⚠️ ' + err.message;
            errorBox.style.display = 'flex';
        }
    });
});
