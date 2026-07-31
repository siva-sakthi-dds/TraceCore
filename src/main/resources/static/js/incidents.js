document.addEventListener('DOMContentLoaded', () => {
    TraceCore.requireAuth();

    const STAGES = ['DETECTED', 'DIAGNOSING', 'RESOLVED', 'VERIFIED', 'RECOVERED'];
    const boardEl = document.getElementById('incident-board');
    const isAdmin = TraceCore.isAdmin();

    async function loadIncidents() {
        TraceCore.showSkeleton(boardEl, 5);
        try {
            const incidents = await TraceCore.api('/api/v1/incidents');
            renderBoard(incidents);
        } catch (err) {
            TraceCore.showError(boardEl, err.message);
        }
    }

    function nextStage(current) {
        const idx = STAGES.indexOf(current);
        return idx >= 0 && idx < STAGES.length - 1 ? STAGES[idx + 1] : null;
    }

    function renderBoard(incidents) {
        if (incidents.length === 0) {
            boardEl.innerHTML = `<div class="empty-state">No incidents yet — trigger a deploy (or break the build) to get started.</div>`;
            return;
        }

        boardEl.innerHTML = `<div class="kanban">${STAGES.map(stage => `
            <div class="kanban-column">
                <h3>${stage}</h3>
                ${incidents.filter(i => i.status === stage).map(i => renderCard(i)).join('') || ''}
            </div>
        `).join('')}</div>`;

        if (isAdmin) {
            boardEl.querySelectorAll('[data-advance-id]').forEach(btn => {
                btn.addEventListener('click', () => advance(btn.getAttribute('data-advance-id'), btn.getAttribute('data-current-status')));
            });
        }
    }

    function renderCard(incident) {
        const next = nextStage(incident.status);
        const advanceButton = (isAdmin && next)
            ? `<button data-advance-id="${incident.id}" data-current-status="${incident.status}" style="margin-top:8px;width:100%">Advance → ${next}</button>`
            : '';
        return `
            <div class="kanban-card">
                <div style="font-size:0.8rem;color:var(--text-secondary)">Deploy ${incident.deployId.substring(0, 8)}…</div>
                <div style="margin:6px 0"><span class="badge ${TraceCore.statusBadgeClass(incident.status)}">${incident.status}</span></div>
                ${incident.rootCauseNote ? `<div style="font-size:0.85rem">${incident.rootCauseNote}</div>` : ''}
                ${advanceButton}
            </div>
        `;
    }

    async function advance(id, currentStatus) {
        const next = nextStage(currentStatus);
        if (!next) return;

        let rootCauseNote = null;
        if (next === 'RESOLVED') {
            rootCauseNote = prompt('Root cause note (optional):') || '';
        }

        try {
            await TraceCore.api(`/api/v1/incidents/${id}/transition`, {
                method: 'PATCH',
                body: JSON.stringify({ targetStatus: next, rootCauseNote })
            });
            await loadIncidents();
        } catch (err) {
            alert('Could not advance incident: ' + err.message);
        }
    }

    loadIncidents();
    setInterval(loadIncidents, 5000);
});
