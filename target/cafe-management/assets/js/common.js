/**
 * Common JavaScript Utilities for Cafe Management System
 * Resolves Tomcat context paths cleanly across /r/{slug}/{page} and root routes.
 */
(function (global) {
    function getContextPath() {
        const path = window.location.pathname;
        const rIdx = path.indexOf('/r/');
        if (rIdx !== -1) {
            return path.substring(0, rIdx);
        }
        return path.replace(/\/(index\.html|customer-order\.html|customer-bill\.html|manager-dashboard\.html|manager-admin\.html|error\.html)?$/, '');
    }

    function getRouteInfo() {
        const path = window.location.pathname;
        const params = new URLSearchParams(window.location.search);
        let tenantSlug = params.get('slug') || 'cafe-central';

        const rIdx = path.indexOf('/r/');
        if (rIdx !== -1) {
            const remainder = path.substring(rIdx + 3);
            const parts = remainder.split('/').filter(Boolean);
            if (parts.length > 0) {
                tenantSlug = decodeURIComponent(parts[0]);
            }
        }

        return {
            contextPath: getContextPath(),
            tenantSlug: tenantSlug,
            token: params.get('token') || '',
            errorMsg: params.get('msg') || ''
        };
    }

    function apiUrl(endpoint) {
        const ctx = getContextPath();
        return ctx + endpoint;
    }

    async function fetchJson(endpoint, options) {
        const resp = await fetch(apiUrl(endpoint), options);
        const text = await resp.text();
        let data = {};
        try {
            data = text ? JSON.parse(text) : {};
        } catch (e) {
            data = { error: text || 'Invalid JSON response' };
        }
        if (!resp.ok) {
            const err = new Error(data.error || ('Request failed with status ' + resp.status));
            err.status = resp.status;
            err.data = data;
            throw err;
        }
        return data;
    }

    function formatMoney(currency, amount) {
        const num = Number(amount || 0);
        return (currency || '$') + num.toFixed(2);
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    global.CafeApp = {
        getContextPath,
        getRouteInfo,
        apiUrl,
        fetchJson,
        formatMoney,
        escapeHtml
    };
})(window);
