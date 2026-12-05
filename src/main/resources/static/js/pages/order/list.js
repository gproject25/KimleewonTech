// 11. 내 주문 목록 — GET /api/customer/orders
import { api, list } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, won, oid, orderBadge, orderTitle, productThumb, fmtDate, emptyHtml, errorHtml, pagerHtml, params, qs, go, options, ORDER_STATUS, ORDER_PERIOD } from '../../common/ui.js';

if (initLayout({ auth: true })) {
  const { keyword = '', status = '', period = 'THREE_MONTHS', sort = 'LATEST', page = '1' } = params();
  const form = $('#searchForm');
  form.elements.status.innerHTML = options(ORDER_STATUS, status, '전체 상태');
  form.elements.period.innerHTML = options(ORDER_PERIOD, period);
  form.elements.keyword.value = keyword;
  form.elements.sort.value = sort;
  const submit = () => go('/orders', Object.fromEntries(new FormData(form)));
  form.addEventListener('submit', (e) => { e.preventDefault(); submit(); });
  $$('select', form).forEach((s) => s.addEventListener('change', submit));

  try {
    const data = await api.orders({ keyword, status, period, sort, page, size: 10 });
    const arr = list(data);
    $('#orderList').innerHTML = arr.length
      ? `<div class="order-list">${arr.map((o) => `
          <a class="order-row card" href="/orders/${oid(o)}">
            ${o.orderItems?.length ? productThumb(o.orderItems[0], 'sm') : ''}
            <div style="flex:1"><div class="muted small">${fmtDate(o.createdAt)} · ${esc(o.orderNumber)}</div><div class="or-title">${esc(orderTitle(o))}</div></div>
            <div class="or-right"><b>${won(o.totalAmount)}</b>${orderBadge(o.status)}</div>
          </a>`).join('')}</div>`
      : emptyHtml(keyword || status ? '조건에 맞는 주문이 없어요' : `최근 ${ORDER_PERIOD[period] || ''} 동안 주문이 없어요`);
    $('#pager').innerHTML = pagerHtml(data, (p) => '/orders' + qs({ keyword, status, period, sort, page: p }));
  } catch (err) {
    $('#orderList').innerHTML = errorHtml(err);
  }
}
