// 5. 장바구니 — GET /api/customer/carts/me, PATCH · DELETE /api/customer/carts/me/items/{cartItemId}
import {api} from '../../common/api.js';
import {initLayout} from '../../common/layout.js';
import {$, $$, busy, cid, emptyHtml, errorHtml, esc, go, productThumb, toast, won} from '../../common/ui.js';

if (initLayout({auth: true})) {
    const body = $('#cartBody');
    let items = [];
    let selected = null;

    async function load() {
        try {
            const data = await api.cart();
            items = data?.cartItems || [];
            const buyable = items.filter((i) => !i.soldOut).map(cid);
            selected = selected ? new Set([...selected].filter((id) => buyable.includes(id))) : new Set(buyable);
            render();
        } catch (err) {
            body.innerHTML = errorHtml(err);
        }
    }

    function render() {
        if (!items.length) {
            body.innerHTML = emptyHtml('장바구니가 비어 있어요', '<a class="btn primary" href="/products">상품 보러 가기</a>');
            return;
        }
        // 선택 합계 = 체크한 항목의 subtotal 합 (명세)
        const total = items.filter((i) => selected.has(cid(i))).reduce((s, i) => s + Number(i.subtotal ?? i.price * i.quantity), 0);
        const allOn = items.every((i) => selected.has(cid(i)) || i.soldOut);
        body.innerHTML = `
      <div class="split">
        <div class="card list-card">
          <label class="check-all"><input type="checkbox" id="checkAll" ${allOn ? 'checked' : ''}> 전체 선택</label>
          ${items.map(row).join('')}
        </div>
        <aside class="card summary">
          <div class="muted">선택 합계 (${selected.size}개)</div>
          <div class="price-lg">${won(total)}</div>
          <button class="btn primary block lg" id="orderBtn" ${selected.size ? '' : 'disabled'}>주문하기</button>
          <p class="muted small">체크한 상품만 주문돼요</p>
        </aside>
      </div>`;

        $('#checkAll').onchange = (e) => {
            selected = new Set(e.target.checked ? items.filter((i) => !i.soldOut).map(cid) : []);
            render();
        };
        $$('.cart-row', body).forEach((r) => {
            const id = Number(r.dataset.id);
            const it = items.find((i) => cid(i) === id);
            $('.sel', r).onchange = (e) => {
                e.target.checked ? selected.add(id) : selected.delete(id);
                render();
            };
            $$('.stepper button', r).forEach((b) => (b.onclick = () => busy(b, async () => {
                try {
                    await api.updateCart(id, it.quantity + Number(b.dataset.d));
                    await load();
                } catch (err) {
                    toast(err.message, 'error');
                }
            })));
            $('.del', r).onclick = (e) => busy(e.currentTarget, async () => {
                try {
                    await api.removeCart(id);
                    selected.delete(id);
                    await load();
                } catch (err) {
                    toast(err.message, 'error');
                }
            });
        });
        $('#orderBtn').onclick = () => {
            sessionStorage.setItem('kt.checkout', JSON.stringify([...selected]));
            go('/checkout');
        };
    }

    const row = (i) => `
    <div class="cart-row ${i.soldOut ? 'off' : ''}" data-id="${cid(i)}">
      <input type="checkbox" class="sel" ${selected.has(cid(i)) ? 'checked' : ''} ${i.soldOut ? 'disabled' : ''}>
      <a class="cr-thumb" href="/products/${i.productId}">${productThumb({
        productId: i.productId,
        name: i.productName,
        imageUrl: i.imageUrl
    }, 'sm')}</a>
      <div class="cr-name"><a href="/products/${i.productId}">${esc(i.productName)}</a>${i.soldOut ? ' <span class="badge gray">품절</span>' : ''}<div class="muted small">${won(i.price)}</div></div>
      <div class="stepper sm"><button data-d="-1" ${i.quantity <= 1 ? 'disabled' : ''}>−</button><input value="${i.quantity}" readonly><button data-d="1">+</button></div>
      <div class="cr-sum">${won(i.subtotal ?? i.price * i.quantity)}</div>
      <button class="icon-btn del" title="빼기" aria-label="빼기">✕</button>
    </div>`;

    load();
}