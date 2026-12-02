let tableToken = '';
let tenantCurrency = '$';
let tenantTaxRate = 5.0;
let cart = {};

document.addEventListener('DOMContentLoaded', async function () {
    const route = CafeApp.getRouteInfo();
    tableToken = route.token;

    if (!tableToken) {
        window.location.replace(route.contextPath + '/error.html?msg=' + encodeURIComponent('Missing table QR token.'));
        return;
    }

    try {
        const data = await CafeApp.fetchJson('/api/menu?slug=' + encodeURIComponent(route.tenantSlug) + '&token=' + encodeURIComponent(tableToken));
        const tenant = data.tenant;
        const table = data.table;
        tenantCurrency = tenant.currency || '$';
        tenantTaxRate = tenant.taxRate != null ? tenant.taxRate : 5.0;

        document.title = tenant.name + ' - Order';
        document.getElementById('custTenantName').textContent = tenant.name;
        document.getElementById('custTableNumber').textContent = table.tableNumber;
        document.getElementById('custTableCap').textContent = 'Cap: ' + table.seatingCapacity + ' seats';

        const billUrl = route.contextPath + '/r/' + tenant.slug + '/bill?token=' + encodeURIComponent(table.qrCodeToken);

        if (data.activeOrder) {
            const viewBillBtn = document.getElementById('viewActiveBillBtn');
            viewBillBtn.href = billUrl;
            viewBillBtn.classList.remove('hidden');

            const banner = document.getElementById('activeOrderBanner');
            banner.classList.remove('hidden');
            document.getElementById('activeOrderStatusText').textContent = data.activeOrder.status;
            document.getElementById('activeOrderMeta').textContent =
                'Order #' + data.activeOrder.orderNumber + ' • ' + CafeApp.formatMoney(tenantCurrency, data.activeOrder.totalAmount);
            document.getElementById('trackSplitBillBtn').href = billUrl;
        }

        const tabsContainer = document.getElementById('categoryTabs');
        const sectionsContainer = document.getElementById('menuSections');
        tabsContainer.innerHTML = '';
        sectionsContainer.innerHTML = '';

        data.categories.forEach(cat => {
            const tab = document.createElement('a');
            tab.href = '#cat-' + cat.id;
            tab.className = 'cat-tab';
            tab.textContent = cat.name;
            tabsContainer.appendChild(tab);

            const items = data.categorizedItems[cat.id] || [];
            const sec = document.createElement('section');
            sec.id = 'cat-' + cat.id;

            let itemsHtml = '';
            items.forEach(item => {
                let dietBadge = '';
                if (item.dietaryType === 'VEG') {
                    dietBadge = '<span class="diet-mark diet-VEG" title="Vegetarian"><span></span></span>';
                } else if (item.dietaryType === 'NON_VEG') {
                    dietBadge = '<span class="diet-mark diet-NON_VEG" title="Non-Vegetarian"><span></span></span>';
                } else if (item.dietaryType === 'VEGAN') {
                    dietBadge = '<span class="diet-mark diet-VEGAN" title="Vegan"><span></span></span>';
                }

                const actionHtml = item.isAvailable
                    ? `<button onclick="handleAddToCart(${item.id}, ${JSON.stringify(item.name).replace(/"/g, '&quot;')}, ${item.price})" class="btn btn-emerald-solid btn-sm"><i class="fa-solid fa-plus" style="font-size:0.65rem;"></i> Add</button>`
                    : `<span style="font-size:0.75rem; font-weight:500; color:var(--slate-400); font-style:italic;">Sold Out</span>`;

                itemsHtml += `
                    <div class="menu-item-card">
                        <img src="${CafeApp.escapeHtml(item.imageUrl)}" alt="${CafeApp.escapeHtml(item.name)}" class="menu-item-img">
                        <div style="flex:1; min-width:0;">
                            <div style="display:flex; align-items:center; gap:0.4rem;">
                                ${dietBadge}
                                <h3 style="font-size:0.875rem; font-weight:600; color:var(--slate-900); white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${CafeApp.escapeHtml(item.name)}</h3>
                            </div>
                            <p style="font-size:0.75rem; color:var(--slate-500); margin-top:0.2rem;">${CafeApp.escapeHtml(item.description)}</p>
                            <div style="display:flex; align-items:center; justify-content:space-between; margin-top:0.5rem;">
                                <span style="font-size:0.875rem; font-weight:700; color:var(--slate-900);">${CafeApp.formatMoney(tenantCurrency, item.price)}</span>
                                ${actionHtml}
                            </div>
                        </div>
                    </div>
                `;
            });

            sec.innerHTML = `<h2 class="cat-heading">${CafeApp.escapeHtml(cat.name)}</h2><div>${itemsHtml}</div>`;
            sectionsContainer.appendChild(sec);
        });
    } catch (err) {
        window.location.replace(route.contextPath + '/error.html?msg=' + encodeURIComponent(err.message));
    }
});

function handleAddToCart(id, name, price) {
    if (cart[id]) {
        cart[id].quantity += 1;
    } else {
        cart[id] = { id: id, name: name, price: parseFloat(price), quantity: 1, instructions: '' };
    }
    updateCartUI();
}

function updateQuantity(id, delta) {
    if (cart[id]) {
        cart[id].quantity += delta;
        if (cart[id].quantity <= 0) {
            delete cart[id];
        }
    }
    updateCartUI();
}

function updateCartUI() {
    const keys = Object.keys(cart);
    let count = 0;
    let subtotal = 0;

    const itemsContainer = document.getElementById('cartItemsList');
    itemsContainer.innerHTML = '';

    if (keys.length === 0) {
        itemsContainer.innerHTML = '<p style="text-align:center; color:var(--slate-400); font-size:0.875rem; padding:2rem 0;">Your cart is empty.</p>';
        document.getElementById('cartBar').classList.add('hidden');
        toggleCartDrawer(false);
        return;
    }

    keys.forEach(key => {
        const item = cart[key];
        count += item.quantity;
        subtotal += item.price * item.quantity;

        const row = document.createElement('div');
        row.style.cssText = 'display:flex; align-items:center; justify-content:space-between; background:var(--slate-50); padding:0.75rem; border-radius:0.75rem; border:1px solid var(--slate-200);';
        row.innerHTML = `
            <div style="flex:1; min-width:0; padding-right:0.5rem;">
                <p style="font-size:0.75rem; font-weight:700; color:var(--slate-800); white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${CafeApp.escapeHtml(item.name)}</p>
                <p style="font-size:0.75rem; color:var(--slate-500);">${CafeApp.formatMoney(tenantCurrency, item.price * item.quantity)}</p>
            </div>
            <div style="display:flex; align-items:center; gap:0.5rem; background:#fff; border:1px solid var(--slate-200); border-radius:0.5rem; padding:0.25rem 0.5rem;">
                <button onclick="updateQuantity(${item.id}, -1)" style="color:var(--slate-600); font-weight:700; padding:0 0.25rem; font-size:0.8rem;">-</button>
                <span style="font-size:0.75rem; font-weight:700; color:var(--slate-800); min-width:16px; text-align:center;">${item.quantity}</span>
                <button onclick="updateQuantity(${item.id}, 1)" style="color:var(--slate-600); font-weight:700; padding:0 0.25rem; font-size:0.8rem;">+</button>
            </div>
        `;
        itemsContainer.appendChild(row);
    });

    const estTotal = subtotal + (subtotal * (tenantTaxRate / 100));
    document.getElementById('cartCountLabel').textContent = `${count} item(s) selected`;
    document.getElementById('cartTotalLabel').textContent = CafeApp.formatMoney(tenantCurrency, subtotal);
    document.getElementById('drawerTotal').textContent = CafeApp.formatMoney(tenantCurrency, estTotal);
    document.getElementById('cartBar').classList.remove('hidden');
}

function toggleCartDrawer(show) {
    const drawer = document.getElementById('cartDrawer');
    if (show) drawer.classList.remove('hidden');
    else drawer.classList.add('hidden');
}

async function submitOrder() {
    const keys = Object.keys(cart);
    if (keys.length === 0) return;

    const itemsPayload = keys.map(k => ({
        menuItemId: cart[k].id,
        quantity: cart[k].quantity,
        instructions: ''
    }));
    const notes = document.getElementById('orderNotes').value;

    try {
        const data = await CafeApp.fetchJson('/api/order/create', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                token: tableToken,
                items: itemsPayload,
                notes: notes
            })
        });
        if (data.success) {
            alert(`Order #${data.orderNumber} successfully sent to the kitchen!`);
            window.location.reload();
        } else {
            alert('Error placing order: ' + (data.error || 'Unknown error'));
        }
    } catch (err) {
        alert('Error placing order: ' + err.message);
    }
}
