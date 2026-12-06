/**
 * Handles Resume Upload (with progress bar & file removal), Manual Text Input,
 * Extracted Text & Skill Review, Job Description validation, and Match Analysis.
 * Works seamlessly on both Home (/) and Resume Checker (/analyze).
 */
(function () {
    const MAX_FILE_SIZE = 5 * 1024 * 1024;
    let reviewedSkills = [];
    let skillsManuallyEdited = false;
    let lastExtractedTextSnapshot = '';
    let uploadedFileMeta = null;

    document.addEventListener('DOMContentLoaded', () => {
        const dropzone = document.getElementById('dropzone');
        const browseFilesBtn = document.getElementById('browseFilesBtn');
        const fileInput = document.getElementById('resumeFileInput');
        const showPasteModeBtn = document.getElementById('showPasteModeBtn');
        const showUploadModeBtn = document.getElementById('showUploadModeBtn');
        const processManualBtn = document.getElementById('processManualTextBtn');
        const removeFileBtn = document.getElementById('removeFileBtn');

        // Checker-specific elements (present on /analyze)
        const step2Card = document.getElementById('step2Card');
        const step3Card = document.getElementById('step3Card');
        const extractedReviewArea = document.getElementById('extractedTextReview');
        const rescanSkillsBtn = document.getElementById('rescanSkillsBtn');
        const addSkillBtn = document.getElementById('addCustomSkillBtn');
        const addSkillInput = document.getElementById('addCustomSkillInput');
        const continueToJobBtn = document.getElementById('continueToJobBtn');
        const validateJobBtn = document.getElementById('validateJobBtn');
        const analyzeBtn = document.getElementById('analyzeResumeBtn');
        const sampleBtns = document.querySelectorAll('.sample-btn');

        const isCheckerPage = Boolean(step2Card);

        // Restore draft ONLY when explicitly navigating from Home via Continue (?draft=1)
        if (isCheckerPage) {
            const params = new URLSearchParams(window.location.search);
            const draftRaw = params.get('draft') === '1' ? sessionStorage.getItem('resumeDraft') : null;
            if (draftRaw) {
                try {
                    const draft = JSON.parse(draftRaw);
                    uploadedFileMeta = {
                        filename: draft.filename || 'Uploaded file',
                        fileSizeBytes: draft.fileSizeBytes || 0
                    };
                    showSelectedFile(uploadedFileMeta.filename, uploadedFileMeta.fileSizeBytes);
                    applyExtractedResume(draft);
                    revealStep2();
                    ResumeApp.showAlert('resumeAlertBox', 'success', draft.message || 'Resume loaded for review.');
                } catch (ignored) {
                    sessionStorage.removeItem('resumeDraft');
                    uploadedFileMeta = null;
                }
            } else {
                sessionStorage.removeItem('resumeDraft');
            }
        }

        // Upload / Paste toggle
        if (showPasteModeBtn && showUploadModeBtn) {
            const uploadModeEl = document.getElementById('homeUploadMode') || document.getElementById('checkerUploadMode');
            const pasteModeEl = document.getElementById('homePasteMode') || document.getElementById('checkerPasteMode');

            showPasteModeBtn.addEventListener('click', () => {
                if (uploadModeEl) uploadModeEl.classList.add('d-none');
                if (pasteModeEl) pasteModeEl.classList.remove('d-none');
            });

            showUploadModeBtn.addEventListener('click', () => {
                if (pasteModeEl) pasteModeEl.classList.add('d-none');
                if (uploadModeEl) uploadModeEl.classList.remove('d-none');
            });
        }

        // Drag-and-drop & Browse Files
        if (dropzone && fileInput) {
            dropzone.addEventListener('click', (e) => {
                if (e.target !== browseFilesBtn && !browseFilesBtn?.contains(e.target)) {
                    fileInput.click();
                }
            });

            dropzone.addEventListener('keydown', (e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    fileInput.click();
                }
            });

            if (browseFilesBtn) {
                browseFilesBtn.addEventListener('click', (e) => {
                    e.stopPropagation();
                    fileInput.click();
                });
            }

            dropzone.addEventListener('dragover', (e) => {
                e.preventDefault();
                dropzone.classList.add('dragover');
            });

            dropzone.addEventListener('dragleave', () => {
                dropzone.classList.remove('dragover');
            });

            dropzone.addEventListener('drop', (e) => {
                e.preventDefault();
                dropzone.classList.remove('dragover');
                if (e.dataTransfer.files && e.dataTransfer.files.length > 0) {
                    handleFileUpload(e.dataTransfer.files[0], isCheckerPage);
                }
            });

            fileInput.addEventListener('change', () => {
                if (fileInput.files && fileInput.files.length > 0) {
                    handleFileUpload(fileInput.files[0], isCheckerPage);
                }
            });
        }

        // Remove uploaded file
        if (removeFileBtn) {
            removeFileBtn.addEventListener('click', () => {
                if (fileInput) fileInput.value = '';
                sessionStorage.removeItem('resumeDraft');
                sessionStorage.removeItem('resumeMatchResult');
                reviewedSkills = [];
                skillsManuallyEdited = false;
                lastExtractedTextSnapshot = '';
                uploadedFileMeta = null;

                const manualBox = document.getElementById('manualResumeInput');
                if (manualBox) manualBox.value = '';

                document.getElementById('selectedFileCard')?.classList.add('d-none');
                document.getElementById('homeContinueBtn')?.classList.add('d-none');
                hideProgress();
                ResumeApp.showAlert('resumeAlertBox', null, '');

                if (extractedReviewArea) {
                    extractedReviewArea.value = '';
                    updateReviewStats();
                }
                if (step2Card) step2Card.classList.add('d-none');
                if (step3Card) step3Card.classList.add('d-none');
                setActiveStep(1);
            });
        }

        // Process manual pasted text
        if (processManualBtn) {
            processManualBtn.addEventListener('click', async () => {
                uploadedFileMeta = null;
                const rawText = document.getElementById('manualResumeInput').value;
                await analyzeResumeText(rawText, 'resumeAlertBox', isCheckerPage, false);
            });
        }

        // Re-detect skills after text edits (preserve original uploaded filename if present)
        if (rescanSkillsBtn && extractedReviewArea) {
            rescanSkillsBtn.addEventListener('click', async () => {
                await analyzeResumeText(extractedReviewArea.value, 'globalAnalyzeAlert', true, true);
            });
        }

        // Add / Remove skills in Step 2
        if (addSkillBtn && addSkillInput) {
            const addHandler = () => {
                const value = addSkillInput.value.trim();
                if (!value) return;
                const exists = reviewedSkills.some(s => s.toLowerCase() === value.toLowerCase());
                if (!exists) {
                    reviewedSkills.push(value);
                    skillsManuallyEdited = true;
                    renderReviewedSkills();
                }
                addSkillInput.value = '';
            };
            addSkillBtn.addEventListener('click', addHandler);
            addSkillInput.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') {
                    e.preventDefault();
                    addHandler();
                }
            });
        }

        if (extractedReviewArea) {
            extractedReviewArea.addEventListener('input', updateReviewStats);
        }

        // Step 2 Continue button -> reveals Step 3 Job Description
        if (continueToJobBtn) {
            continueToJobBtn.addEventListener('click', async () => {
                ResumeApp.showAlert('globalAnalyzeAlert', null, '');
                const text = extractedReviewArea ? extractedReviewArea.value.trim() : '';
                if (!text) {
                    ResumeApp.showAlert('globalAnalyzeAlert', 'warning',
                        'Extracted resume text cannot be empty. Please upload a resume or paste your text.');
                    return;
                }
                if (!skillsManuallyEdited && text !== lastExtractedTextSnapshot) {
                    await analyzeResumeText(text, 'globalAnalyzeAlert', true, true);
                } else if (skillsManuallyEdited && text !== lastExtractedTextSnapshot) {
                    ResumeApp.showAlert('globalAnalyzeAlert', 'info',
                        'Your manually confirmed skill selection is active. Click "Re-detect Skills" if you want to refresh skills from your edited text.');
                }
                revealStep3();
                step3Card?.scrollIntoView({ behavior: 'smooth', block: 'start' });
            });
        }

        if (validateJobBtn) {
            validateJobBtn.addEventListener('click', validateJobDescription);
        }

        if (analyzeBtn) {
            analyzeBtn.addEventListener('click', runFullAnalysis);
        }

        sampleBtns.forEach(btn => {
            btn.addEventListener('click', () => loadSampleProfile(btn.dataset.role));
        });
    });

    function handleFileUpload(file, isCheckerPage) {
        ResumeApp.showAlert('resumeAlertBox', null, '');
        ResumeApp.showAlert('globalAnalyzeAlert', null, '');

        const nameLower = file.name.toLowerCase();
        if (!nameLower.endsWith('.pdf') && !nameLower.endsWith('.docx')) {
            ResumeApp.showAlert('resumeAlertBox', 'danger',
                'Unsupported file format. Please upload a PDF (.pdf) or Word (.docx) file.');
            return;
        }

        if (file.size === 0) {
            ResumeApp.showAlert('resumeAlertBox', 'danger', 'The selected file is empty.');
            return;
        }

        if (file.size > MAX_FILE_SIZE) {
            ResumeApp.showAlert('resumeAlertBox', 'danger',
                `File size (${ResumeApp.formatBytes(file.size)}) exceeds the 5 MB limit.`);
            return;
        }

        sessionStorage.removeItem('resumeMatchResult');
        const manualBox = document.getElementById('manualResumeInput');
        if (manualBox) manualBox.value = '';

        showSelectedFile(file.name, file.size);
        showProgress(15);

        const formData = new FormData();
        formData.append('file', file);

        const xhr = new XMLHttpRequest();
        xhr.open('POST', ResumeApp.apiUrl('/api/resume/upload'), true);

        xhr.upload.onprogress = (event) => {
            if (event.lengthComputable) {
                const pct = Math.min(85, Math.round((event.loaded / event.total) * 85));
                showProgress(pct);
            }
        };

        xhr.onload = () => {
            showProgress(100);
            setTimeout(hideProgress, 350);
            const fileInput = document.getElementById('resumeFileInput');
            if (fileInput) fileInput.value = '';

            let data = null;
            try {
                data = JSON.parse(xhr.responseText);
            } catch (ignored) {
                document.getElementById('homeContinueBtn')?.classList.add('d-none');
                ResumeApp.showAlert(
                    'resumeAlertBox',
                    'danger',
                    ResumeApp.backendUnavailableMessage('Unexpected non-JSON response from backend server.')
                );
                return;
            }

            if (xhr.status < 200 || xhr.status >= 300) {
                document.getElementById('homeContinueBtn')?.classList.add('d-none');
                ResumeApp.showAlert('resumeAlertBox', 'danger', (data && data.message) || 'Failed to extract resume text.');
                return;
            }

            uploadedFileMeta = {
                filename: data.filename || file.name,
                fileSizeBytes: data.fileSizeBytes || file.size
            };
            sessionStorage.setItem('resumeDraft', JSON.stringify(data));
            ResumeApp.showAlert('resumeAlertBox', 'success', data.message || 'Resume extracted successfully.');

            if (isCheckerPage) {
                applyExtractedResume(data);
                revealStep2();
            } else {
                document.getElementById('homeContinueBtn')?.classList.remove('d-none');
            }
        };

        xhr.onerror = () => {
            hideProgress();
            const fileInput = document.getElementById('resumeFileInput');
            if (fileInput) fileInput.value = '';
            ResumeApp.showAlert(
                'resumeAlertBox',
                'danger',
                ResumeApp.backendUnavailableMessage('Network or server error while uploading resume.')
            );
        };

        xhr.send(formData);
    }

    async function analyzeResumeText(text, alertTargetId, isCheckerPage, preserveUploadedMeta = false) {
        ResumeApp.showAlert(alertTargetId, null, '');
        if (!text || !text.trim()) {
            ResumeApp.showAlert(alertTargetId, 'warning', 'Please enter your resume text before continuing.');
            return;
        }

        ResumeApp.setLoading(true, 'Extracting text and detecting technical skills...');
        try {
            const response = await fetch(ResumeApp.apiUrl('/api/resume/analyze-text'), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ text })
            });
            const data = await ResumeApp.parseJsonSafe(response);
            if (!response.ok || !data) {
                ResumeApp.showAlert(
                    alertTargetId,
                    'danger',
                    (data && data.message) || ResumeApp.backendUnavailableMessage('Unable to process resume text.')
                );
                return;
            }

            if (preserveUploadedMeta && uploadedFileMeta && uploadedFileMeta.filename) {
                data.filename = uploadedFileMeta.filename;
                data.fileSizeBytes = uploadedFileMeta.fileSizeBytes || data.fileSizeBytes;
            } else {
                data.filename = 'pasted-resume.txt';
                uploadedFileMeta = null;
            }
            sessionStorage.removeItem('resumeMatchResult');
            sessionStorage.setItem('resumeDraft', JSON.stringify(data));

            if (isCheckerPage) {
                showSelectedFile(
                    uploadedFileMeta ? uploadedFileMeta.filename : 'Manual Text Input',
                    data.fileSizeBytes
                );
                applyExtractedResume(data);
                revealStep2();
                ResumeApp.showAlert(alertTargetId, 'success',
                    `Detected ${data.detectedSkills.length} technical skill(s) across ${data.wordCount} words.`);
            } else {
                window.location.href = '/analyze?draft=1';
            }
        } catch (err) {
            ResumeApp.showAlert(
                alertTargetId,
                'danger',
                ResumeApp.backendUnavailableMessage('Error communicating with the backend processor.')
            );
        } finally {
            ResumeApp.setLoading(false);
        }
    }

    async function validateJobDescription() {
        ResumeApp.showAlert('jobValidationBox', null, '');
        const jobTitle = document.getElementById('jobTitleInput').value.trim();
        const jobDescription = document.getElementById('jobDescriptionInput').value.trim();

        if (!jobTitle) {
            ResumeApp.showAlert('jobValidationBox', 'warning', 'Please enter a Job Title.');
            return false;
        }
        if (!jobDescription) {
            ResumeApp.showAlert('jobValidationBox', 'warning', 'Please enter the Job Description.');
            return false;
        }

        try {
            const response = await fetch(ResumeApp.apiUrl('/api/job/validate'), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ jobTitle, jobDescription })
            });
            const data = await ResumeApp.parseJsonSafe(response);
            if (!response.ok || !data) {
                ResumeApp.showAlert(
                    'jobValidationBox',
                    'danger',
                    (data && data.message) || ResumeApp.backendUnavailableMessage('Job description validation failed.')
                );
                document.getElementById('jobSkillsPreview')?.classList.add('d-none');
                return false;
            }
            ResumeApp.showAlert('jobValidationBox', 'success', data.message);
            renderJobSkillsPreview(data.identifiedSkills || []);
            return true;
        } catch (err) {
            ResumeApp.showAlert('jobValidationBox', 'danger', 'Unable to validate job description.');
            return false;
        }
    }

    async function loadSampleProfile(role) {
        ResumeApp.setLoading(true, 'Loading synthetic sample resume and job description...');
        try {
            const response = await fetch(ResumeApp.apiUrl(`/api/samples/${encodeURIComponent(role)}`));
            const sample = await ResumeApp.parseJsonSafe(response);
            if (!response.ok || !sample) {
                ResumeApp.showAlert(
                    'globalAnalyzeAlert',
                    'danger',
                    (sample && sample.message) || ResumeApp.backendUnavailableMessage('Unable to load sample.')
                );
                return;
            }

            uploadedFileMeta = {
                filename: `sample-${role}-resume.txt`,
                fileSizeBytes: (sample.resumeText || '').length
            };
            showSelectedFile(uploadedFileMeta.filename, uploadedFileMeta.fileSizeBytes);
            document.getElementById('manualResumeInput').value = sample.resumeText || '';
            document.getElementById('jobTitleInput').value = sample.jobTitle || '';
            document.getElementById('jobDescriptionInput').value = sample.jobDescription || '';

            await analyzeResumeText(sample.resumeText, 'resumeAlertBox', true, true);
            revealStep3();
            await validateJobDescription();
        } catch (err) {
            ResumeApp.showAlert('globalAnalyzeAlert', 'danger', 'Failed to load sample profile.');
        } finally {
            ResumeApp.setLoading(false);
        }
    }

    async function runFullAnalysis() {
        ResumeApp.showAlert('globalAnalyzeAlert', null, '');
        ResumeApp.showAlert('jobValidationBox', null, '');

        const jobTitle = document.getElementById('jobTitleInput').value.trim();
        const jobDescription = document.getElementById('jobDescriptionInput').value.trim();
        let resumeText = document.getElementById('extractedTextReview').value.trim();
        if (!resumeText) {
            resumeText = document.getElementById('manualResumeInput').value.trim();
        }

        if (!resumeText) {
            ResumeApp.showAlert('globalAnalyzeAlert', 'warning',
                'Please upload a PDF/DOCX resume or paste your resume text first.');
            return;
        }
        if (!jobTitle) {
            ResumeApp.showAlert('jobValidationBox', 'warning', 'Please enter a target Job Title.');
            return;
        }
        if (!jobDescription) {
            ResumeApp.showAlert('jobValidationBox', 'warning', 'Please enter a target Job Description.');
            return;
        }

        const payload = {
            jobTitle,
            jobDescription,
            resumeText,
            customResumeSkills: skillsManuallyEdited ? reviewedSkills : null,
            customJobSkills: null
        };

        ResumeApp.setLoading(true, 'Computing Skill Match & TF-IDF Cosine Similarity...');
        try {
            const response = await fetch(ResumeApp.apiUrl('/api/matching/analyze'), {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
            const data = await ResumeApp.parseJsonSafe(response);
            if (!response.ok || !data) {
                ResumeApp.showAlert(
                    'jobValidationBox',
                    'danger',
                    (data && data.message) || ResumeApp.backendUnavailableMessage('Analysis failed.')
                );
                return;
            }
            sessionStorage.setItem('resumeMatchResult', JSON.stringify(data));
            window.location.href = '/results';
        } catch (err) {
            ResumeApp.showAlert(
                'globalAnalyzeAlert',
                'danger',
                ResumeApp.backendUnavailableMessage('Server error while running analysis.')
            );
        } finally {
            ResumeApp.setLoading(false);
        }
    }

    function applyExtractedResume(data) {
        const reviewArea = document.getElementById('extractedTextReview');
        if (reviewArea) {
            reviewArea.value = data.extractedText || '';
            lastExtractedTextSnapshot = reviewArea.value.trim();
            updateReviewStats();
        }
        reviewedSkills = Array.isArray(data.detectedSkills) ? [...data.detectedSkills] : [];
        skillsManuallyEdited = false;
        renderReviewedSkills();
    }

    function showSelectedFile(filename, sizeBytes) {
        const card = document.getElementById('selectedFileCard');
        const nameEl = document.getElementById('selectedFileName');
        const sizeEl = document.getElementById('selectedFileSize');
        if (!card) return;
        card.classList.remove('d-none');
        if (nameEl) nameEl.textContent = filename || 'Uploaded file';
        if (sizeEl) sizeEl.textContent = ResumeApp.formatBytes(sizeBytes);
    }

    function showProgress(percent) {
        const wrapper = document.getElementById('uploadProgressWrapper');
        const bar = document.getElementById('uploadProgressBar');
        const label = document.getElementById('uploadProgressPct');
        if (!wrapper || !bar || !label) return;
        wrapper.classList.remove('d-none');
        bar.style.width = `${percent}%`;
        label.textContent = `${percent}%`;
    }

    function hideProgress() {
        document.getElementById('uploadProgressWrapper')?.classList.add('d-none');
    }

    function revealStep2() {
        document.getElementById('step2Card')?.classList.remove('d-none');
        setActiveStep(2);
    }

    function revealStep3() {
        document.getElementById('step3Card')?.classList.remove('d-none');
        setActiveStep(3);
    }

    function setActiveStep(stepNum) {
        const b1 = document.getElementById('stepBadge1');
        const b2 = document.getElementById('stepBadge2');
        const b3 = document.getElementById('stepBadge3');
        if (!b1 || !b2 || !b3) return;

        [b1, b2, b3].forEach(el => el.classList.remove('active', 'completed'));

        if (stepNum === 1) {
            b1.classList.add('active');
        } else if (stepNum === 2) {
            b1.classList.add('completed');
            b2.classList.add('active');
        } else {
            b1.classList.add('completed');
            b2.classList.add('completed');
            b3.classList.add('active');
        }
    }

    function updateReviewStats() {
        const area = document.getElementById('extractedTextReview');
        const stats = document.getElementById('reviewTextStats');
        if (!area || !stats) return;
        const text = area.value.trim();
        const words = text ? text.split(/\s+/).length : 0;
        stats.textContent = `(${words} words, ${text.length} chars)`;
    }

    function renderReviewedSkills() {
        const container = document.getElementById('reviewedSkillsContainer');
        if (!container) return;

        if (!reviewedSkills.length) {
            container.innerHTML = '<span class="text-muted small">No technical skills detected yet. You can add skills below.</span>';
            return;
        }

        container.innerHTML = reviewedSkills.map((skill, idx) => `
            <span class="skill-pill skill-pill-editable">
                <span>${ResumeApp.escapeHtml(skill)}</span>
                <button type="button" class="skill-pill-remove" data-index="${idx}" title="Remove skill">&times;</button>
            </span>
        `).join('');

        container.querySelectorAll('.skill-pill-remove').forEach(btn => {
            btn.addEventListener('click', () => {
                const index = Number(btn.dataset.index);
                reviewedSkills.splice(index, 1);
                skillsManuallyEdited = true;
                renderReviewedSkills();
            });
        });
    }

    function renderJobSkillsPreview(skills) {
        const wrapper = document.getElementById('jobSkillsPreview');
        const container = document.getElementById('jobSkillsContainer');
        if (!wrapper || !container) return;

        if (!skills.length) {
            wrapper.classList.add('d-none');
            return;
        }
        wrapper.classList.remove('d-none');
        container.innerHTML = skills
            .map(s => `<span class="skill-pill skill-pill-neutral">${ResumeApp.escapeHtml(s)}</span>`)
            .join('');
    }
})();
