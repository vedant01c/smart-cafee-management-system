let tenantSlug = 'cafe-central';
let contextPath = '';

document.addEventListener('DOMContentLoaded', async function () {
    const route = CafeApp.getRouteInfo();
    tenantSlug = route.tenantSlug || 'cafe-central';
    contextPath = route.contextPath;

    document.getElementById('backToDashboard').href = contextPath + '/r/' + tenantSlug + '/dashboard';
    await loadAdminData();
});

async function loadAdminData() {
    try {
        const data = await CafeApp.fetchJson('/api/admin?slug=' + encodeURIComponent(tenantSlug));
        const tenant = data.tenant;
        const currency = tenant.currency || '$';

        document.title = tenant.name + ' - Dynamic Admin Management';
        document.getElementById('adminTenantName').textContent = tenant.name;

        const catSelect = document.getElementById('dishCategory');
        catSelect.innerHTML = '';
        (data.categories || []).forEach(cat => {
            const opt = document.createElement('option');
            opt.value = cat.id;
            opt.textContent = cat.name;
            catSelect.appendChild(opt);
        });

        const menuBody = document.getElementById('adminMenuBody');
        menuBody.innerHTML = '';
        (data.items || []).forEach(item => {
            const dietClass = item.dietaryType === 'NON_VEG' ? 'badge-NON_VEG' : 'badge-VEG';
            const availHtml = item.isAvailable
                ? '<span style="color:var(--emerald-400); font-weight:600;"><i class="fa-solid fa-circle-check"></i> Available</span>'
                : '<span style="color:var(--slate-500); font-style:italic;"><i class="fa-solid fa-circle-xmark"></i> Out of Stock</span>';

            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>
                    <div class="dish-cell">
                        <img src="${CafeApp.escapeHtml(item.imageUrl)}" alt="${CafeApp.escapeHtml(item.name)}" class="dish-thumb-sm">
                        <div>
                            <p style="font-size:0.875rem; font-weight:700; color:#fff;">${CafeApp.escapeHtml(item.name)}</p>
                            <p style="font-size:0.7rem; color:var(--slate-400);">${CafeApp.escapeHtml(item.description)}</p>
                        </div>
                    </div>
                </td>
                <td>${CafeApp.escapeHtml(item.categoryName || 'General')}</td>
                <td style="font-weight:700; color:var(--emerald-400);">${CafeApp.formatMoney(currency, item.price)}</td>
                <td><span class="status-badge ${dietClass}">${CafeApp.escapeHtml(item.dietaryType)}</span></td>
                <td>${availHtml}</td>
                <td>
                    <button onclick="toggleAvailability(${item.id}, ${!item.isAvailable})" class="btn btn-slate btn-sm">Toggle Stock</button>
                </td>
            `;
            menuBody.appendChild(tr);
        });

        const tablesGrid = document.getElementById('adminTablesGrid');
        tablesGrid.innerHTML = '';
        (data.tables || []).forEach(tbl => {
            const qrImg = data.tableQrMap[tbl.id];
            const scanUrl = data.tableScanUrlMap[tbl.id];
            const menuHref = contextPath + '/r/' + tenant.slug + '/table?token=' + encodeURIComponent(tbl.qrCodeToken);

            const card = document.createElement('div');
            card.className = 'qr-card';
            card.innerHTML = `
                <div class="qr-card-head">
                    <h3 style="font-size:1rem; font-weight:700; color:#fff;">${CafeApp.escapeHtml(tbl.tableNumber)}</h3>
                    <span style="font-size:0.75rem; color:var(--slate-400);">${tbl.seatingCapacity} Seats</span>
                </div>
                <div class="qr-box">
                    <img src="${qrImg}" alt="Table QR Code" style="width:10rem; height:10rem;">
                </div>
                <p class="scan-url-text" title="${CafeApp.escapeHtml(scanUrl)}">${CafeApp.escapeHtml(scanUrl)}</p>
                <a href="${menuHref}" target="_blank" class="btn btn-emerald">
                    Simulate Scan &amp; Open Menu <i class="fa-solid fa-arrow-up-right-from-square" style="font-size:0.65rem;"></i>
                </a>
            `;
            tablesGrid.appendChild(card);
        });
    } catch (err) {
        const banner = document.getElementById('dbErrorBanner');
        banner.classList.remove('hidden');
        banner.textContent = 'Admin Load Error: ' + err.message;
    }
}

function toggleAddMenuModal(show) {
    document.getElementById('addMenuModal').classList.toggle('hidden', !show);
}

function toggleAddTableModal(show) {
    document.getElementById('addTableModal').classList.toggle('hidden', !show);
}

async function toggleAvailability(itemId, available) {
    try {
        const data = await CafeApp.fetchJson('/api/menu/toggle', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ itemId: itemId, available: available })
        });
        if (data.success) {
            await loadAdminData();
        }
    } catch (err) {
        alert('Error toggling availability: ' + err.message);
    }
}

async function submitNewDish(e) {
    e.preventDefault();
    const payload = {
        tenantSlug: tenantSlug,
        name: document.getElementById('dishName').value,
        categoryId: document.getElementById('dishCategory').value,
        price: parseFloat(document.getElementById('dishPrice').value),
        dietaryType: document.getElementById('dishDietary').value,
        description: document.getElementById('dishDesc').value,
        imageUrl: document.getElementById('dishImg').value || 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=500'
    };

    try {
        await CafeApp.fetchJson('/api/menu/add', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        alert('New dish added successfully!');
        toggleAddMenuModal(false);
        document.getElementById('addMenuForm').reset();
        await loadAdminData();
    } catch (err) {
        alert('Error adding dish: ' + err.message);
    }
}

async function submitNewTable(e) {
    e.preventDefault();
    const payload = {
        tenantSlug: tenantSlug,
        tableNumber: document.getElementById('tableName').value,
        capacity: parseInt(document.getElementById('tableCap').value, 10)
    };

    try {
        await CafeApp.fetchJson('/api/table/add', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        alert('New table and printable QR code created!');
        toggleAddTableModal(false);
        document.getElementById('addTableForm').reset();
        await loadAdminData();
    } catch (err) {
        alert('Error adding table: ' + err.message);
    }
}
