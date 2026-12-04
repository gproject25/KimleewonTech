// 4. 상품 상세 — GET /api/customer/products/{productId}, 담기 POST /api/customer/carts/me/items
import { api, auth } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, won, pid, isSoldOut, productThumb, errorHtml, toast, go, busy, pathId } from '../../common/ui.js';

if (initLayout()) {
  const root = $('#productDetail');
  try {
    const p = await api.product(pathId());
    render(p);
  } catch (err) {
    root.innerHTML = errorHtml(err);
  }

  function render(p) {
    document.title = `${p.name} | KimleewonTech`;
    const sold = isSoldOut(p) || p.stock === 0;
    const admin = auth.isAdmin();
    const stockText = sold ? '품절' : p.stock != null && p.stock <= 5 ? `${p.stock}개 남음` : '재고 있음';
    root.innerHTML = `
      <section class="detail card">
        ${productThumb(p, 'lg')}
        <div class="detail-info">
          <h1>${esc(p.name)}</h1>
          <div class="price-lg">${won(p.price)}</div>
          <p class="stock ${sold ? 'out' : p.stock <= 5 ? 'low' : ''}">${stockText}</p>
          ${p.description ? `<p class="muted desc">${esc(p.description)}</p>` : ''}
          <div class="qty-row">
            <span>수량</span>
            <div class="stepper"><button type="button" data-d="-1" ${sold ? 'disabled' : ''}>−</button><input id="qty" value="1" inputmode="numeric" ${sold ? 'disabled' : ''}><button type="button" data-d="1" ${sold ? 'disabled' : ''}>+</button></div>
          </div>
          <button class="btn primary block lg" id="addBtn" ${sold || admin ? 'disabled' : ''}>${sold ? '품절' : '장바구니 담기'}</button>
          ${admin ? '<p class="muted small">관리자 계정은 상품을 구매할 수 없어요</p>' : ''}
        </div>
      </section>`;

    const qty = $('#qty');
    const max = Math.max(1, p.stock || 99);
    const clamp = (v) => Math.min(max, Math.max(1, Number(v) || 1));
    $$('.stepper button', root).forEach((b) => (b.onclick = () => (qty.value = clamp(Number(qty.value) + Number(b.dataset.d)))));
    qty.onchange = () => (qty.value = clamp(qty.value));

    $('#addBtn').onclick = (e) => busy(e.currentTarget, async () => {
      if (!auth.isLoggedIn()) {
        sessionStorage.setItem('afterLogin', location.pathname);
        return go('/login');
      }
      try {
        await api.addCart(pid(p), clamp(qty.value));
        toast('장바구니에 담았어요', 'success', { label: '장바구니 보기', href: '/cart' });
      } catch (err) {
        toast(err.message, 'error'); // 409 OUT_OF_STOCK 등
      }
    });
  }
}
