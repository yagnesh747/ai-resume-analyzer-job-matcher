/**
 * Shared frontend utilities and API URL resolution for ResumeAI.
 */
(function () {
    window.ResumeApp = {
        getApiBaseUrl() {
            const raw = window.RESUME_AI_CONFIG && window.RESUME_AI_CONFIG.apiBaseUrl;
            return typeof raw === 'string' ? raw.trim().replace(/\/+$/, '') : '';
        },

        apiUrl(path) {
            const normalizedPath = path.startsWith('/') ? path : `/${path}`;
            const base = this.getApiBaseUrl();
            return base ? `${base}${normalizedPath}` : normalizedPath;
        },

        isStaticWithoutBackend() {
            const host = window.location.hostname;
            const isLocal = host === 'localhost' || host === '127.0.0.1';
            return !this.getApiBaseUrl() && !isLocal;
        },

        backendUnavailableMessage(fallback) {
            if (this.isStaticWithoutBackend()) {
                return 'Spring Boot backend API URL (BACKEND_API_URL) is not configured for this Vercel deployment. Deploy the Java backend using the included Dockerfile and set BACKEND_API_URL in Vercel Environment Variables.';
            }
            return fallback || 'Unable to communicate with the Spring Boot backend server.';
        },

        async parseJsonSafe(response) {
            const contentType = response.headers.get('content-type') || '';
            if (contentType.includes('application/json')) {
                return await response.json();
            }
            const rawText = await response.text();
            try {
                return JSON.parse(rawText);
            } catch {
                return null;
            }
        },

        escapeHtml(str) {
            if (str === null || str === undefined) return '';
            return String(str)
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#39;');
        },

        formatBytes(bytes) {
            if (!bytes || bytes <= 0) return '0 B';
            const units = ['B', 'KB', 'MB'];
            let i = 0;
            let value = bytes;
            while (value >= 1024 && i < units.length - 1) {
                value /= 1024;
                i++;
            }
            return `${value.toFixed(i === 0 ? 0 : 2)} ${units[i]}`;
        },

        setLoading(visible, message) {
            const overlay = document.getElementById('loadingOverlay');
            const label = document.getElementById('loadingMessage');
            if (!overlay) return;
            if (label && message) {
                label.textContent = message;
            }
            const isActive = Boolean(visible);
            overlay.classList.toggle('active', isActive);
            overlay.setAttribute('aria-busy', isActive ? 'true' : 'false');
        },

        showAlert(containerId, type, message) {
            const container = document.getElementById(containerId);
            if (!container) return;
            if (!message) {
                container.innerHTML = '';
                return;
            }
            const iconMap = {
                danger: 'bi-exclamation-triangle-fill',
                warning: 'bi-exclamation-circle-fill',
                success: 'bi-check-circle-fill',
                info: 'bi-info-circle-fill'
            };
            const icon = iconMap[type] || 'bi-info-circle-fill';
            container.innerHTML = `
                <div class="alert alert-${type} d-flex align-items-start gap-2 mb-0 rounded-3" role="alert">
                    <i class="bi ${icon} mt-1"></i>
                    <div class="small">${this.escapeHtml(message)}</div>
                </div>
            `;
        }
    };
})();
