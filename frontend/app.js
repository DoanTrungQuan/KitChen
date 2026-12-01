const $ = (selector) => document.querySelector(selector);
const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });
const state = {
  menu: [], activeCategory: 'all', cart: JSON.parse(localStorage.getItem('restaurant-cart') || '{}'),
  table: Number(new URLSearchParams(location.search).get('table')) || 1,
  auth: sessionStorage.getItem('restaurant-auth') || '', identity: null, trackingTimer: null,
  createForCustomer: false, managementMenu: [], managementMenuLoaded: false, currentInvoice: null
};

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
}

async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (state.auth) headers.Authorization = state.auth;
  const response = await fetch(path, { ...options, headers });
  const contentType = response.headers.get('content-type') || '';
  const payload = contentType.includes('application/json') ? await response.json() : null;
  if (!response.ok) {
    if (response.status === 401 && state.auth) clearAuth();
    throw new Error(payload?.message || (response.status === 401 ? 'Tên đăng nhập hoặc mật khẩu chưa đúng.' : 'Không thể hoàn tất yêu cầu.'));
  }
  return payload;
}

function toast(message) {
  const element = $('#toast');
  element.textContent = message;
  element.classList.add('show');
  window.clearTimeout(toast.timeout);
  toast.timeout = window.setTimeout(() => element.classList.remove('show'), 2600);
}

function setTable(value) {
  const table = Number(value);
  if (!Number.isInteger(table) || table < 1 || table > 200) {
    toast('Số bàn cần nằm trong khoảng 1–200.');
    return false;
  }
  state.table = table;
  $('#table-number').value = table;
  $('#table-label').textContent = `Bàn ${table}`;
  $('#qr-table-copy').textContent = `BÀN ${String(table).padStart(2, '0')}`;
  if (!$('#qr-panel').classList.contains('hidden')) {
    const src = `/api/tables/${table}/qr`;
    $('#table-qr').src = src;
    $('#download-qr').href = src;
    $('#download-qr').download = `ma-qr-ban-${table}.png`;
    $('#qr-panel-title').textContent = `Bàn ${table}`;
  }
  return true;
}

function foodEmoji(item) {
  const name = item.name.toLowerCase();
  if (name.includes('phở')) return '🍜';
  if (name.includes('cơm')) return '🍛';
  if (name.includes('bún')) return '🍲';
  if (name.includes('gỏi')) return '🥗';
  if (name.includes('chả giò')) return '🥟';
  if (name.includes('trà')) return '🍹';
  if (name.includes('cà phê')) return '☕';
  return '🍽️';
}

function renderMenu() {
  const tabs = [{ id: 'all', name: 'Tất cả món' }, ...state.menu.map(category => ({ id: category.id, name: category.name }))];
  $('#category-tabs').innerHTML = tabs.map(tab => `<button class="category-tab ${String(state.activeCategory) === String(tab.id) ? 'active' : ''}" data-category="${escapeHtml(tab.id)}">${escapeHtml(tab.name)}</button>`).join('');
  const categories = state.activeCategory === 'all' ? state.menu : state.menu.filter(category => String(category.id) === String(state.activeCategory));
  const items = categories.flatMap(category => category.items);
  if (!items.length) {
    $('#menu-grid').innerHTML = '<div class="loading-state">Chưa có món trong danh mục này.</div>';
    return;
  }
  $('#menu-grid').innerHTML = items.map((item, index) => `
    <article class="menu-card">
      <div class="food-art color-${(index % 6) + 1}"><span class="popular-tag">${index === 0 ? 'BẾP ĐỀ XUẤT' : escapeHtml(item.categoryName).toUpperCase()}</span>${item.imageUrl ? `<img class="menu-food-image" src="${escapeHtml(item.imageUrl)}" alt="${escapeHtml(item.name)}" loading="lazy" onerror="this.remove()">` : `<span class="food-emoji" aria-hidden="true">${foodEmoji(item)}</span>`}</div>
      <div class="menu-card-body">
        <div class="menu-card-meta"><span>${escapeHtml(item.categoryName)}</span><span>♡ Yêu thích</span></div>
        <h3>${escapeHtml(item.name)}</h3><p>${escapeHtml(item.description || 'Được chuẩn bị tươi ngon tại bếp.')}</p>
        <div class="menu-card-bottom"><span class="price">${money.format(item.price)}</span><button class="add-button" data-add="${item.id}" aria-label="Thêm ${escapeHtml(item.name)} vào giỏ">+</button></div>
      </div>
    </article>`).join('');
}

function saveCart() { localStorage.setItem('restaurant-cart', JSON.stringify(state.cart)); }
function cartItems() { return Object.entries(state.cart).filter(([, quantity]) => quantity > 0).map(([id, quantity]) => ({ item: state.menu.flatMap(category => category.items).find(item => String(item.id) === String(id)), quantity })).filter(row => row.item); }

function renderCart() {
  const rows = cartItems();
  const count = rows.reduce((sum, row) => sum + row.quantity, 0);
  const total = rows.reduce((sum, row) => sum + Number(row.item.price) * row.quantity, 0);
  $('#cart-count').textContent = count;
  $('#drawer-count').textContent = `(${count})`;
  $('#cart-total').textContent = money.format(total);
  $('#cart-empty').classList.toggle('hidden', rows.length > 0);
  $('#cart-bottom').classList.toggle('hidden', rows.length === 0);
  $('#cart-lines').innerHTML = rows.map(({ item, quantity }) => `
    <div class="cart-line"><div><h4>${escapeHtml(item.name)}</h4><span class="line-price">${money.format(item.price)} / phần</span></div>
      <div class="quantity-control"><button data-qty="-1" data-id="${item.id}" aria-label="Giảm">−</button><span>${quantity}</span><button data-qty="1" data-id="${item.id}" aria-label="Tăng">+</button></div></div>`).join('');
}

function changeQuantity(id, delta) {
  const next = (state.cart[id] || 0) + delta;
  if (next <= 0) delete state.cart[id]; else state.cart[id] = Math.min(next, 20);
  saveCart(); renderCart();
}

function openCart() {
  $('#cart-drawer').classList.add('open');
  $('#cart-drawer').setAttribute('aria-hidden', 'false');
  $('#scrim').classList.add('visible');
  $('#table-number').value = state.table;
  $('#place-order').innerHTML = state.createForCustomer ? 'Tạo order <span>→</span>' : 'Gửi order <span>→</span>';
}
function closeCart() {
  $('#cart-drawer').classList.remove('open');
  $('#cart-drawer').setAttribute('aria-hidden', 'true');
  $('#scrim').classList.remove('visible');
}

async function placeOrder() {
  const rows = cartItems();
  if (!rows.length) return;
  if (!setTable($('#table-number').value)) return;
  const button = $('#place-order');
  button.disabled = true; button.textContent = 'Đang gửi order…';
  try {
    const order = await api(state.createForCustomer ? '/api/staff/orders' : '/api/orders', { method: 'POST', body: JSON.stringify({
      tableNumber: state.table, customerName: $('#customer-name').value.trim() || null,
      items: rows.map(row => ({ menuItemId: row.item.id, quantity: row.quantity }))
    }) });
    state.cart = {}; saveCart(); renderCart(); closeCart();
    const createdForGuest = state.createForCustomer;
    state.createForCustomer = false;
    localStorage.setItem('restaurant-last-tracking', order.trackingCode);
    $('#tracking-code').value = order.trackingCode;
    if (!createdForGuest) showTrackModal();
    renderTracking(order);
    toast(`${createdForGuest ? 'Đã tạo order hộ khách' : 'Đã gửi order'} · Mã ${order.trackingCode}`);
    if (createdForGuest) await refreshOrders();
  } catch (error) { toast(error.message); }
  finally { button.disabled = false; button.innerHTML = state.createForCustomer ? 'Tạo order <span>→</span>' : 'Gửi order <span>→</span>'; }
}

function statusLabel(status) {
  return ({ PLACED: 'Chờ tiếp nhận', ACCEPTED: 'Đã tiếp nhận', PREPARING: 'Đang chế biến', READY: 'Món đã sẵn sàng', COMPLETED: 'Đã hoàn tất', CANCELLED: 'Đã hủy' })[status] || status;
}
function dishStatusLabel(status) { return ({ PENDING: 'Chờ bếp', PREPARING: 'Đang chế biến', READY: 'Đã hoàn thành', SERVED: 'Đã phục vụ' })[status] || status; }

function renderTracking(order) {
  $('#tracking-result').innerHTML = `<div class="track-card">
    <div class="track-card-head"><strong>${escapeHtml(order.trackingCode)}</strong><span class="status-chip">${escapeHtml(statusLabel(order.status))}</span></div>
    <div class="track-card-head"><span>Bàn ${order.tableNumber}${order.customerName ? ` · ${escapeHtml(order.customerName)}` : ''}</span><span>${new Date(order.createdAt).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' })}</span></div>
    ${order.items.map(item => `<div class="track-line"><span>${escapeHtml(item.name)} × ${item.quantity}</span><span>${escapeHtml(dishStatusLabel(item.status))}</span></div>`).join('')}
    <div class="track-total"><span>Tổng cộng</span><span>${money.format(order.totalAmount)}</span></div><div class="track-refresh">Tự động cập nhật trạng thái sau mỗi 12 giây.</div>
  </div>`;
}

async function trackOrder(code) {
  if (!code.trim()) return;
  $('#tracking-result').innerHTML = '<div class="loading-state">Đang tìm đơn hàng…</div>';
  try {
    const order = await api(`/api/orders/tracking/${encodeURIComponent(code.trim())}`);
    renderTracking(order);
    localStorage.setItem('restaurant-last-tracking', order.trackingCode);
  } catch (error) { $('#tracking-result').innerHTML = `<p class="form-error">${escapeHtml(error.message)}</p>`; }
}

function showTrackModal() {
  const dialog = $('#track-modal');
  if (!dialog.open) dialog.showModal();
  const code = $('#tracking-code').value;
  window.clearInterval(state.trackingTimer);
  if (code) {
    state.trackingTimer = window.setInterval(async () => {
      if (!dialog.open || !$('#tracking-code').value) return;
      try { const order = await api(`/api/orders/tracking/${encodeURIComponent($('#tracking-code').value.trim())}`); renderTracking(order); } catch (_) { /* Keep the last known status during a short connection issue. */ }
    }, 12000);
  }
}

function showQr() {
  setTable(state.table);
  const src = `/api/tables/${state.table}/qr`;
  $('#table-qr').src = src;
  $('#download-qr').href = src;
  $('#download-qr').download = `ma-qr-ban-${state.table}.png`;
  $('#qr-panel-title').textContent = `Bàn ${state.table}`;
  $('#qr-panel').classList.remove('hidden');
  $('#qr-panel').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

function clearAuth() {
  state.auth = ''; state.identity = null;
  state.managementMenuLoaded = false;
  sessionStorage.removeItem('restaurant-auth');
  $('#logout-button').classList.add('hidden');
}

function switchView(viewId) {
  document.querySelectorAll('.page-view').forEach(view => view.classList.toggle('hidden', view.id !== viewId));
  document.querySelectorAll('.nav-link').forEach(link => link.classList.toggle('active', link.dataset.view === viewId));
  window.scrollTo({ top: 0, behavior: 'smooth' });
  if (viewId === 'staff-view') {
    if (state.identity) refreshOrders();
    else $('#login-modal').showModal();
  }
}

async function login(username, password) {
  const authorization = `Basic ${btoa(`${username}:${password}`)}`;
  const response = await fetch('/api/auth/me', { headers: { Authorization: authorization } });
  if (!response.ok) throw new Error(response.status === 401 ? 'Tên đăng nhập hoặc mật khẩu chưa đúng.' : 'Không thể đăng nhập lúc này.');
  state.auth = authorization;
  state.identity = await response.json();
  sessionStorage.setItem('restaurant-auth', authorization);
  $('#login-modal').close(); $('#login-error').textContent = '';
  showDashboard(); await refreshOrders();
  toast(`Xin chào ${state.identity.username}.`);
}

function showDashboard() {
  $('#staff-login-prompt').classList.add('hidden');
  $('#staff-dashboard').classList.remove('hidden');
  $('#logout-button').classList.remove('hidden');
  const isKitchen = state.identity?.role === 'KITCHEN';
  const isManager = state.identity?.role === 'MANAGER';
  $('#role-label').textContent = isKitchen ? 'KHU VỰC BẾP' : isManager ? 'KHU VỰC QUẢN LÝ' : 'KHU VỰC NHÂN VIÊN';
  $('#dashboard-title').textContent = isKitchen ? 'Món cần chế biến' : isManager ? 'Đơn hàng và bàn' : 'Đơn hàng đang mở';
  $('#table-map-section').classList.toggle('hidden', isKitchen);
  $('#manager-tools').classList.toggle('hidden', !isManager);
  $('#staff-create-order').classList.toggle('hidden', isKitchen);
}

function renderOrderCard(order, isKitchen, isManager = false) {
  const rows = order.items.map(item => {
    let action = `<span class="dish-state">${escapeHtml(dishStatusLabel(item.status))}</span>`;
    if (isKitchen && item.status === 'PENDING') action = `<button class="small-button prepare-button" data-dish-status="PREPARING" data-order="${order.id}" data-item="${item.id}">Bắt đầu</button>`;
    if (isKitchen && item.status === 'PREPARING') action = `<button class="small-button ready-button" data-dish-status="READY" data-order="${order.id}" data-item="${item.id}">Hoàn thành</button>`;
    return `<div class="order-item-row"><span>${escapeHtml(item.name)} × ${item.quantity}<small>${money.format(item.unitPrice)} / phần</small></span>${action}</div>`;
  }).join('');
  const button = !isKitchen && order.status === 'PLACED'
    ? `<button class="small-button accept-button" data-accept="${order.id}">Tiếp nhận đơn</button>`
    : `<span class="dish-state">${escapeHtml(statusLabel(order.status))}</span>`;
  const invoiceButton = isManager && order.status === 'READY'
    ? `<button class="small-button accept-button" data-invoice="${order.id}">Lập hóa đơn</button>` : '';
  const created = new Date(order.createdAt).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit' });
  return `<article class="order-card"><div class="order-card-head"><div><h3>Bàn ${order.tableNumber} · ${escapeHtml(order.trackingCode)}</h3><p>${order.customerName ? `${escapeHtml(order.customerName)} · ` : ''}${created}</p></div><span class="status-chip">${escapeHtml(statusLabel(order.status))}</span></div>
    <div class="order-lines">${rows}</div><div class="order-card-bottom"><span class="order-total">${money.format(order.totalAmount)}</span><div class="order-actions">${button}${invoiceButton}</div></div></article>`;
}

async function refreshOrders() {
  if (!state.identity) return;
  const isKitchen = state.identity.role === 'KITCHEN';
  const isManager = state.identity.role === 'MANAGER';
  try {
    const orders = await api(isKitchen ? '/api/kitchen/orders' : isManager ? '/api/management/orders' : '/api/staff/orders');
    $('#staff-orders').innerHTML = orders.length ? orders.map(order => renderOrderCard(order, isKitchen, isManager)).join('')
      : `<div class="empty-orders"><strong>${isKitchen ? 'Bếp đang thong thả' : 'Chưa có đơn hàng mới'}</strong>${isKitchen ? 'Món cần làm sẽ xuất hiện ở đây sau khi được tiếp nhận.' : 'Đơn gọi món mới sẽ xuất hiện ở đây.'}</div>`;
    if (!isKitchen) await refreshTables();
    if (isManager) await refreshManagementMenu();
  } catch (error) {
    $('#staff-orders').innerHTML = `<div class="empty-orders">${escapeHtml(error.message)}</div>`;
  }
}

function renderTables(tables) {
  const labels = { FREE: 'Trống', OCCUPIED: 'Có khách', WAITING_PAYMENT: 'Chờ thanh toán' };
  const classes = { FREE: 'free', OCCUPIED: 'occupied', WAITING_PAYMENT: 'waiting' };
  $('#table-map').innerHTML = tables.map(table => `<article class="table-tile ${classes[table.status] || ''}">
    <strong>Bàn ${String(table.tableNumber).padStart(2, '0')}</strong><span>${labels[table.status] || table.status}${table.orders.length ? ` · ${table.orders.length} đơn` : ''}</span>
    <button data-create-table="${table.tableNumber}">Tạo order →</button></article>`).join('');
}

async function refreshTables() {
  renderTables(await api('/api/staff/tables'));
}

async function refreshManagementMenu(force = false) {
  if (state.managementMenuLoaded && !force) return;
  state.managementMenu = await api('/api/management/menu');
  state.managementMenuLoaded = true;
  const categories = state.managementMenu;
  $('#menu-item-category').innerHTML = categories.map(category => `<option value="${category.id}">${escapeHtml(category.name)}</option>`).join('');
  $('#management-menu-list').innerHTML = categories.flatMap(category => category.items.map(item => `<article class="management-menu-item">
    <div><strong>${escapeHtml(item.name)}</strong>${item.available ? '' : '<span class="unavailable-label">ĐANG NGỪNG BÁN</span>'}<p>${escapeHtml(category.name)} · ${escapeHtml(item.description || 'Chưa có mô tả')}</p></div>
    <span class="menu-price">${money.format(item.price)}</span><div class="menu-item-actions"><button data-edit-menu="${item.id}">Sửa</button><button class="delete" data-delete-menu="${item.id}" data-available="${item.available}">${item.available ? 'Ngừng bán' : 'Mở bán'}</button></div>
  </article>`)).join('') || '<div class="empty-orders">Chưa có món trong thực đơn.</div>';
}

function startStaffOrder(tableNumber = state.table) {
  if (!state.identity || state.identity.role === 'KITCHEN') return;
  state.createForCustomer = true;
  setTable(tableNumber);
  switchView('menu-view');
  toast(`Chọn món cho bàn ${tableNumber}, sau đó mở giỏ để gửi order.`);
}

function resetMenuForm() {
  $('#menu-item-form').reset();
  $('#menu-edit-id').value = '';
  $('#menu-save-button').textContent = 'Thêm món';
  $('#menu-cancel-edit').classList.add('hidden');
}

function editMenuItem(itemId) {
  const item = state.managementMenu.flatMap(category => category.items).find(candidate => candidate.id === Number(itemId));
  if (!item) return;
  $('#menu-edit-id').value = item.id;
  $('#menu-item-name').value = item.name;
  $('#menu-item-description').value = item.description || '';
  $('#menu-item-price').value = Number(item.price);
  $('#menu-item-image').value = item.imageUrl || '';
  $('#menu-item-category').value = item.categoryId;
  $('#menu-save-button').textContent = 'Lưu thay đổi';
  $('#menu-cancel-edit').classList.remove('hidden');
  $('#menu-item-name').focus();
}

async function showInvoice(orderId) {
  try {
    const invoice = await api(`/api/management/orders/${orderId}/invoice`);
    state.currentInvoice = invoice;
    const settled = invoice.status === 'COMPLETED';
    const paidMethod = invoice.paymentMethod === 'QR' ? 'QR giả lập' : 'Tiền mặt';
    $('#invoice-content').innerHTML = `<div class="invoice-head"><span>${escapeHtml(invoice.invoiceNumber)}<br>Mã order ${escapeHtml(invoice.trackingCode)}</span><span>Bàn ${invoice.tableNumber}${invoice.customerName ? ` · ${escapeHtml(invoice.customerName)}` : ''}</span></div>
      <div class="invoice-lines">${invoice.items.map(item => `<div class="invoice-line"><span>${escapeHtml(item.name)} × ${item.quantity}</span><span>${money.format(item.lineTotal)}</span></div>`).join('')}</div>
      <div class="invoice-total"><span>Tổng thanh toán</span><span>${money.format(invoice.totalAmount)}</span></div>
      ${settled ? `<div class="invoice-paid">Đã thanh toán bằng ${paidMethod}${invoice.paidAt ? ` · ${new Date(invoice.paidAt).toLocaleString('vi-VN')}` : ''}</div>` : `<p class="invoice-note">${invoice.status === 'READY' ? 'Chọn tiền mặt hoặc QR giả lập để xác nhận thanh toán.' : 'Hóa đơn có thể được thanh toán khi tất cả món đã sẵn sàng.'}</p><div class="payment-options"><button class="button button-outline" data-pay-method="CASH" ${invoice.status === 'READY' ? '' : 'disabled'}>Tiền mặt</button><button class="button button-dark" data-pay-method="QR" ${invoice.status === 'READY' ? '' : 'disabled'}>QR giả lập</button></div>`}
      <button class="button button-outline invoice-print" data-print-invoice>In hóa đơn</button>`;
    $('#invoice-modal').showModal();
  } catch (error) { toast(error.message); }
}

function localDateInput(date) {
  const y = date.getFullYear(); const m = String(date.getMonth() + 1).padStart(2, '0'); const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

async function loadRevenue() {
  const from = $('#revenue-from').value; const to = $('#revenue-to').value;
  try {
    const report = await api(`/api/management/revenue?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`);
    $('#revenue-report').innerHTML = `<div class="revenue-summary"><div class="revenue-stat"><span>Tổng doanh thu</span><strong>${money.format(report.totalRevenue)}</strong></div><div class="revenue-stat"><span>Số hóa đơn đã thanh toán</span><strong>${report.paidOrderCount}</strong></div><div class="revenue-stat"><span>Giá trị trung bình mỗi hóa đơn</span><strong>${money.format(report.averageOrderValue)}</strong></div></div>
      <table class="revenue-table"><thead><tr><th>NGÀY</th><th>HÓA ĐƠN</th><th>DOANH THU</th></tr></thead><tbody>${report.daily.map(day => `<tr><td>${new Date(`${day.date}T00:00:00`).toLocaleDateString('vi-VN')}</td><td>${day.paidOrderCount}</td><td>${money.format(day.revenue)}</td></tr>`).join('')}</tbody></table>`;
  } catch (error) { $('#revenue-report').innerHTML = `<p class="form-error">${escapeHtml(error.message)}</p>`; }
}

async function initializeAuth() {
  if (!state.auth) return;
  try {
    state.identity = await api('/api/auth/me');
    showDashboard();
    await refreshOrders();
  } catch (_) { clearAuth(); }
}

document.addEventListener('click', async (event) => {
  const target = event.target.closest('button');
  if (!target) return;
  if (target.dataset.view) { switchView(target.dataset.view); return; }
  if (target.dataset.category) { state.activeCategory = target.dataset.category; renderMenu(); return; }
  if (target.dataset.add) { changeQuantity(target.dataset.add, 1); toast('Đã thêm vào giỏ hàng.'); return; }
  if (target.dataset.qty) { changeQuantity(target.dataset.id, Number(target.dataset.qty)); return; }
  if (target.id === 'cart-open') { openCart(); return; }
  if (target.id === 'track-open' || target.id === 'track-open-banner') { showTrackModal(); return; }
  if (target.id === 'place-order') { placeOrder(); return; }
  if (target.id === 'show-qr') { showQr(); return; }
  if (target.id === 'staff-create-order') { startStaffOrder(); return; }
  if (target.dataset.createTable) { startStaffOrder(Number(target.dataset.createTable)); return; }
  if (target.id === 'login-open') { $('#login-modal').showModal(); return; }
  if (target.id === 'logout-button') { clearAuth(); $('#staff-dashboard').classList.add('hidden'); $('#staff-login-prompt').classList.remove('hidden'); toast('Đã đăng xuất.'); return; }
  if (target.id === 'refresh-orders') { refreshOrders(); return; }
  if (target.dataset.managerTab) {
    document.querySelectorAll('.manager-tab').forEach(tab => tab.classList.toggle('active', tab === target));
    $('#manager-menu-panel').classList.toggle('hidden', target.dataset.managerTab !== 'menu');
    $('#manager-revenue-panel').classList.toggle('hidden', target.dataset.managerTab !== 'revenue');
    if (target.dataset.managerTab === 'revenue' && !$('#revenue-report').innerHTML) loadRevenue();
    return;
  }
  if (target.dataset.editMenu) { editMenuItem(target.dataset.editMenu); return; }
  if (target.dataset.deleteMenu) {
    try {
      const item = state.managementMenu.flatMap(category => category.items).find(candidate => candidate.id === Number(target.dataset.deleteMenu));
      if (!item) return;
      if (item.available) await api(`/api/management/menu/items/${item.id}`, { method: 'DELETE' });
      else await api(`/api/management/menu/items/${item.id}`, { method: 'PUT', body: JSON.stringify({ name: item.name, description: item.description, price: item.price, imageUrl: item.imageUrl, categoryId: item.categoryId }) });
      await refreshManagementMenu(true);
      state.menu = await api('/api/menu'); renderMenu();
      toast(item.available ? 'Đã ngừng bán món.' : 'Đã mở bán món.');
    } catch (error) { toast(error.message); }
    return;
  }
  if (target.dataset.invoice) { showInvoice(Number(target.dataset.invoice)); return; }
  if (target.dataset.payMethod && state.currentInvoice) {
    const orderId = state.currentInvoice.orderId;
    try {
      await api(`/api/management/orders/${orderId}/payment`, { method: 'POST', body: JSON.stringify({ method: target.dataset.payMethod }) });
      toast(target.dataset.payMethod === 'QR' ? 'QR giả lập đã thanh toán thành công.' : 'Đã xác nhận thanh toán tiền mặt.');
      await showInvoice(orderId); await refreshOrders();
    } catch (error) { toast(error.message); }
    return;
  }
  if (target.hasAttribute('data-print-invoice')) { window.print(); return; }
  if (target.dataset.accept) {
    try { await api(`/api/staff/orders/${target.dataset.accept}/accept`, { method: 'POST' }); toast('Đã tiếp nhận đơn.'); await refreshOrders(); }
    catch (error) { toast(error.message); }
    return;
  }
  if (target.dataset.dishStatus) {
    try {
      await api(`/api/kitchen/orders/${target.dataset.order}/items/${target.dataset.item}/status`, { method: 'PATCH', body: JSON.stringify({ status: target.dataset.dishStatus }) });
      toast(target.dataset.dishStatus === 'READY' ? 'Đã cập nhật món hoàn thành.' : 'Đã bắt đầu chế biến món.'); await refreshOrders();
    } catch (error) { toast(error.message); }
    return;
  }
  if (target.dataset.close === 'cart') { closeCart(); return; }
  if (target.dataset.close === 'track') { $('#track-modal').close(); window.clearInterval(state.trackingTimer); return; }
  if (target.dataset.close === 'login') { $('#login-modal').close(); return; }
  if (target.dataset.close === 'invoice') { $('#invoice-modal').close(); return; }
  if (target.classList.contains('text-button') && target.closest('#cart-empty')) { closeCart(); return; }
});

$('#scrim').addEventListener('click', closeCart);
$('#table-number').addEventListener('change', event => setTable(event.target.value));
$('#track-form').addEventListener('submit', event => { event.preventDefault(); trackOrder($('#tracking-code').value); showTrackModal(); });
$('#login-form').addEventListener('submit', async event => {
  event.preventDefault(); $('#login-error').textContent = '';
  try { await login($('#username').value.trim(), $('#password').value); $('#password').value = ''; }
  catch (error) { $('#login-error').textContent = error.message; }
});

$('#menu-item-form').addEventListener('submit', async event => {
  event.preventDefault();
  const id = $('#menu-edit-id').value;
  const body = JSON.stringify({ name: $('#menu-item-name').value, description: $('#menu-item-description').value,
    price: Number($('#menu-item-price').value), imageUrl: $('#menu-item-image').value, categoryId: Number($('#menu-item-category').value) });
  try {
    await api(id ? `/api/management/menu/items/${id}` : '/api/management/menu/items', { method: id ? 'PUT' : 'POST', body });
    resetMenuForm(); await refreshManagementMenu(true);
    state.menu = await api('/api/menu'); renderMenu();
    toast(id ? 'Đã cập nhật món ăn.' : 'Đã thêm món ăn.');
  } catch (error) { toast(error.message); }
});
$('#menu-cancel-edit').addEventListener('click', resetMenuForm);
$('#revenue-form').addEventListener('submit', event => { event.preventDefault(); loadRevenue(); });

async function start() {
  setTable(state.table);
  const today = new Date();
  $('#revenue-to').value = localDateInput(today);
  const monthAgo = new Date(today); monthAgo.setDate(monthAgo.getDate() - 29);
  $('#revenue-from').value = localDateInput(monthAgo);
  try {
    state.menu = await api('/api/menu');
    renderMenu(); renderCart();
  } catch (error) { $('#menu-grid').innerHTML = `<div class="loading-state">${escapeHtml(error.message)}. Kiểm tra kết nối máy chủ.</div>`; }
  const lastTracking = localStorage.getItem('restaurant-last-tracking');
  if (lastTracking) $('#tracking-code').value = lastTracking;
  await initializeAuth();
  window.setInterval(() => { if (state.identity && !$('#staff-view').classList.contains('hidden')) refreshOrders(); }, 2500);
}
start();
