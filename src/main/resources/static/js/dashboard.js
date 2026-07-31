document.addEventListener('DOMContentLoaded', () => {
    TraceCore.requireAuth();

    const deployForm = document.getElementById('deploy-form');
    const deployListEl = document.getElementById('deploys-list');
    const metricSuccessRate = document.getElementById('metric-success-rate');
    const metricOpenIncidents = document.getElementById('metric-open-incidents');
    const metricTotalDeploys = document.getElementById('metric-total-deploys');
    const deployError = document.getElementById('deploy-error');

    async function loadDeploys() {
        TraceCore.showSkeleton(deployListEl);
        try {
            const deploys = await TraceCore.api('/api/v1/deploys');
            renderDeploys(deploys);
            renderHeadline(deploys);
        } catch (err) {
            TraceCore.showError(deployListEl, err.message);
        }
    }

    async function loadOpenIncidentsCount() {
        try {
            const incidents = await TraceCore.api('/api/v1/incidents');
            const open = incidents.filter(i => i.status !== 'RECOVERED').length;
            metricOpenIncidents.textContent = open;
        } catch (_) {
            metricOpenIncidents.textContent = '—';
        }
    }

    function renderHeadline(deploys) {
        const total = deploys.length;
        const successes = deploys.filter(d => d.status === 'SUCCESS').length;
        const rate = total === 0 ? 100 : Math.round((successes / total) * 100);
        metricSuccessRate.textContent = rate + '%';
        metricTotalDeploys.textContent = total;
    }

    function renderDeploys(deploys) {
        if (deploys.length === 0) {
            deployListEl.innerHTML = `<div class="empty-state">No deploys yet — trigger one above to get started.</div>`;
            return;
        }

        const rows = deploys.slice(0, 25).map(d => `
            <tr>
                <td>${d.targetName}</td>
                <td><span class="badge ${TraceCore.statusBadgeClass(d.status)}">${d.status}</span></td>
                <td><a href="/deploys/${d.id}">${d.traceId ? d.traceId.substring(0, 12) + '…' : '—'}</a></td>
                <td>${new Date(d.startedAt).toLocaleTimeString()}</td>
                <td><a href="http://localhost:3000/explore?left=%7B%22datasource%22:%22Tempo%22%7D" target="_blank" rel="noopener">View Trace ↗</a></td>
            </tr>
        `).join('');

        deployListEl.innerHTML = `
            <table>
                <thead><tr><th>Target</th><th>Status</th><th>Trace ID</th><th>Started</th><th></th></tr></thead>
                <tbody>${rows}</tbody>
            </table>
        `;
    }

    if (deployForm) {
        deployForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            deployError.style.display = 'none';
            const targetName = document.getElementById('target-name').value;
            const submitBtn = deployForm.querySelector('button[type="submit"]');
            submitBtn.disabled = true;
            try {
                await TraceCore.api('/api/v1/deploys', {
                    method: 'POST',
                    body: JSON.stringify({ targetName, simulateFailure: false })
                });
                await loadDeploys();
                await loadOpenIncidentsCount();
            } catch (err) {
                deployError.textContent = '⚠️ ' + err.message;
                deployError.style.display = 'flex';
            } finally {
                submitBtn.disabled = false;
            }
        });
    }

    // Rotating, dismissible promo banner (Section 11.10) — for realism, not real advertising.
    const promoMessages = [
        '🔐 Security Tip: Rotate your JWT signing key every 90 days.',
        '📊 Platform Update: Business metrics now available on the main dashboard.',
        '✅ System Health: 99.96% success rate over the last 24 hours.'
    ];
    const promoEl = document.getElementById('promo-banner');
    if (promoEl) {
        let idx = 0;
        const textEl = promoEl.querySelector('.promo-text');
        textEl.textContent = promoMessages[idx];
        setInterval(() => {
            idx = (idx + 1) % promoMessages.length;
            textEl.textContent = promoMessages[idx];
        }, 8000);
        const dismissBtn = promoEl.querySelector('.dismiss');
        dismissBtn.addEventListener('click', () => promoEl.style.display = 'none');
    }

    loadDeploys();
    loadOpenIncidentsCount();
    setInterval(() => { loadDeploys(); loadOpenIncidentsCount(); }, 5000);
});
