// A2. 주문 관리 — GET /api/admin/orders, PATCH /api/admin/orders/{orderId}/status
import { api, list } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, won, oid, orderBadge, fmtDate, emptyHtml, errorHtml, pagerHtml, params, qs, go, options, toast, busy, ORDER_STATUS } from '../../common/ui.js';

if (initLayout({ admin: true })) {
  const { keyword = '', status = '', page = '1' } = params();
  const form = $('#searchForm');
  form.elements.keyword.value = keyword;
  form.elements.status.innerHTML = options(ORDER_STATUS, status, '전체 상태');
  const submit = () => go('/admin/orders', Object.fromEntries(new FormData(form)));
  form.onsubmit = (e) => { e.preventDefault(); submit(); };
  form.elements.status.onchange = submit;

  async function load() {
    try {
      const data = await api.admin.orders({ keyword, status, page, size: 20 });
      const arr = list(data);
      $('#orderTable').innerHTML = arr.length ? `
        <div class="card table-card"><table>
          <thead><tr><th>주문번호</th><th>회원</th><th>주문일</th><th class="r">금액</th><th>상태</th><th class="r">상태 변경</th></tr></thead>
          <tbody>${arr.map((o) => `<tr>
            <td><b>${esc(o.orderNumber)}</b></td>
            <td>${esc(o.userEmail || '')}</td>
            <td>${fmtDate(o.createdAt, true)}</td>
            <td class="r">${won(o.totalAmount)}</td>
            <td>${orderBadge(o.status)}</td>
            <td class="r">${o.nextStatus ? `<button class="btn sm" data-id="${oid(o)}" data-next="${esc(o.nextStatus)}">→ ${esc(ORDER_STATUS[o.nextStatus] || o.nextStatus)}</button>` : '<span class="muted small">-</span>'}</td>
          </tr>`).join('')}</tbody></table></div>
        <p class="muted small">한 단계씩만 바꿀 수 있어요 (주문완료 → 상품준비중 → 배송준비중 → 배송중 → 배송완료)</p>`
        : emptyHtml('주문이 없어요');
      $('#pager').innerHTML = pagerHtml(data, (p) => '/admin/orders' + qs({ keyword, status, page: p }));
      $$('[data-next]').forEach((b) => (b.onclick = () => busy(b, async () => {
        try { await api.admin.updateOrderStatus(b.dataset.id, b.dataset.next); toast(`${ORDER_STATUS[b.dataset.next]}(으)로 바꿨어요`, 'success'); await load(); }
        catch (err) { toast(err.message, 'error'); } // 409 INVALID_STATUS_CHANGE
      })));
    } catch (err) {
      $('#orderTable').innerHTML = errorHtml(err);
    }
  }
  load();
}
