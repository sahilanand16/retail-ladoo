// Seller dashboard: orders, customers, products and settings.
const TOKEN_KEY = 'mkhkl-admin-token';
const STATUSES = [['PLACED', 'Placed'], ['CONFIRMED', 'Confirmed'], ['PREPARING', 'Preparing'], ['OUT_FOR_DELIVERY', 'Out for Delivery'], ['DELIVERED', 'Delivered']];
let token = sessionStorage.getItem(TOKEN_KEY);
let tab = 'orders';
let orders = [];
let products = [];
let categories = [];
let editingId = null;
let lastOrdersJson = '';
let poll;

async function admin(path, opts = {}) {
  try {
    return await api('/api/admin' + path, { ...opts, headers: { 'X-Admin-Token': token } });
  } catch (e) {
    if (e.status === 401) showLogin();
    throw e;
  }
}

function showLogin() {
  token = null;
  sessionStorage.removeItem(TOKEN_KEY);
  clearInterval(poll);
  $$('dialog[open]').forEach((d) => d.close());
  $('#dashboard').hidden = true;
  $('#login').hidden = false;
}

async function showDashboard() {
  $('#login').hidden = true;
  $('#dashboard').hidden = false;
  lastOrdersJson = '';
  categories = await api('/api/categories');
  $('#pCat').innerHTML = categories.map((c) => `<option>${esc(c)}</option>`).join('');
  await openTab('orders');
  clearInterval(poll);
  poll = setInterval(() => { if (!document.hidden) refreshOrders().catch((e) => toast(e.message, true)); }, 15000);
}

async function loadStats() {
  const s = await admin('/stats');
  const card = (label, value) => `<div class="stat"><span>${label}</span><b>${value}</b></div>`;
  $('#stats').innerHTML = card('Total revenue', rupee(s.revenue)) + card('Delivered revenue', rupee(s.deliveredRevenue)) +
    card('Pending orders', s.pendingOrders) + card('Total orders', s.totalOrders) + card('Customers', s.customers);
}

async function openTab(name) {
  tab = name;
  $$('.tab').forEach((t) => t.setAttribute('aria-selected', t.dataset.tab === name));
  ['orders', 'customers', 'products', 'settings'].forEach((n) => ($('#tab-' + n).hidden = n !== name));
  await loadStats();
  if (name === 'orders') await refreshOrders();
  if (name === 'customers') await loadCustomers();
  if (name === 'products') await loadProducts();
  if (name === 'settings') await loadSettings();
}

// ---------- orders ----------
function customerWhatsApp(o) {
  const label = STATUSES.find(([k]) => k === o.status)[1];
  const msg = `Namaste ${o.customerName}, your Maa Ke Haath Ke Laddu order ${o.orderCode} (total Rs. ${o.total}) is now: ${label}.`;
  return `https://wa.me/91${o.phone}?text=${encodeURIComponent(msg)}`;
}

async function refreshOrders() {
  const list = await admin('/orders');
  const json = JSON.stringify(list);
  if (json === lastOrdersJson) return; // avoid re-drawing while a dropdown is open
  lastOrdersJson = json;
  orders = list;
  renderOrders();
  await loadStats();
}

function renderOrders() {
  $('#orderRows').innerHTML = orders.length ? orders.map((o) => `
    <tr>
      <td><b>${esc(o.orderCode)}</b><br><span class="note">${fmtDate(o.createdAt)}</span></td>
      <td>${esc(o.customerName)}<br>${esc(o.phone)}<br><span class="note">${esc(o.address)}</span></td>
      <td>${o.items.map((i) => `${esc(i.productName)} (${esc(i.variantLabel)}) × ${i.quantity}`).join('<br>')}${o.note ? `<br><span class="note">Note: ${esc(o.note)}</span>` : ''}</td>
      <td><b>${rupee(o.total)}</b><br><span class="note">${o.paymentMode === 'UPI' ? 'UPI' : 'Cash on Delivery'}</span></td>
      <td><select data-order="${o.id}" aria-label="Status of ${esc(o.orderCode)}">${STATUSES.map(([k, l]) => `<option value="${k}" ${k === o.status ? 'selected' : ''}>${l}</option>`).join('')}</select></td>
      <td><a class="btn btn-wa btn-sm" target="_blank" rel="noopener" href="${esc(customerWhatsApp(o))}">WhatsApp Customer</a></td>
    </tr>`).join('') : '<tr><td colspan="6">No orders yet. They will appear here as soon as customers order.</td></tr>';
}

// ---------- customers ----------
async function loadCustomers() {
  const list = await admin('/customers');
  $('#customerRows').innerHTML = list.length ? list.map((c) => `
    <tr><td>${esc(c.name)}</td><td>${esc(c.phone)}</td><td>${esc(c.address)}</td><td>${c.totalOrders}</td><td>${rupee(c.totalSpend)}</td><td>${fmtDate(c.lastOrderAt)}</td></tr>`).join('')
    : '<tr><td colspan="6">No customers yet.</td></tr>';
}

async function exportCsv() {
  const res = await fetch('/api/admin/customers/export', { headers: { 'X-Admin-Token': token } });
  if (res.status === 401) return showLogin();
  if (!res.ok) return toast('Export failed. Please try again.', true);
  const url = URL.createObjectURL(await res.blob());
  const a = document.createElement('a');
  a.href = url;
  a.download = 'customers.csv';
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

// ---------- products ----------
async function loadProducts() {
  products = await admin('/products');
  $('#productRows').innerHTML = products.map((p) => `
    <tr>
      <td><b>${esc(p.name)}</b></td>
      <td>${esc(p.category)}</td>
      <td>${p.variants.map((v) => `${esc(v.label)}: ${rupee(v.price)}`).join('<br>')}</td>
      <td><span class="badge ${p.inStock ? 'in' : 'out'}">${p.inStock ? 'In stock' : 'Out of stock'}</span></td>
      <td>
        <button type="button" class="btn btn-ghost btn-sm" data-edit="${p.id}">Edit</button>
        <button type="button" class="btn btn-ghost btn-sm" data-stock="${p.id}">${p.inStock ? 'Mark out of stock' : 'Mark in stock'}</button>
      </td>
    </tr>`).join('');
}

function variantRow(v = {}) {
  const row = document.createElement('div');
  row.className = 'variant-row';
  row.dataset.id = v.id || '';
  row.innerHTML = `
    <input aria-label="Label" placeholder="500g" value="${esc(v.label || '')}" required>
    <input aria-label="Weight in grams" type="number" min="1" placeholder="grams" value="${v.weightGrams || ''}" required>
    <input aria-label="Price in rupees" type="number" min="1" placeholder="price" value="${v.price || ''}" required>
    <button type="button" class="btn btn-ghost btn-sm">Remove</button>`;
  row.querySelector('button').addEventListener('click', () => row.remove());
  $('#variantRows').appendChild(row);
}

function openProduct(p) {
  editingId = p ? p.id : null;
  const form = $('#productForm');
  form.reset();
  $('#productTitle').textContent = p ? 'Edit product' : 'Add product';
  $('#productError').textContent = '';
  $('#variantRows').innerHTML = '';
  if (p) {
    ['name', 'category', 'description', 'ingredients', 'benefits', 'shelfLife', 'colorHex', 'imageUrl']
      .forEach((k) => (form.elements[k].value = p[k] || ''));
    form.elements.inStock.checked = p.inStock;
    p.variants.forEach(variantRow);
  } else {
    variantRow({ label: '500g', weightGrams: 500 });
    variantRow({ label: '1kg', weightGrams: 1000 });
  }
  $('#productDlg').showModal();
}

async function saveProduct(form) {
  const body = Object.fromEntries(new FormData(form));
  body.inStock = form.elements.inStock.checked;
  body.variants = $$('.variant-row').map((row) => {
    const [label, grams, price] = $$('input', row);
    return { id: row.dataset.id ? Number(row.dataset.id) : null, label: label.value, weightGrams: Number(grams.value), price: Number(price.value) };
  });
  try {
    await admin(editingId ? '/products/' + editingId : '/products', { method: editingId ? 'PUT' : 'POST', body });
    $('#productDlg').close();
    await loadProducts();
    toast('Product saved');
  } catch (e) { $('#productError').textContent = e.message; }
}

// ---------- settings ----------
async function loadSettings() {
  const s = await admin('/settings');
  const form = $('#settingsForm');
  ['whatsappNumber', 'upiId', 'freeDeliveryThreshold', 'deliveryFee'].forEach((k) => (form.elements[k].value = s[k]));
  form.elements.newPin.value = '';
}

// ---------- events ----------
$('#loginForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  $('#loginError').textContent = '';
  try {
    const res = await api('/api/admin/login', { method: 'POST', body: { pin: $('#pin').value } });
    token = res.token;
    sessionStorage.setItem(TOKEN_KEY, token);
    $('#pin').value = '';
    await showDashboard();
  } catch (err) { $('#loginError').textContent = err.message; }
});
$('#logout').addEventListener('click', async () => {
  try { await admin('/logout', { method: 'POST' }); } catch (e) { /* already logged out */ }
  showLogin();
});
$$('.tab').forEach((t) => t.addEventListener('click', () => openTab(t.dataset.tab).catch((e) => toast(e.message, true))));
$('#orderRows').addEventListener('change', async (e) => {
  const id = e.target.dataset.order;
  if (!id) return;
  try {
    await admin(`/orders/${id}/status`, { method: 'PATCH', body: { status: e.target.value } });
    toast('Status updated');
  } catch (err) { toast(err.message, true); }
  lastOrdersJson = '';
  refreshOrders().catch((err) => toast(err.message, true));
});
$('#exportCsv').addEventListener('click', () => exportCsv().catch((e) => toast(e.message, true)));
$('#addProduct').addEventListener('click', () => openProduct(null));
$('#addVariant').addEventListener('click', () => variantRow());
$('#productForm').addEventListener('submit', (e) => { e.preventDefault(); saveProduct(e.target); });
$('#productRows').addEventListener('click', async (e) => {
  const { edit, stock } = e.target.dataset;
  if (edit) openProduct(products.find((p) => p.id === Number(edit)));
  if (stock) {
    const p = products.find((x) => x.id === Number(stock));
    try {
      await admin(`/products/${p.id}/stock`, { method: 'PATCH', body: { inStock: !p.inStock } });
      await loadProducts();
    } catch (err) { toast(err.message, true); }
  }
});
$('#settingsForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const body = Object.fromEntries(new FormData(e.target));
  body.freeDeliveryThreshold = Number(body.freeDeliveryThreshold);
  body.deliveryFee = Number(body.deliveryFee);
  try {
    await admin('/settings', { method: 'PUT', body });
    e.target.elements.newPin.value = '';
    toast('Settings saved');
  } catch (err) { toast(err.message, true); }
});
document.addEventListener('click', (e) => { if (e.target.closest('[data-close]')) e.target.closest('dialog').close(); });

if (token) showDashboard().catch(() => showLogin());
