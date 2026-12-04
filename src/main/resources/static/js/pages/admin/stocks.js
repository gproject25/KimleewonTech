// A4. 재고 관리 — GET /api/admin/products?stockLte&sort=STOCK_ASC, PATCH /api/admin/products/{productId}/stocks
import { api, list } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, num, pid, productBadge, emptyHtml, errorHtml, pagerHtml, params, qs, toast, busy } from '../../common/ui.js';

const FILTERS = { all: null, low: 5, soldout: 0 }; // 5 → 부족, 0 → 품절 (명세)

if (initLayout({ admin: true })) {
  const { filter = 'all', page = '1' } = params();
  $$('#stockFilter a').forEach((a) => a.classList.toggle('on', a.dataset.f === filter));

  async function load() {
    try {
      const data = await api.admin.products({ stockLte: FILTERS[filter], sort: 'STOCK_ASC', page, size: 20 });
      const arr = list(data);
      $('#stockTable').innerHTML = arr.length ? `
        <div class="card table-card"><table>
          <thead><tr><th>상품</th><th>상태</th><th class="r">현재 재고</th><th class="r">재고 변경</th></tr></thead>
          <tbody>${arr.map((p) => `<tr>
            <td><b>${esc(p.name)}</b></td>
            <td>${productBadge(p.status)}</td>
            <td class="r ${p.stock === 0 ? 'text-red' : p.stock <= 5 ? 'text-amber' : ''}">${num(p.stock)}</td>
            <td class="r nowrap"><input class="stock-input" type="number" min="0" value="${p.stock}" data-id="${pid(p)}"> <button class="btn sm" data-save="${pid(p)}">저장</button></td>
          </tr>`).join('')}</tbody></table></div>
        <p class="muted small">재고 적은 순 · 재고가 0보다 커지면 품절(SOLDOUT) → 판매중(ON_SALE) 자동, 판매중인데 0이 되면 자동 품절 (판매중단은 그대로)</p>`
        : emptyHtml('해당하는 상품이 없어요');
      $('#pager').innerHTML = pagerHtml(data, (p) => '/admin/stocks' + qs({ filter, page: p }));
      $$('[data-save]').forEach((b) => (b.onclick = () => busy(b, async () => {
        const input = $(`.stock-input[data-id="${b.dataset.save}"]`);
        const v = Number(input.value);
        if (input.value === '' || !Number.isInteger(v) || v < 0) return toast('재고는 0 이상의 정수예요', 'error');
        try { await api.admin.updateStock(b.dataset.save, v); toast('재고를 저장했어요', 'success'); await load(); }
        catch (err) { toast(err.message, 'error'); }
      })));
    } catch (err) {
      $('#stockTable').innerHTML = errorHtml(err);
    }
  }
  load();
}
