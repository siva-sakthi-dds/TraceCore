document.addEventListener('DOMContentLoaded', () => {
    const chaosBtn = document.getElementById('chaos-btn');
    const chaosStatus = document.getElementById('chaos-status');
    if (!chaosBtn) return;

    if (!TraceCore.isAdmin()) {
        chaosBtn.disabled = true;
        chaosBtn.title = 'ADMIN role required';
        return;
    }

    chaosBtn.addEventListener('click', async () => {
        chaosBtn.disabled = true;
        chaosStatus.textContent = 'Breaking the build…';
        chaosStatus.className = 'badge warning';
        try {
            const target = document.getElementById('chaos-target')?.value || 'production-sim';
            await TraceCore.api(`/api/v1/chaos/break-the-build?targetName=${encodeURIComponent(target)}`, {
                method: 'POST'
            });
            chaosStatus.textContent = 'Failure triggered — check Incident Board';
            chaosStatus.className = 'badge danger';
        } catch (err) {
            chaosStatus.textContent = 'Error: ' + err.message;
            chaosStatus.className = 'badge danger';
        } finally {
            chaosBtn.disabled = false;
        }
    });
});
