// A2-1. 관리자 주문 상세 — GET /api/admin/orders/{orderId}, PATCH /api/admin/orders/{orderId}/status
// 응답: { order(주문 + items), customer, payment(없으면 null), refund(없으면 null) }
import {api} from '../../common/api.js';
import {initLayout} from '../../common/layout.js';
import {
    $,
    busy,
    confirmModal,
    errorHtml,
    esc,
    fmtDate,
    num,
    ORDER_STATUS,
    orderBadge,
    pathId,
    toast,
    won
} from '../../common/ui.js';

// 관리자 상태 변경은 한 단계씩 (서버 규칙과 같음, 서버가 최종 검증)
const NEXT_STATUS = {
    ORDERED: 'PREPARING',
    PREPARING: 'READY_TO_SHIP',
    READY_TO_SHIP: 'SHIPPING',
    SHIPPING: 'DELIVERED',
};
const PAYMENT_STATUS = {READY: '결제대기', PAID: '결제완료', CANCELLED: '결제취소', FAILED: '결제실패', REFUNDED: '환불완료'};

if (initLayout({admin: true})) {
    const root = $('#orderDetail');
    const orderId = pathId();
    load();

    async function load() {
        let d;
        try {
            d = await api.admin.order(orderId);
        } catch (err) {
            root.innerHTML = errorHtml(err);
            return;
        }
        render(d);
    }

    function render({order: o, customer: c, payment: p, refund: r}) {
        document.title = `${o.orderNumber} | 주문 상세`;
        const line = (label, value) => `<div class="line"><span class="muted">${label}</span><span>${value}</span></div>`;
        const next = o.nextStatus ?? NEXT_STATUS[o.status];

        root.innerHTML = `
      <div class="page-head"><h1>${esc(o.orderNumber)}</h1><span class="muted">${fmtDate(o.createdAt, true)}</span></div>
      <div class="split">
        <div>
          <div class="card">
            <h2>주문 상품</h2>
            ${(o.items || []).map((i) => `<div class="line"><span>${esc(i.productName)} × ${num(i.quantity)}</span><b>${won(i.subtotal ?? i.price * i.quantity)}</b></div>`).join('')}
            <div class="line total"><span>합계</span><b>${won(o.totalAmount)}</b></div>
            <h2 class="mt">배송지</h2>
            <p>${esc(o.shippingAddress || '-')}</p>
          </div>

          <div class="card mt">
            <h2>고객</h2>
            ${c ? `${line('이름', esc(c.name || '-'))}${line('이메일', esc(c.email || '-'))}${line('전화번호', esc(c.phone || '-'))}` : '<p class="muted">고객 정보가 없어요</p>'}
          </div>

          <div class="card mt">
            <h2>결제</h2>
            ${p ? `${line('상태', esc(PAYMENT_STATUS[p.status] || p.status))}${line('결제 금액', won(p.amount))}${line('결제 일시', fmtDate(p.approvedAt, true))}${line('포트원 결제 ID', `<span class="small">${esc(p.portonePaymentId || '-')}</span>`)}`
            : '<p class="muted">결제 내역이 없어요</p>'}
          </div>

          ${r ? `<div class="card mt">
            <h2>환불</h2>
            ${line('환불 금액', won(r.amount))}${line('환불 사유', esc(r.reason || '-'))}${line('환불 일시', fmtDate(r.refundedAt, true))}
          </div>` : ''}
        </div>

        <aside class="card summary">
          <div class="muted">상태</div>
          <div class="status-lg">${orderBadge(o.status)}</div>
          ${next
            ? `<button class="btn primary block" id="nextBtn">${esc(ORDER_STATUS[next] || next)}(으)로 변경</button>
               <p class="muted small">한 단계씩만 바꿀 수 있어요 (주문완료 → 상품준비중 → 배송준비중 → 배송중 → 배송완료)</p>`
            : '<p class="muted small">더 이상 바꿀 수 있는 상태가 없어요</p>'}
        </aside>
      </div>`;

        $('#nextBtn')?.addEventListener('click', async (e) => {
            const btn = e.currentTarget;
            if (!(await confirmModal({title: `${ORDER_STATUS[next]}(으)로 바꿀까요?`, ok: '변경'}))) return;
            busy(btn, async () => {
                try {
                    await api.admin.updateOrderStatus(orderId);
                    toast(`${ORDER_STATUS[next]}(으)로 바꿨어요`, 'success');
                    await load();
                } catch (err) {
                    toast(err.message, 'error'); // 409 INVALID_STATUS_CHANGE
                }
            });
        });
    }
}