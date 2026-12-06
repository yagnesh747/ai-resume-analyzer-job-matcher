/**
 * Runtime API configuration.
 * Overwritten at build time on Vercel from BACKEND_API_URL when deployed separately from Spring Boot.
 */
window.RESUME_AI_CONFIG = window.RESUME_AI_CONFIG || {
    apiBaseUrl: ''
};
