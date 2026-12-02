let tenantSlug = 'cafe-central';
let tablesData = [];
let currency = '$';
let currentActiveOrderId = null;
let currentFilter = 'ALL';

document.addEventListener('DOMContentLoaded', async function () {
    const route = CafeApp.getRouteInfo();
    tenantSlug = route.tenantSlug || 'cafe-central';

    document.getElementById('linkHub').href = route.contextPath + '/';
    document.getElementById('linkAdmin').href = route.contextPath + '/r/' + tenantSlug + '/admin';

    await loadDashboard();
    connectWebSocket(route.contextPath);
});

async function loadDashboard() {
    try {
        const data = await CafeApp.fetchJson('/api/dashboard?slug=' + encodeURIComponent(tenantSlug));
        const tenant = data.tenant;
        currency = tenant.currency || '$';
        tablesData = data.tables || [];

        document.title = tenant.name + ' - Manager Command Console';
        document.getElementById('dashTenantName').textContent = tenant.name;

        document.getElementById('statTotalIncome').textContent = CafeApp.formatMoney(currency, data.totalSalesToday);
        document.getElementById('statPaidOrders').textContent = `${data.paidOrdersCount} completed order(s)`;
        document.getElementById('statPendingBalance').textContent = CafeApp.formatMoney(currency, data.pendingSalesToday);
        document.getElementById('statBillsRequested').textContent = `${data.billRequestedCount} bill(s) requested`;
        document.getElementById('statAvgOrder').textContent = CafeApp.formatMoney(currency, data.avgOrderValue);
        document.getElementById('statOccupancy').textContent = `${data.occupiedCount} / ${data.totalTables}`;
        document.getElementById('statAvailableTables').textContent = `${data.totalTables - data.occupiedCount} tables available`;

        renderTableGrid(tablesData);
        renderOrderLedger(data.orders || []);
        filterOrderTable(currentFilter);
    } catch (err) {
        const banner = document.getElementById('dbErrorBanner');
        banner.classList.remove('hidden');
        banner.textContent = 'Dashboard Load Error: ' + err.message;
    }
}

function renderTableGrid(tables) {
    const grid = document.getElementById('tableGrid');
    grid.innerHTML = '';

    tables.forEach(tbl => {
        const card = document.createElement('div');
        card.id = 'tableCard-' + tbl.id;
        card.className = `table-status-card status-${tbl.status}`;
        card.onclick = () => inspectTable(tbl.id);

        const bodyHtml = tbl.hasActiveOrder
            ? `
                <div style="display:flex; flex-direction:column; gap:0.45rem; padding-top:0.5rem; border-top:1px solid rgba(51,65,85,0.6);">
                    <div style="display:flex; justify-content:space-between; font-size:0.75rem; color:var(--slate-300);">
                        <span>Active Order:</span>
                        <span style="font-family:monospace; font-weight:700; color:var(--slate-100);">${CafeApp.escapeHtml(tbl.orderNumber)}</span>
                    </div>
                    <div style="display:flex; justify-content:space-between; font-size:0.75rem; color:var(--slate-300);">
                        <span>Total Items:</span>
                        <span style="font-weight:700; color:var(--slate-100);">${tbl.itemCount} item(s)</span>
                    </div>
                    <div style="display:flex; justify-content:space-between; font-size:0.875rem; font-weight:700; color:#fff; padding-top:0.25rem;">
                        <span>Total Amount:</span>
                        <span style="color:var(--emerald-400);">${CafeApp.formatMoney(currency, tbl.totalAmount)}</span>
                    </div>
                </div>
            `
            : `<div style="padding:1rem 0; text-align:center; font-size:0.75rem; color:var(--slate-500); font-style:italic;">Table Available / Vacant</div>`;

        card.innerHTML = `
            <div style="display:flex; align-items:center; justify-content:space-between;">
                <div style="display:flex; align-items:center; gap:0.5rem;">
                    <span class="status-dot dot-${tbl.status}"></span>
                    <h3 style="font-size:1rem; font-weight:700; color:#fff;">${CafeApp.escapeHtml(tbl.tableNumber)}</h3>
                </div>
                <span class="status-badge badge-${tbl.status}">${CafeApp.escapeHtml(tbl.status)}</span>
            </div>
            ${bodyHtml}
        `;
        grid.appendChild(card);
    });
}

function renderOrderLedger(orders) {
    const tbody = document.getElementById('orderLedgerBody');
    tbody.innerHTML = '';

    if (!orders.length) {
        tbody.innerHTML = '<tr><td colspan="8" style="padding:1.5rem; text-align:center; color:var(--slate-500); font-style:italic;">No order entries recorded yet today.</td></tr>';
        return;
    }

    orders.forEach(ord => {
        const itemsSummary = (ord.items || []).map(i => `${i.quantity}x ${i.itemName}`).join(', ');
        const isPaid = ord.paymentStatus === 'PAID';
        const actionHtml = isPaid
            ? '<span style="color:var(--emerald-400); font-weight:700; font-size:0.75rem;"><i class="fa-solid fa-check-double"></i> Settled</span>'
            : `<button onclick="settleOrderDirect(${ord.id})" class="btn btn-emerald btn-sm">Mark Paid</button>`;

        const tr = document.createElement('tr');
        tr.className = 'order-row';
        tr.setAttribute('data-payment', ord.paymentStatus);
        tr.innerHTML = `
            <td style="font-family:monospace; font-weight:700; color:#fff;">${CafeApp.escapeHtml(ord.orderNumber)}</td>
            <td><span style="background:var(--slate-800); color:var(--slate-200); font-weight:700; padding:0.2rem 0.5rem; border-radius:0.35rem; border:1px solid var(--slate-700);">${CafeApp.escapeHtml(ord.tableNumber || '')}</span></td>
            <td style="color:var(--slate-400);">${CafeApp.escapeHtml(ord.formattedCreatedAt || '')}</td>
            <td style="max-width:18rem; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">${CafeApp.escapeHtml(itemsSummary)}</td>
            <td style="font-weight:600;">${CafeApp.escapeHtml(ord.paymentMethod)}</td>
            <td><span class="status-badge ${isPaid ? 'badge-PAID' : 'badge-UNPAID'}">${CafeApp.escapeHtml(ord.paymentStatus)}</span></td>
            <td style="text-align:right; font-weight:900; color:#fff; font-size:0.875rem;">${CafeApp.formatMoney(currency, ord.totalAmount)}</td>
            <td style="text-align:center;">${actionHtml}</td>
        `;
        tbody.appendChild(tr);
    });
}

function filterOrderTable(status) {
    currentFilter = status;
    const rows = document.querySelectorAll('.order-row');
    ['ALL', 'PAID', 'UNPAID'].forEach(b => {
        const el = document.getElementById('filterBtn' + b);
        el.className = (b === status) ? 'btn btn-emerald btn-sm' : 'btn btn-slate btn-sm';
    });

    rows.forEach(r => {
        const payStatus = r.getAttribute('data-payment');
        if (status === 'ALL') {
            r.classList.remove('hidden');
        } else if (status === 'PAID' && payStatus === 'PAID') {
            r.classList.remove('hidden');
        } else if (status === 'UNPAID' && payStatus !== 'PAID') {
            r.classList.remove('hidden');
        } else {
            r.classList.add('hidden');
        }
    });
}

function inspectTable(tableId) {
    const tbl = tablesData.find(t => t.id === tableId);
    if (!tbl) return;

    const modal = document.getElementById('tableModal');
    const title = document.getElementById('modalTableTitle');
    const content = document.getElementById('modalContent');
    const settleBtn = document.getElementById('settlePayBtn');

    title.textContent = `${tbl.tableNumber} - Order Breakdown`;

    if (!tbl.hasActiveOrder) {
        content.innerHTML = '<p style="text-align:center; padding:1.5rem 0; color:var(--slate-500);">No active order for this table.</p>';
        settleBtn.classList.add('hidden');
    } else {
        currentActiveOrderId = tbl.orderId;
        settleBtn.classList.remove('hidden');

        const itemsHtml = (tbl.items || []).map(item => `
            <div style="display:flex; justify-content:space-between; align-items:center; background:rgba(30,41,59,0.65); padding:0.6rem 0.75rem; border-radius:0.75rem;">
                <span>${item.quantity}x ${CafeApp.escapeHtml(item.itemName)}</span>
                <span style="font-weight:700; color:#fff;">${CafeApp.formatMoney(currency, item.totalPrice)}</span>
            </div>
        `).join('');

        content.innerHTML = `
            <div style="display:flex; justify-content:space-between; font-weight:700; color:var(--slate-200); border-bottom:1px solid var(--slate-800); padding-bottom:0.5rem;">
                <span>Order #${CafeApp.escapeHtml(tbl.orderNumber)}</span>
                <span style="color:var(--amber-400);">${CafeApp.escapeHtml(tbl.orderStatus)}</span>
            </div>
            <div style="display:flex; flex-direction:column; gap:0.5rem;">${itemsHtml}</div>
            <div style="display:flex; justify-content:space-between; font-size:0.875rem; font-weight:700; color:#fff; padding-top:0.5rem; border-top:1px solid var(--slate-800);">
                <span>Total Due:</span>
                <span style="color:var(--emerald-400);">${CafeApp.formatMoney(currency, tbl.totalAmount)}</span>
            </div>
        `;
    }

    modal.classList.remove('hidden');
}

function closeModal() {
    document.getElementById('tableModal').classList.add('hidden');
}

function markPaid() {
    if (!currentActiveOrderId) return;
    settleOrderDirect(currentActiveOrderId);
}

async function settleOrderDirect(orderId) {
    try {
        const data = await CafeApp.fetchJson('/api/order/settle', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ orderId: orderId, paymentMethod: 'CASH' })
        });
        if (data.success) {
            alert('Payment settled and recorded in income ledger!');
            closeModal();
            await loadDashboard();
        }
    } catch (err) {
        alert('Error updating payment: ' + err.message);
    }
}

function connectWebSocket(contextPath) {
    try {
        const wsProto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const wsUrl = wsProto + '//' + window.location.host + contextPath + '/ws-cafe/' + encodeURIComponent(tenantSlug);
        const ws = new WebSocket(wsUrl);

        ws.onmessage = function () {
            loadDashboard();
        };

        ws.onclose = function () {
            setTimeout(() => connectWebSocket(contextPath), 4000);
        };
    } catch (e) {
        setInterval(loadDashboard, 5000);
    }
}
