/**
 * Shared frontend utilities for ResumeAI.
 */
(function () {
    window.ResumeApp = {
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
