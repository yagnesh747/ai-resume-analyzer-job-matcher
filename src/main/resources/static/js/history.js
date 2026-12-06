/**
 * Loads, renders, and manages anonymized match history records from /api/history.
 */
(function () {
    document.addEventListener('DOMContentLoaded', () => {
        loadHistory();
        document.getElementById('clearHistoryBtn')?.addEventListener('click', clearAllHistory);
    });

    async function loadHistory() {
        const container = document.getElementById('historyListContainer');
        const emptyState = document.getElementById('historyEmptyState');
        const clearBtn = document.getElementById('clearHistoryBtn');

        try {
            const response = await fetch(ResumeApp.apiUrl('/api/history'));
            if (!response.ok) {
                ResumeApp.showAlert(
                    'historyAlertBox',
                    'danger',
                    ResumeApp.backendUnavailableMessage('Unable to load analysis history.')
                );
                return;
            }
            const items = await ResumeApp.parseJsonSafe(response);
            if (!items) {
                ResumeApp.showAlert(
                    'historyAlertBox',
                    'danger',
                    ResumeApp.backendUnavailableMessage('Unable to parse analysis history response.')
                );
                return;
            }
            if (!Array.isArray(items) || items.length === 0) {
                container.innerHTML = '';
                emptyState?.classList.remove('d-none');
                clearBtn?.classList.add('d-none');
                return;
            }

            emptyState?.classList.add('d-none');
            clearBtn?.classList.remove('d-none');
            container.innerHTML = items.map(renderCard).join('');

            container.querySelectorAll('[data-delete-id]').forEach(btn => {
                btn.addEventListener('click', () => deleteEntry(btn.getAttribute('data-delete-id')));
            });
        } catch (err) {
            ResumeApp.showAlert('historyAlertBox', 'danger', 'Network error while loading history.');
        }
    }

    function renderCard(item) {
        const matched = Array.isArray(item.matchedSkills) ? item.matchedSkills : [];
        const missing = Array.isArray(item.missingSkills) ? item.missingSkills : [];
        const matchedPills = matched.length
            ? matched.slice(0, 8).map(s => `<span class="skill-pill skill-pill-matched">${ResumeApp.escapeHtml(s)}</span>`).join('')
            : '<span class="text-muted small">None</span>';
        const missingPills = missing.length
            ? missing.slice(0, 8).map(s => `<span class="skill-pill skill-pill-missing">${ResumeApp.escapeHtml(s)}</span>`).join('')
            : '<span class="text-muted small">None</span>';

        return `
            <section class="clean-card">
                <div class="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-3">
                    <div>
                        <h2 class="h5 fw-bold mb-1">${ResumeApp.escapeHtml(item.jobTitle || 'Target Role')}</h2>
                        <div class="text-muted small">
                            <i class="bi bi-clock me-1"></i>${ResumeApp.escapeHtml(item.analysisTimestamp || '-')}
                        </div>
                    </div>
                    <div class="d-flex align-items-center gap-2">
                        <span class="badge bg-primary fs-6 px-3 py-2">${Number(item.combinedScore || 0).toFixed(1)}% Overall</span>
                        <button type="button" class="btn btn-sm btn-outline-secondary"
                                data-delete-id="${item.id}" aria-label="Delete history entry">
                            <i class="bi bi-trash"></i>
                        </button>
                    </div>
                </div>
                <div class="row g-2 mb-3 small">
                    <div class="col-md-4"><strong>Skill Match:</strong> ${Number(item.skillMatchScore || 0).toFixed(2)}% (${item.matchedSkillCount}/${item.totalJobSkills})</div>
                    <div class="col-md-4"><strong>TF-IDF Similarity:</strong> ${Number(item.textSimilarityScore || 0).toFixed(2)}%</div>
                    <div class="col-md-4"><strong>Inferred Skills:</strong> ${item.inferredSkillCount}</div>
                </div>
                <div class="mb-2"><strong class="small text-success me-2">Matched:</strong>${matchedPills}</div>
                <div><strong class="small text-warning-emphasis me-2">Missing:</strong>${missingPills}</div>
            </section>
        `;
    }

    async function deleteEntry(id) {
        if (!id) return;
        try {
            const response = await fetch(ResumeApp.apiUrl(`/api/history/${encodeURIComponent(id)}`), { method: 'DELETE' });
            if (response.ok) {
                ResumeApp.showAlert('historyAlertBox', 'success', 'History entry removed.');
                await loadHistory();
            } else {
                ResumeApp.showAlert(
                    'historyAlertBox',
                    'danger',
                    ResumeApp.backendUnavailableMessage('Failed to delete history entry.')
                );
            }
        } catch (err) {
            ResumeApp.showAlert('historyAlertBox', 'danger', ResumeApp.backendUnavailableMessage('Failed to delete history entry.'));
        }
    }

    async function clearAllHistory() {
        try {
            const response = await fetch(ResumeApp.apiUrl('/api/history'), { method: 'DELETE' });
            if (response.ok) {
                ResumeApp.showAlert('historyAlertBox', 'success', 'All history entries cleared.');
                await loadHistory();
            } else {
                ResumeApp.showAlert(
                    'historyAlertBox',
                    'danger',
                    ResumeApp.backendUnavailableMessage('Failed to clear history.')
                );
            }
        } catch (err) {
            ResumeApp.showAlert('historyAlertBox', 'danger', ResumeApp.backendUnavailableMessage('Failed to clear history.'));
        }
    }
})();
