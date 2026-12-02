document.addEventListener('DOMContentLoaded', async function () {
    const route = CafeApp.getRouteInfo();
    const slug = route.tenantSlug || 'cafe-central';

    document.getElementById('linkDashboard').href = route.contextPath + '/r/' + slug + '/dashboard';
    document.getElementById('linkAdmin').href = route.contextPath + '/r/' + slug + '/admin';

    try {
        const data = await CafeApp.fetchJson('/api/hub?slug=' + encodeURIComponent(slug));
        document.title = data.tenant.name + ' - QR Cafe Hub';
        document.getElementById('hubTenantName').textContent = data.tenant.name;
        document.getElementById('hubBaseUrl').textContent = data.baseUrl;

        const grid = document.getElementById('hubTablesGrid');
        grid.innerHTML = '';

        data.tables.forEach(tbl => {
            const qrDataUrl = data.tableQrMap[tbl.id];
            const menuLink = route.contextPath + '/r/' + data.tenant.slug + '/table?token=' + encodeURIComponent(tbl.qrCodeToken);

            const card = document.createElement('div');
            card.className = 'qr-card';
            card.innerHTML = `
                <div class="qr-card-head">
                    <span class="pill-dark">${CafeApp.escapeHtml(tbl.tableNumber)}</span>
                    <span style="font-size:0.75rem; color:var(--slate-500);">${tbl.seatingCapacity} Seats</span>
                </div>
                <div class="qr-box">
                    <img src="${qrDataUrl}" alt="QR Code for ${CafeApp.escapeHtml(tbl.tableNumber)}">
                </div>
                <a href="${menuLink}" class="btn btn-emerald btn-full">
                    <i class="fa-solid fa-utensils"></i>
                    <span>Simulate Scan (${CafeApp.escapeHtml(tbl.tableNumber)})</span>
                </a>
            `;
            grid.appendChild(card);
        });
    } catch (err) {
        const banner = document.getElementById('dbErrorBanner');
        banner.classList.remove('hidden');
        banner.textContent = 'Unable to load Cafe Hub from MySQL: ' + err.message;
        document.getElementById('hubTablesGrid').innerHTML = '';
    }
});
