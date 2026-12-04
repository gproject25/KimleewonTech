// A1. 매출 대시보드 — GET /api/admin/dashboards?from&to
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, esc, won, num, emptyHtml, errorHtml, toast, params, go } from '../../common/ui.js';

const day = (n) => new Date(Date.now() - n * 86400000).toLocaleDateString('sv-SE');

if (initLayout({ admin: true })) {
  const { from = day(29), to = day(0) } = params();
  const form = $('#rangeForm');
  form.elements.from.value = from;
  form.elements.to.value = to;
  form.onsubmit = (e) => {
    e.preventDefault();
    const v = Object.fromEntries(new FormData(form));
    if (!v.from || !v.to) return toast('기간을 입력해 주세요', 'error');
    if (v.from > v.to) return toast('시작일이 종료일보다 늦어요', 'error');
    if (new Date(v.to) - new Date(v.from) > 366 * 86400000) return toast('기간은 최대 1년이에요', 'error');
    go('/admin/dashboard', v);
  };

  try {
    const d = await api.admin.dashboard(from, to);
    const daily = d.daily || [];
    const max = Math.max(1, ...daily.map((x) => Math.abs(x.salesAmount)));
    $('#dashboard').innerHTML = `
      <div class="stats">
        <div class="stat card"><span>매출</span><b>${won(d.salesAmount)}</b><small class="muted">결제 ${won(d.paidAmount)} − 환불 ${won(d.refundAmount)}</small></div>
        <div class="stat card"><span>결제된 주문</span><b>${num(d.orderCount)}건</b></div>
        <div class="stat card"><span>환불</span><b>${num(d.refundCount)}건</b></div>
      </div>
      <div class="card">
        <h2>일별 매출</h2>
        ${daily.length ? `
          <div class="bars">${daily.map((x) => `<div class="bar ${x.salesAmount < 0 ? 'neg' : ''}" style="--v:${Math.abs(x.salesAmount) / max}" title="${esc(x.date)} · ${won(x.salesAmount)} · 주문 ${num(x.orderCount)}건"></div>`).join('')}</div>
          <div class="bars-axis muted small"><span>${esc(daily[0].date)}</span><span>${esc(daily[daily.length - 1].date)}</span></div>`
          : emptyHtml('기간 안에 매출이 없어요')}
        <p class="muted small">매출 = 결제 금액 − 환불 금액 · 막대에 마우스를 올리면 금액이 보여요</p>
      </div>`;
  } catch (err) {
    $('#dashboard').innerHTML = errorHtml(err); // 400 DASHBOARD_PERIOD_INVALID 등
  }
}
