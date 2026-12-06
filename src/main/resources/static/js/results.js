/**
 * Renders the clean Analysis Report (Sections A-E), Chart.js visuals, and PDF download.
 */
(function () {
    let currentResult = null;
    let gaugeChartInstance = null;
    let comparisonChartInstance = null;

    document.addEventListener('DOMContentLoaded', () => {
        const raw = sessionStorage.getItem('resumeMatchResult');
        const emptyState = document.getElementById('emptyResultsState');
        const dashboard = document.getElementById('resultsDashboard');

        if (!raw) {
            emptyState?.classList.remove('d-none');
            return;
        }

        try {
            currentResult = JSON.parse(raw);
        } catch (err) {
            emptyState?.classList.remove('d-none');
            return;
        }

        dashboard?.classList.remove('d-none');
        renderReport(currentResult);

        document.getElementById('downloadReportBtn')?.addEventListener('click', downloadPdfReport);
    });

    function renderReport(data) {
        const combined = Number(data.combinedScore || 0);
        const skillScore = Number(data.skillMatchScore || 0);
        const tfidfScore = Number(data.textSimilarityScore || 0);
        const matched = Array.isArray(data.matchedSkills) ? data.matchedSkills : [];
        const explicitMatched = Array.isArray(data.explicitlyMatchedSkills) ? data.explicitlyMatchedSkills : matched;
        const manualConfirmed = Array.isArray(data.manuallyConfirmedSkills) ? data.manuallyConfirmedSkills : [];
        const inferred = Array.isArray(data.inferredSkills) ? data.inferredSkills : [];
        const missing = Array.isArray(data.skillsNotDetected) ? data.skillsNotDetected : [];
        const totalSkills = Number(data.totalJobSkills || 0);
        const matchedCount = Number(data.matchedSkillCount || 0);
        const inferredCount = Number(data.inferredSkillCount ?? inferred.length);

        const displayTitle = (data.jobTitle && data.jobTitle.trim()) ? data.jobTitle.trim() : 'Target Role';
        document.getElementById('resultJobTitle').textContent = displayTitle;
        const summaryRoleEl = document.getElementById('summaryTargetRole');
        if (summaryRoleEl) summaryRoleEl.textContent = displayTitle;
        document.getElementById('resultTimestamp').textContent = data.analysisTimestamp || '-';
        document.getElementById('combinedScoreValue').textContent = `${combined.toFixed(1)}%`;
        document.getElementById('disclaimerText').textContent =
            data.disclaimer || 'This score is a text and skill similarity indicator only and does not predict hiring success.';

        document.getElementById('totalJobSkillsValue').textContent = String(totalSkills);
        document.getElementById('summaryMatchedCountValue').textContent = String(explicitMatched.length);
        const infSummaryEl = document.getElementById('summaryInferredCountValue');
        if (infSummaryEl) infSummaryEl.textContent = String(inferredCount);
        const missSummaryEl = document.getElementById('summaryMissingCountValue');
        if (missSummaryEl) missSummaryEl.textContent = String(missing.length);

        document.getElementById('scoreSummaryHeading').textContent = getScoreBandLabel(combined);
        document.getElementById('scoreInterpretationText').textContent =
            `For "${displayTitle}", ${explicitMatched.length} of ${totalSkills} unique job description skills were explicitly matched in your resume text`
            + (manualConfirmed.length ? `, ${manualConfirmed.length} manually confirmed` : '')
            + `, ${inferredCount} inferred separately, and TF-IDF cosine similarity measured ${tfidfScore.toFixed(2)}%.`;

        // Section E: Score Breakdown
        document.getElementById('skillMatchValue').textContent = `${skillScore.toFixed(2)}%`;
        document.getElementById('tfidfScoreValue').textContent = `${tfidfScore.toFixed(2)}%`;
        document.getElementById('skillMatchBar').style.width = `${Math.min(100, Math.max(0, skillScore))}%`;
        document.getElementById('tfidfMatchBar').style.width = `${Math.min(100, Math.max(0, tfidfScore))}%`;
        document.getElementById('skillCountRatio').textContent = `${matchedCount} of ${totalSkills} unique job description skills confirmed (${explicitMatched.length} explicit, ${manualConfirmed.length} manual)`;

        document.getElementById('formulaComputedText').textContent =
            `(${skillScore.toFixed(2)} × 0.70) + (${tfidfScore.toFixed(2)} × 0.30) = ${combined.toFixed(2)}%`;
        document.getElementById('formulaExplanationText').textContent = data.scoreFormulaExplanation || '';

        // Section B: Skills
        document.getElementById('matchedBadgeCount').textContent = String(explicitMatched.length);
        const manualBadgeEl = document.getElementById('manuallyConfirmedBadgeCount');
        if (manualBadgeEl) manualBadgeEl.textContent = String(manualConfirmed.length);
        const infBadgeEl = document.getElementById('inferredBadgeCount');
        if (infBadgeEl) infBadgeEl.textContent = String(inferred.length);
        document.getElementById('missingBadgeCount').textContent = String(missing.length);

        renderPillList('matchedSkillsList', explicitMatched, 'skill-pill-matched',
            'No explicit job-description skills were detected in the supplied resume text.');
        renderPillList('manuallyConfirmedSkillsList', manualConfirmed, 'skill-pill-editable',
            'None added manually outside extracted resume text.');
        renderInferredList(inferred);
        renderPillList('missingSkillsList', missing, 'skill-pill-missing',
            'All detected job-description skills were accounted for in the supplied resume text.');

        // Section C: Evidence & Keywords
        renderEvidenceList(data.matchedSkillsWithEvidence || []);
        renderPillList('resumeKeywordsList', data.resumeKeywords || [], 'skill-pill-neutral', 'No keywords extracted.');
        renderPillList('jobKeywordsList', data.jobKeywords || [], 'skill-pill-neutral', 'No keywords extracted.');

        // Section D: Improvement Suggestions
        renderSuggestions(data.improvementSuggestions || []);

        renderCharts(combined, skillScore, tfidfScore, explicitMatched.length, inferred.length, missing.length);
    }

    function getScoreBandLabel(score) {
        if (score >= 75) return 'Strong Skill & Keyword Alignment';
        if (score >= 45) return 'Moderate Skill & Keyword Alignment';
        return 'Low Detected Keyword Alignment';
    }

    function renderPillList(containerId, items, pillClass, emptyText) {
        const el = document.getElementById(containerId);
        if (!el) return;
        if (!items.length) {
            el.innerHTML = `<p class="text-muted small mb-0">${ResumeApp.escapeHtml(emptyText)}</p>`;
            return;
        }
        el.innerHTML = items
            .map(item => `<span class="skill-pill ${pillClass}">${ResumeApp.escapeHtml(item)}</span>`)
            .join('');
    }

    function renderInferredList(inferredItems) {
        const el = document.getElementById('inferredSkillsList');
        if (!el) return;
        if (!inferredItems.length) {
            el.innerHTML = '<p class="text-muted small mb-0">No inferred skills triggered separately from explicit matches.</p>';
            return;
        }
        el.innerHTML = inferredItems.map(item => `
            <div class="p-2 px-3 rounded-3 border bg-light mb-2 small">
                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <span class="fw-bold text-primary">${ResumeApp.escapeHtml(item.skill)}</span>
                    <span class="badge bg-primary-subtle text-primary">
                        Inferred from ${ResumeApp.escapeHtml(item.inferredFrom)} (${ResumeApp.escapeHtml(item.section || 'Resume Text')})
                    </span>
                </div>
                <div class="text-muted mt-1">${ResumeApp.escapeHtml(item.reason || '')}</div>
                <div class="text-dark fst-italic mt-1">"${ResumeApp.escapeHtml(item.evidenceSnippet || '')}"</div>
            </div>
        `).join('');
    }

    function renderEvidenceList(evidenceItems) {
        const container = document.getElementById('evidenceContainer');
        if (!container) return;

        if (!evidenceItems.length) {
            container.innerHTML = '<p class="text-muted small mb-0">No supporting evidence snippets available because no explicit role skills matched.</p>';
            return;
        }

        container.innerHTML = evidenceItems.map(item => {
            const isManual = item.matchType === 'USER_CONFIRMED';
            const typeBadge = isManual
                ? '<span class="badge bg-info-subtle text-info-emphasis">User-Confirmed</span>'
                : '<span class="badge bg-success-subtle text-success">Explicit Match</span>';
            const sectionBadge = item.section
                ? `<span class="badge bg-white text-secondary border">${ResumeApp.escapeHtml(item.section)}</span>`
                : '';
            return `
                <div class="evidence-card">
                    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                        <span class="fw-bold text-dark">${ResumeApp.escapeHtml(item.skill)}</span>
                        <div class="d-flex flex-wrap gap-1">
                            ${typeBadge}
                            ${sectionBadge}
                            <span class="badge bg-white text-secondary border">${ResumeApp.escapeHtml(item.category || 'Skill')}</span>
                        </div>
                    </div>
                    <div class="evidence-quote">${ResumeApp.escapeHtml(item.evidenceSnippet)}</div>
                </div>
            `;
        }).join('');
    }

    function renderSuggestions(suggestions) {
        const list = document.getElementById('suggestionsList');
        if (!list) return;

        if (!suggestions.length) {
            list.innerHTML = '<li class="list-group-item px-0 text-muted small">No additional suggestions generated.</li>';
            return;
        }

        list.innerHTML = suggestions.map(text => `
            <li class="list-group-item px-0 py-3 d-flex align-items-start gap-2">
                <i class="bi bi-check2-circle text-primary mt-1"></i>
                <span class="text-body small">${ResumeApp.escapeHtml(text)}</span>
            </li>
        `).join('');
    }

    function renderCharts(combined, skillScore, tfidfScore, matchedCount, inferredCount, missingCount) {
        if (typeof Chart === 'undefined') return;

        if (gaugeChartInstance) gaugeChartInstance.destroy();
        if (comparisonChartInstance) comparisonChartInstance.destroy();

        const gaugeCtx = document.getElementById('combinedGaugeChart');
        if (gaugeCtx) {
            gaugeChartInstance = new Chart(gaugeCtx, {
                type: 'doughnut',
                data: {
                    labels: ['Overall Match', 'Remaining'],
                    datasets: [{
                        data: [combined, Math.max(0, 100 - combined)],
                        backgroundColor: ['#1d63dc', '#e2e8f0'],
                        borderWidth: 0
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: true,
                    cutout: '76%',
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            callbacks: {
                                label: (ctx) => `${ctx.label}: ${Number(ctx.raw).toFixed(2)}%`
                            }
                        }
                    }
                }
            });
        }

        const compCtx = document.getElementById('skillComparisonChart');
        if (compCtx) {
            comparisonChartInstance = new Chart(compCtx, {
                type: 'bar',
                data: {
                    labels: ['Explicit', 'Inferred', 'Not Detected', 'Skill Match %', 'TF-IDF Sim %'],
                    datasets: [{
                        label: 'Comparison',
                        data: [matchedCount, inferredCount, missingCount, skillScore, tfidfScore],
                        backgroundColor: ['#0f9d58', '#3b82f6', '#d97706', '#1d63dc', '#64748b'],
                        borderRadius: 8
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    scales: {
                        y: {
                            beginAtZero: true
                        }
                    },
                    plugins: {
                        legend: { display: false }
                    }
                }
            });
        }
    }

    async function downloadPdfReport() {
        if (!currentResult) return;
        ResumeApp.showAlert('resultsAlertBox', null, '');
        ResumeApp.setLoading(true, 'Generating downloadable PDF report...');

        try {
            const response = await fetch(ResumeApp.apiUrl('/api/report/download'), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(currentResult)
            });

            if (!response.ok) {
                const errData = await ResumeApp.parseJsonSafe(response);
                ResumeApp.showAlert(
                    'resultsAlertBox',
                    'danger',
                    (errData && errData.message) || ResumeApp.backendUnavailableMessage('Failed to generate PDF report.')
                );
                return;
            }

            const blob = await response.blob();
            const url = window.URL.createObjectURL(blob);
            const anchor = document.createElement('a');
            anchor.href = url;

            const safeName = (currentResult.jobTitle || 'resume-match')
                .toLowerCase()
                .replace(/[^a-z0-9]+/g, '-')
                .replace(/^-|-$/g, '');
            anchor.download = `${safeName || 'resume'}-match-report.pdf`;

            document.body.appendChild(anchor);
            anchor.click();
            anchor.remove();
            window.URL.revokeObjectURL(url);
        } catch (err) {
            ResumeApp.showAlert(
                'resultsAlertBox',
                'danger',
                ResumeApp.backendUnavailableMessage('Error downloading PDF report.')
            );
        } finally {
            ResumeApp.setLoading(false);
        }
    }
})();
