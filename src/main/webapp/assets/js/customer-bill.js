let currentOrderId = 0;
let currency = '$';

document.addEventListener('DOMContentLoaded', async function () {
    const route = CafeApp.getRouteInfo();
    if (!route.token) {
        window.location.replace(route.contextPath + '/');
        return;
    }

    try {
        const data = await CafeApp.fetchJson('/api/bill?slug=' + encodeURIComponent(route.tenantSlug) + '&token=' + encodeURIComponent(route.token));
        const tenant = data.tenant;
        const table = data.table;
        const menuUrl = route.contextPath + '/r/' + tenant.slug + '/table?token=' + encodeURIComponent(table.qrCodeToken);

        if (!data.hasActiveOrder || !data.order) {
            window.location.replace(menuUrl);
            return;
        }

        const order = data.order;
        currentOrderId = order.id;
        currency = tenant.currency || '$';

        document.title = tenant.name + ' - Table Bill';
        document.getElementById('backToMenuLink').href = menuUrl;
        document.getElementById('billTableNumber').textContent = table.tableNumber;
        document.getElementById('billOrderNumber').textContent = 'Order #' + order.orderNumber;
        document.getElementById('billStatusText').textContent = order.status;

        if (order.status === 'COMPLETED') {
            document.getElementById('billStatusPill').style.background = '#d1fae5';
            document.getElementById('billStatusPill').style.color = '#047857';
            document.getElementById('billStatusDot').style.background = '#10b981';
        }

        const itemsBox = document.getElementById('billItemsList');
        itemsBox.innerHTML = '';
        (order.items || []).forEach(item => {
            const row = document.createElement('div');
            row.style.cssText = 'display:flex; align-items:center; justify-content:space-between; font-size:0.75rem; padding:0.25rem 0;';
            row.innerHTML = `
                <div style="display:flex; align-items:center; gap:0.5rem;">
                    <span style="width:1.25rem; height:1.25rem; background:var(--slate-100); color:var(--slate-700); font-weight:700; border-radius:0.35rem; display:inline-flex; align-items:center; justify-content:center; font-size:0.65rem;">${item.quantity}</span>
                    <span style="font-weight:500; color:var(--slate-800);">${CafeApp.escapeHtml(item.itemName)}</span>
                </div>
                <span style="font-weight:700; color:var(--slate-900);">${CafeApp.formatMoney(currency, item.totalPrice)}</span>
            `;
            itemsBox.appendChild(row);
        });

        document.getElementById('billSubtotal').textContent = CafeApp.formatMoney(currency, order.subtotal);
        document.getElementById('billTaxLabel').textContent = `Tax (${tenant.taxRate}%)`;
        document.getElementById('billTax').textContent = CafeApp.formatMoney(currency, order.taxAmount);
        document.getElementById('billTotal').textContent = CafeApp.formatMoney(currency, order.totalAmount);
        document.getElementById('billPaymentStatus').textContent = order.paymentStatus;
        document.getElementById('billFooterTotal').textContent = CafeApp.formatMoney(currency, order.totalAmount);

        if (data.splits && data.splits.length > 0) {
            renderSplits(data.splits);
        }
    } catch (err) {
        window.location.replace(route.contextPath + '/error.html?msg=' + encodeURIComponent(err.message));
    }
});

function renderSplits(splits) {
    const container = document.getElementById('splitResults');
    container.innerHTML = '';
    container.classList.remove('hidden');

    splits.forEach(share => {
        const div = document.createElement('div');
        div.style.cssText = 'display:flex; align-items:center; justify-content:space-between; background:var(--slate-50); padding:0.65rem; border-radius:0.75rem; font-size:0.75rem;';
        div.innerHTML = `
            <span style="font-weight:600; color:var(--slate-700);">Guest ${share.shareNumber} of ${share.totalShares}</span>
            <span style="font-weight:700; color:var(--indigo-600);">${CafeApp.formatMoney(currency, share.amountDue)}</span>
        `;
        container.appendChild(div);
    });
}

async function calculateSplit() {
    const count = parseInt(document.getElementById('splitCountSelect').value, 10);
    try {
        const data = await CafeApp.fetchJson('/api/order/split/equal', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ orderId: currentOrderId, numShares: count })
        });
        renderSplits(data);
        document.getElementById('billPaymentStatus').textContent = 'PARTIALLY_PAID';
        document.getElementById('billStatusText').textContent = 'BILL_REQUESTED';
    } catch (err) {
        alert('Error calculating split: ' + err.message);
    }
}

async function requestBill() {
    try {
        const data = await CafeApp.fetchJson('/api/order/status', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ orderId: currentOrderId, status: 'BILL_REQUESTED' })
        });
        if (data.success) {
            alert('Staff notified! A waiter will arrive at your table shortly.');
            window.location.reload();
        }
    } catch (err) {
        alert('Network error: ' + err.message);
    }
}
