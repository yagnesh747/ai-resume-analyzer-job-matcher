import fs from 'node:fs';
import path from 'node:path';

const ROOT = process.cwd();
const TEMPLATES_DIR = path.join(ROOT, 'src', 'main', 'resources', 'templates');
const STATIC_DIR = path.join(ROOT, 'src', 'main', 'resources', 'static');
const DIST_DIR = path.join(ROOT, 'dist');
const LAYOUT_PATH = path.join(TEMPLATES_DIR, 'fragments', 'layout.html');

function extractFragment(layoutHtml, startMarker, endMarker) {
    const startIdx = layoutHtml.indexOf(startMarker);
    if (startIdx === -1) {
        throw new Error(`Unable to locate fragment start marker: ${startMarker}`);
    }
    const endIdx = layoutHtml.indexOf(endMarker, startIdx);
    if (endIdx === -1 || endIdx <= startIdx) {
        throw new Error(`Unable to locate fragment between ${startMarker} and ${endMarker}`);
    }
    return layoutHtml.slice(startIdx, endIdx + endMarker.length);
}

function escapeHtml(text) {
    return String(text)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;');
}

function normalizeStaticUrls(html) {
    return html
        .replace(/th:href="@\{\/analyze\(draft='1'\)\}"/g, 'href="/analyze?draft=1"')
        .replace(/th:href="@\{([^}]+)\}"/g, 'href="$1"')
        .replace(/th:src="@\{([^}]+)\}"/g, 'src="$1"');
}

function renderHeadFragment(headRaw, pageTitle) {
    const cleaned = normalizeStaticUrls(headRaw)
        .replace(/\s+th:fragment="head\(pageTitle\)"/, '')
        .replace(
            /<title\s+th:text="[^"]*">[^<]*<\/title>/,
            `<title>${escapeHtml(pageTitle)} | ResumeAI - AI Resume Analyzer &amp; Job Matcher</title>`
        );
    return cleaned;
}

function renderNavbarFragment(navbarRaw, activePage) {
    let rendered = normalizeStaticUrls(navbarRaw)
        .replace(/\s+th:fragment="navbar\(activePage\)"/, '');

    rendered = rendered.replace(
        /(\s+class="[^"]*")\s*\n?\s*th:classappend="\$\{activePage\s*==\s*'([^']+)'\}\s*\?\s*' active'\s*:\s*''"/g,
        (_, classAttr, targetPage) => {
            if (targetPage === activePage) {
                return classAttr.slice(0, -1) + ' active"';
            }
            return classAttr;
        }
    );
    return rendered;
}

function renderFooterFragment(footerRaw) {
    return normalizeStaticUrls(footerRaw)
        .replace(/\s+th:fragment="footer"/, '');
}

function renderScriptsFragment(scriptsRaw) {
    return normalizeStaticUrls(scriptsRaw)
        .replace(/\s+th:fragment="scripts"/, '');
}

function sanitizeBackendBaseUrl(rawValue) {
    const trimmed = (rawValue || '').trim().replace(/\/+$/, '');
    if (!trimmed) {
        return '';
    }
    let parsed;
    try {
        parsed = new URL(trimmed);
    } catch {
        throw new Error(`Invalid BACKEND_API_URL: "${trimmed}". Must be a valid http:// or https:// origin.`);
    }
    if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
        throw new Error(`Unsupported protocol in BACKEND_API_URL: "${parsed.protocol}". Use http:// or https://.`);
    }
    return parsed.origin + parsed.pathname.replace(/\/+$/, '');
}

function buildStaticSite() {
    const layoutHtml = fs.readFileSync(LAYOUT_PATH, 'utf8');

    const headRaw = extractFragment(layoutHtml, '<head th:fragment="head(pageTitle)">', '</head>');
    const navbarFullEnd = layoutHtml.indexOf('<footer th:fragment="footer"');
    const navbarFullRaw = layoutHtml
        .slice(layoutHtml.indexOf('<div th:fragment="navbar(activePage)">'), navbarFullEnd)
        .trim();
    const footerRaw = extractFragment(layoutHtml, '<footer th:fragment="footer"', '</footer>');
    const scriptsRaw = extractFragment(layoutHtml, '<div th:fragment="scripts">', '</div>');

    fs.rmSync(DIST_DIR, { recursive: true, force: true });
    fs.mkdirSync(DIST_DIR, { recursive: true });
    fs.cpSync(STATIC_DIR, DIST_DIR, { recursive: true });

    const pageFiles = fs.readdirSync(TEMPLATES_DIR).filter((file) => file.endsWith('.html'));
    for (const pageFile of pageFiles) {
        let html = fs.readFileSync(path.join(TEMPLATES_DIR, pageFile), 'utf8');

        html = html.replace(/<html\s+xmlns:th="http:\/\/www\.thymeleaf\.org">/, '<html lang="en">');
        html = html.replace(
            /<head\s+th:replace="~\{fragments\/layout\s*::\s*head\('([^']+)'\)\}"><\/head>/,
            (_, pageTitle) => renderHeadFragment(headRaw, pageTitle)
        );
        html = html.replace(
            /<div\s+th:replace="~\{fragments\/layout\s*::\s*navbar\('([^']+)'\)\}"><\/div>/,
            (_, activePage) => renderNavbarFragment(navbarFullRaw, activePage)
        );
        html = html.replace(
            /<footer\s+th:replace="~\{fragments\/layout\s*::\s*footer\}"><\/footer>/,
            renderFooterFragment(footerRaw)
        );
        html = html.replace(
            /<div\s+th:replace="~\{fragments\/layout\s*::\s*scripts\}"><\/div>/,
            renderScriptsFragment(scriptsRaw)
        );
        html = normalizeStaticUrls(html);

        if (/\bth:[a-zA-Z-]+=/.test(html)) {
            throw new Error(`Unresolved Thymeleaf attribute found in built page ${pageFile}`);
        }

        fs.writeFileSync(path.join(DIST_DIR, pageFile), html, 'utf8');
    }

    const rawApiUrl =
        process.env.BACKEND_API_URL ||
        process.env.API_BASE_URL ||
        process.env.VITE_API_BASE_URL ||
        process.env.NEXT_PUBLIC_API_URL ||
        '';
    const apiBaseUrl = sanitizeBackendBaseUrl(rawApiUrl);
    const envJsContent =
        `// Auto-generated during static frontend build\n` +
        `window.RESUME_AI_CONFIG = { apiBaseUrl: ${JSON.stringify(apiBaseUrl)} };\n`;
    fs.writeFileSync(path.join(DIST_DIR, 'js', 'env.js'), envJsContent, 'utf8');

    console.log(
        `Built ${pageFiles.length} static HTML pages and assets to dist/ (BACKEND_API_URL=${apiBaseUrl || 'same-origin'})`
    );
}

buildStaticSite();
