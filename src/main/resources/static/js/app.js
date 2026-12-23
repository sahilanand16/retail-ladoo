// Storefront: catalogue, cart, checkout and order tracking.
const CART_KEY = 'mkhkl-cart';
const CATEGORIES = ['All', 'Desi Ghee Laddu', 'Gond ka Laddu', 'Methi ka Laddu', 'Family Combos'];
const STEPS = [['PLACED', 'Placed'], ['CONFIRMED', 'Confirmed'], ['PREPARING', 'Preparing'], ['OUT_FOR_DELIVERY', 'Out for Delivery'], ['DELIVERED', 'Delivered']];

const state = {
  category: 'All', q: '', sort: '',
  products: [],
  known: new Map(),   // id -> product, kept across filtering
  selected: new Map(), // productId -> variantId
  settings: { freeDeliveryThreshold: 999, deliveryFee: 60, upiId: '' },
  cart: loadCart(),
  detailId: null,
};

function loadCart() {
  try {
    const c = JSON.parse(localStorage.getItem(CART_KEY));
    return Array.isArray(c) ? c : [];
  } catch (e) { return []; }
}
function saveCart() {
  try { localStorage.setItem(CART_KEY, JSON.stringify(state.cart)); } catch (e) { /* private mode */ }
}

// ---------- catalogue ----------
let loadSeq = 0;
async function loadProducts() {
  const seq = ++loadSeq;
  const params = new URLSearchParams({ category: state.category, q: state.q, sort: state.sort });
  try {
    const list = await api('/api/products?' + params);
    if (seq !== loadSeq) return; // an older, slower request
    state.products = list;
    list.forEach((p) => state.known.set(p.id, p));
    renderGrid();
  } catch (e) {
    $('#grid').innerHTML = `<div class="empty">${esc(e.message)} Reload the page to try again.</div>`;
  }
}

function selectedVariant(p) {
  return p.variants.find((v) => v.id === state.selected.get(p.id)) || p.variants[0];
}

function visual(p, size = 120) {
  if (p.imageUrl) return `<img src="${esc(p.imageUrl)}" alt="${esc(p.name)}">`;
  return `<span class="laddu" style="--c:${esc(p.colorHex)};--size:${size}px" role="img" aria-label="${esc(p.name)}"></span>`;
}

function ratingHtml(p) {
  if (!p.reviewCount) return '<div class="rating"><span>No reviews yet</span></div>';
  return `<div class="rating" aria-label="${p.avgRating} out of 5">${stars(p.avgRating)}<span>${p.avgRating} (${p.reviewCount})</span></div>`;
}

function buyBlock(p) {
  const v = selectedVariant(p);
  const off = p.inStock ? '' : 'disabled';
  return `
    <div class="chips" role="group" aria-label="Weight">
      ${p.variants.map((x) => `<button type="button" class="chip" data-act="variant" data-vid="${x.id}" aria-pressed="${x.id === v.id}">${esc(x.label)}</button>`).join('')}
    </div>
    <div class="price">${rupee(v.price)} <small>/ ${esc(v.label)}</small></div>
    <p class="stock ${p.inStock ? '' : 'out'}">${p.inStock ? 'In stock' : 'Out of stock'}</p>
    <div class="actions">
      <button type="button" class="btn btn-add" data-act="add" ${off}>Add to Cart</button>
      <button type="button" class="btn btn-buy" data-act="buy" ${off}>Buy Now</button>
    </div>`;
}

function renderGrid() {
  if (!state.products.length) {
    $('#grid').innerHTML = '<div class="empty">No laddus match your search. Try another word or choose “All”.</div>';
    return;
  }
  $('#grid').innerHTML = state.products.map((p) => `
    <article class="card" data-pid="${p.id}">
      <button type="button" class="card-visual" data-act="detail" aria-label="View ${esc(p.name)}">${visual(p)}</button>
      <div class="card-body">
        <h3><button type="button" data-act="detail">${esc(p.name)}</button></h3>
        ${ratingHtml(p)}
        ${buyBlock(p)}
      </div>
    </article>`).join('');
}

function renderPills() {
  $('#pills').innerHTML = CATEGORIES.map((c) => `<button type="button" class="pill" data-cat="${esc(c)}" aria-pressed="${c === state.category}">${esc(c)}</button>`).join('');
}

// ---------- product detail ----------
function renderDetail() {
  const p = state.known.get(state.detailId);
  if (!p) return;
  const fact = (title, text) => (text ? `<div><h3>${title}</h3><p>${esc(text)}</p></div>` : '');
  $('#detailBody').innerHTML = `
    <div class="dlg-head"><h2>${esc(p.name)}</h2><button class="x" type="button" data-close aria-label="Close">×</button></div>
    <div data-pid="${p.id}">
      <div class="detail-top">${visual(p, 150)}<div>${ratingHtml(p)}${buyBlock(p)}</div></div>
      <p>${esc(p.description)}</p>
      <div class="facts">
        ${fact('Ingredients', p.ingredients)}
        ${fact('Health benefits', p.benefits)}
        ${fact('Shelf life', p.shelfLife)}
      </div>
      <h3>Customer reviews</h3>
      ${p.reviews.length ? p.reviews.map((r) => `<div class="review"><b>${esc(r.author)}</b><span class="rating">${stars(r.rating)}</span><p>${esc(r.comment)}</p></div>`).join('') : '<p class="note">Be the first to review this laddu.</p>'}
      <form id="reviewForm">
        <h3>Write a review</h3>
        <div class="field"><label for="rvName">Your name</label><input id="rvName" name="author" required maxlength="80"></div>
        <div class="field"><label for="rvRating">Rating</label><select id="rvRating" name="rating"><option value="5">5 stars</option><option value="4">4 stars</option><option value="3">3 stars</option><option value="2">2 stars</option><option value="1">1 star</option></select></div>
        <div class="field"><label for="rvText">Comment</label><textarea id="rvText" name="comment" maxlength="500"></textarea></div>
        <button class="btn btn-add" type="submit">Post review</button>
      </form>
    </div>`;
}

async function submitReview(form) {
  const f = new FormData(form);
  const p = state.known.get(state.detailId);
  try {
    await api(`/api/products/${p.id}/reviews`, { method: 'POST', body: { author: f.get('author'), rating: Number(f.get('rating')), comment: f.get('comment') } });
    state.known.set(p.id, await api('/api/products/' + p.id));
    renderDetail();
    await loadProducts();
    toast('Review posted');
  } catch (e) { toast(e.message, true); }
}

// ---------- cart ----------
function addToCart(p, v) {
  const line = state.cart.find((l) => l.variantId === v.id);
  if (line) line.qty = Math.min(line.qty + 1, 50);
  else state.cart.push({ variantId: v.id, productId: p.id, name: p.name, label: v.label, price: v.price, color: p.colorHex, qty: 1 });
  saveCart();
  renderCart();
}

function totals() {
  const subtotal = state.cart.reduce((s, l) => s + l.price * l.qty, 0);
  const fee = subtotal === 0 || subtotal >= state.settings.freeDeliveryThreshold ? 0 : state.settings.deliveryFee;
  return { subtotal, fee, total: subtotal + fee };
}

function renderCart() {
  $('#cartCount').textContent = state.cart.reduce((s, l) => s + l.qty, 0);
  if (!state.cart.length) {
    $('#cartBody').innerHTML = '<p class="note">Your cart is empty. Add a box of laddus to get started.</p>';
    $('#cartFoot').innerHTML = '';
    return;
  }
  const { subtotal, fee, total } = totals();
  const th = state.settings.freeDeliveryThreshold;
  const pct = th ? Math.min(100, Math.round((subtotal / th) * 100)) : 100;
  $('#cartBody').innerHTML = `
    <div class="ship">
      ${subtotal >= th ? '<b class="free">You have free delivery.</b>' : `Add <b>${rupee(th - subtotal)}</b> more for free delivery.`}
      <div class="bar" role="progressbar" aria-label="Progress to free delivery" aria-valuemin="0" aria-valuemax="100" aria-valuenow="${pct}"><i style="width:${pct}%"></i></div>
    </div>
    ${state.cart.map((l) => `
      <div class="line" data-vid="${l.variantId}">
        <span class="laddu" style="--c:${esc(l.color)}" aria-hidden="true"></span>
        <div class="line-info">
          <b>${esc(l.name)}</b><span>${esc(l.label)}, ${rupee(l.price)}</span><br>
          <span class="qty"><button type="button" data-qty="-1" aria-label="Decrease quantity">−</button><output>${l.qty}</output><button type="button" data-qty="1" aria-label="Increase quantity">+</button></span>
        </div>
        <div style="text-align:right"><div class="line-total">${rupee(l.price * l.qty)}</div><button type="button" class="rm" data-remove>Remove</button></div>
      </div>`).join('')}`;
  $('#cartFoot').innerHTML = `
    <div class="row"><span>Subtotal</span><span>${rupee(subtotal)}</span></div>
    <div class="row"><span>Delivery</span><span>${fee ? rupee(fee) : '<b class="free">FREE</b>'}</span></div>
    <div class="row total"><span>Total</span><span>${rupee(total)}</span></div>
    <button type="button" class="btn btn-buy" id="toCheckout" style="width:100%">Proceed to checkout</button>`;
}

function setDrawer(open) {
  $('#drawer').classList.toggle('open', open);
  $('#scrim').classList.toggle('open', open);
  if (open) $('#closeCart').focus();
}

/** Refresh saved cart lines with current prices and drop anything removed or out of stock. */
async function reconcileCart() {
  try {
    const all = await api('/api/products');
    all.forEach((p) => state.known.set(p.id, p));
    const byVariant = new Map();
    all.filter((p) => p.inStock).forEach((p) => p.variants.forEach((v) => byVariant.set(v.id, { p, v })));
    const before = state.cart.length;
    state.cart = state.cart.filter((l) => byVariant.has(l.variantId)).map((l) => {
      const { p, v } = byVariant.get(l.variantId);
      return { ...l, name: p.name, label: v.label, price: v.price, color: p.colorHex };
    });
    if (state.cart.length < before) toast('Some unavailable items were removed from your cart');
    saveCart();
    renderCart();
  } catch (e) { /* keep the cart; the server validates at checkout */ }
}

// ---------- checkout ----------
function renderCheckoutSummary() {
  const { subtotal, fee, total } = totals();
  $('#checkoutSum').innerHTML =
    state.cart.map((l) => `<div><span>${esc(l.name)} (${esc(l.label)}) × ${l.qty}</span><span>${rupee(l.price * l.qty)}</span></div>`).join('') +
    `<div><span>Subtotal</span><span>${rupee(subtotal)}</span></div>
     <div><span>Delivery</span><span>${fee ? rupee(fee) : 'FREE'}</span></div>
     <div class="total"><span>Total</span><span>${rupee(total)}</span></div>`;
}

async function openCheckout() {
  await reconcileCart();
  if (!state.cart.length) return;
  setDrawer(false);
  if ($('#detailDlg').open) $('#detailDlg').close();
  $('#checkoutError').textContent = '';
  renderCheckoutSummary();
  $('#checkoutDlg').showModal();
}

async function placeOrder(form) {
  const f = new FormData(form);
  const btn = $('#placeBtn');
  btn.disabled = true;
  btn.textContent = 'Placing order…';
  $('#checkoutError').textContent = '';
  try {
    const res = await api('/api/orders', {
      method: 'POST',
      body: {
        name: f.get('name'), phone: f.get('phone'), address: f.get('address'),
        paymentMode: f.get('paymentMode'), note: f.get('note'),
        items: state.cart.map((l) => ({ variantId: l.variantId, quantity: l.qty })),
      },
    });
    state.cart = [];
    saveCart();
    renderCart();
    form.reset();
    toggleUpi();
    $('#checkoutDlg').close();
    showSuccess(res);
  } catch (e) {
    $('#checkoutError').textContent = e.message;
  } finally {
    btn.disabled = false;
    btn.textContent = 'Place order';
  }
}

function showSuccess({ order, whatsappUrl }) {
  const upi = order.paymentMode === 'UPI'
    ? `<div class="upi-box">Pay ${rupee(order.total)} to <code>${esc(state.settings.upiId)}</code><button type="button" class="btn btn-ghost btn-sm" data-copy="${esc(state.settings.upiId)}">Copy UPI ID</button></div>`
    : `<p>Please keep ${rupee(order.total)} ready for Cash on Delivery.</p>`;
  $('#successBody').innerHTML = `
    <div class="dlg-head"><h2>Order placed</h2><button class="x" type="button" data-close aria-label="Close">×</button></div>
    <p>Your Order ID is</p>
    <div class="success-id">${esc(order.orderCode)}</div>
    ${upi}
    <p>Send the order on WhatsApp so we can confirm it.</p>
    <div class="actions">
      <a class="btn btn-wa" href="${esc(whatsappUrl)}" target="_blank" rel="noopener">Confirm Order on WhatsApp</a>
      <button type="button" class="btn btn-ghost" data-track="${esc(order.orderCode)}">Track this order</button>
    </div>`;
  $('#successDlg').showModal();
}

function toggleUpi() {
  $('#upiBox').hidden = $('input[name="paymentMode"]:checked').value !== 'UPI';
}

// ---------- tracking ----------
function trackCard(o) {
  const now = STEPS.findIndex(([k]) => k === o.status);
  return `
    <div class="track-card">
      <h3>${esc(o.orderCode)}</h3>
      <div class="note">Placed ${fmtDate(o.createdAt)}, ${o.paymentMode === 'UPI' ? 'UPI' : 'Cash on Delivery'}, total ${rupee(o.total)}</div>
      <ol class="steps">${STEPS.map(([, label], i) => `<li class="${i <= now ? 'done' : ''} ${i === now ? 'now' : ''}" ${i === now ? 'aria-current="step"' : ''}>${label}</li>`).join('')}</ol>
      <div>${o.items.map((i) => `${esc(i.productName)} (${esc(i.variantLabel)}) × ${i.quantity}`).join('<br>')}</div>
    </div>`;
}

let trackTimer;
async function track(q, quiet = false) {
  if (!quiet) $('#trackResults').innerHTML = '<p class="note">Searching…</p>';
  try {
    const list = await api('/api/orders/track?q=' + encodeURIComponent(q));
    $('#trackResults').innerHTML = list.length ? list.map(trackCard).join('') : '<p class="note">No order found. Check the Order ID or mobile number.</p>';
    clearInterval(trackTimer);
    if (list.length) trackTimer = setInterval(() => ($('#trackDlg').open ? track(q, true) : clearInterval(trackTimer)), 20000);
  } catch (e) {
    if (!quiet) $('#trackResults').innerHTML = `<p class="form-error">${esc(e.message)}</p>`;
  }
}

function openTrack(code) {
  if ($('#successDlg').open) $('#successDlg').close();
  $('#trackDlg').showModal();
  if (code) { $('#trackInput').value = code; track(code); }
}

// ---------- events ----------
function productClick(e) {
  const btn = e.target.closest('[data-act]');
  if (!btn) return;
  const holder = btn.closest('[data-pid]');
  const p = state.known.get(Number(holder.dataset.pid));
  const act = btn.dataset.act;
  if (act === 'variant') {
    state.selected.set(p.id, Number(btn.dataset.vid));
    renderGrid();
    if ($('#detailDlg').open) renderDetail();
  } else if (act === 'detail') {
    state.detailId = p.id;
    renderDetail();
    $('#detailDlg').showModal();
  } else if (act === 'add') {
    addToCart(p, selectedVariant(p));
    toast('Added to cart');
  } else if (act === 'buy') {
    addToCart(p, selectedVariant(p));
    openCheckout();
  }
}

$('#grid').addEventListener('click', productClick);
$('#detailBody').addEventListener('click', productClick);
$('#detailBody').addEventListener('submit', (e) => { e.preventDefault(); submitReview(e.target); });
$('#pills').addEventListener('click', (e) => {
  const b = e.target.closest('[data-cat]');
  if (!b) return;
  state.category = b.dataset.cat;
  renderPills();
  loadProducts();
});
$('#search').addEventListener('input', debounce((e) => { state.q = e.target.value; loadProducts(); }, 250));
$('#sort').addEventListener('change', (e) => { state.sort = e.target.value; loadProducts(); });
$('#cartBtn').addEventListener('click', () => setDrawer(true));
$('#closeCart').addEventListener('click', () => setDrawer(false));
$('#scrim').addEventListener('click', () => setDrawer(false));
document.addEventListener('keydown', (e) => { if (e.key === 'Escape') setDrawer(false); });
$('#cartBody').addEventListener('click', (e) => {
  const row = e.target.closest('[data-vid]');
  if (!row) return;
  const line = state.cart.find((l) => l.variantId === Number(row.dataset.vid));
  if (e.target.dataset.qty) line.qty = Math.min(50, line.qty + Number(e.target.dataset.qty));
  else if (e.target.dataset.remove !== undefined) line.qty = 0;
  else return;
  state.cart = state.cart.filter((l) => l.qty > 0);
  saveCart();
  renderCart();
});
$('#cartFoot').addEventListener('click', (e) => { if (e.target.id === 'toCheckout') openCheckout(); });
document.addEventListener('click', (e) => {
  if (e.target.closest('[data-close]')) e.target.closest('dialog').close();
  const copy = e.target.closest('[data-copy]');
  if (copy) copyText(copy.dataset.copy);
  const t = e.target.closest('[data-track]');
  if (t) openTrack(t.dataset.track);
});
$('#checkoutForm').addEventListener('submit', (e) => { e.preventDefault(); placeOrder(e.target); });
$('#checkoutForm').addEventListener('change', toggleUpi);
$('#copyUpi').addEventListener('click', () => copyText(state.settings.upiId));
$('#trackBtn').addEventListener('click', () => openTrack());
$('#trackForm').addEventListener('submit', (e) => { e.preventDefault(); track($('#trackInput').value.trim()); });

// ---------- start ----------
(async function init() {
  renderPills();
  renderCart();
  try {
    state.settings = await api('/api/settings');
  } catch (e) { toast(e.message, true); }
  $('#upiId').textContent = state.settings.upiId;
  $('#strip').textContent = `Free delivery on orders of ${rupee(state.settings.freeDeliveryThreshold)} and above. Pay by UPI or Cash on Delivery.`;
  await loadProducts();
  await reconcileCart();
})();
