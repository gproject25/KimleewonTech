// 7·12·14. 주문 상세 — GET /api/customer/orders/{orderId}
// 버튼은 서버의 refundable · cancellable · addressEditable로 표시 (명세)
// 결제하기는 아직 미구현 안내만 띄움 (환불은 POST /api/customer/payments/refunds)
import {api} from '../../common/api.js';
import {initLayout} from '../../common/layout.js';
import {
    $,
    busy,
    clearErrors,
    confirmModal,
    errorHtml,
    esc,
    field,
    fmtDate,
    modal,
    notImplemented,
    num,
    oid,
    orderBadge,
    pathId,
    productThumb,
    setFieldError,
    toast,
    won,
} from '../../common/ui.js';

if (initLayout({auth: true})) {
    const root = $('#orderDetail');
    load();

    async function load() {
        let o;
        try {
            o = await api.order(pathId());
        } catch (err) {
            root.innerHTML = errorHtml(err);
            return;
        }
        render(o);
    }

    function render(o) {
        document.title = `${o.orderNumber} | KimleewonTech`;
        const s = o.status;
        const actions = [];
        if (o.cancellable) actions.push('<div class="btn-row"><button class="btn primary" id="payBtn">결제하기</button><button class="btn" id="cancelBtn">주문 취소</button></div>');
        if (o.refundable) actions.push('<button class="btn primary block" id="refundBtn">환불 요청</button>');
        if (o.addressEditable) actions.push('<button class="btn block" id="addrBtn">배송지 변경</button>');
        const when = (label, v) => (v ? `<div class="line"><span class="muted">${label}</span><span>${fmtDate(v, true)}</span></div>` : '');

        root.innerHTML = `
      <div class="page-head"><h1>${esc(o.orderNumber)}</h1><span class="muted">${fmtDate(o.createdAt, true)}</span></div>
      <div class="split">
        <div class="card">
          <h2>주문 상품</h2>
          ${(o.orderItems || []).map((l) => `<div class="line">${productThumb(l, 'sm')}<span style="flex:1"><a class="link-quiet" href="/products/${l.productId}">${esc(l.productName)}</a> × ${num(l.quantity)}</span><b>${won(l.unitPrice * l.quantity)}</b></div>`).join('')}
          <div class="line total"><span>합계</span><b>${won(o.totalAmount)}</b></div>
          <h2 class="mt">배송지</h2>
          <p>${esc(o.shippingAddress || '-')}</p>
        </div>
        <aside class="card summary">
          <div class="muted">상태</div>
          <div class="status-lg">${orderBadge(s)}</div>
          ${s === 'PENDING_PAYMENT' ? '<p class="muted small">아직 결제되지 않은 주문이에요. 30분 안에 결제하지 않으면 자동으로 만료돼요</p>' : ''}
          ${s === 'EXPIRED' ? '<p class="muted small">결제기한(30분)이 지나 자동으로 취소됐어요. 재고는 복구됐어요</p>' : ''}
          ${s === 'CANCELLED' ? '<p class="muted small">취소된 주문이에요. 재고는 복구됐어요</p>' : ''}
          ${s === 'REFUNDED' ? `<div class="line"><span class="muted">환불 금액</span><b>${won(o.refundAmount ?? o.totalAmount)}</b></div>` : ''}
          ${when('결제', o.paidAt)}${when('환불', o.refundedAt)}${when('취소', o.cancelledAt)}
          ${actions.join('')}
          ${o.cancellable ? '<p class="notice small">⚠ 이 화면의 결제하기는 아직 준비 중이에요</p>' : ''}
        </aside>
      </div>`;

        $('#payBtn')?.addEventListener('click', () => notImplemented('결제', '이 주문은 결제대기 상태로 남아 있어요.'));

        // 환불 요청: 사유(필수) 입력 → POST /api/customer/payments/refunds → 다시 조회
        $('#refundBtn')?.addEventListener('click', () => {
            const m = modal(`
        <h2>환불 요청</h2>
        <p class="muted">${won(o.totalAmount)}이 결제 수단으로 환불되고 주문은 환불완료로 바뀌어요</p>
        <form id="refundForm" novalidate>${field('reason', '환불 사유', {ph: '예: 단순 변심'})}
          <div class="modal-actions"><button class="btn danger">환불 요청</button><button type="button" class="btn" data-close>취소</button></div>
        </form>`);
            const rf = $('#refundForm', m.el);
            rf.onsubmit = (e) => {
                e.preventDefault();
                clearErrors(rf);
                const reason = rf.elements.reason.value.trim();
                if (!reason) return setFieldError(rf.elements.reason, '환불 사유를 입력해 주세요');
                if (reason.length > 255) return setFieldError(rf.elements.reason, '환불 사유는 255자 이하로 입력해 주세요');
                busy($('.btn.danger', rf), async () => {
                    try {
                        await api.refund(oid(o), reason);
                        m.close();
                        toast('환불했어요', 'success');
                        load();
                    } catch (err) {
                        setFieldError(rf.elements.reason, err.message); // 409 NOT_REFUNDABLE · 502 PAYMENT_CANCEL_FAILED
                    }
                });
            };
        });

        $('#cancelBtn')?.addEventListener('click', async () => {
            if (!(await confirmModal({title: '주문을 취소할까요?', body: '취소하면 재고가 복구돼요', ok: '주문 취소', danger: true}))) return;
            try {
                await api.cancelOrder(oid(o));
                toast('주문을 취소했어요');
                load();
            } catch (err) {
                toast(err.message, 'error');
            }
        });

        $('#addrBtn')?.addEventListener('click', () => {
            const m = modal(`
        <h2>배송지 변경</h2>
        <form id="addrForm" novalidate>${field('shippingAddress', '새 배송지', {value: o.shippingAddress || ''})}
          <div class="modal-actions"><button class="btn primary">저장</button><button type="button" class="btn" data-close>취소</button></div>
        </form>`);
            const af = $('#addrForm', m.el);
            af.onsubmit = (e) => {
                e.preventDefault();
                clearErrors(af);
                const address = af.elements.shippingAddress.value.trim();
                if (!address || address.length > 255) return setFieldError(af.elements.shippingAddress, '배송지를 1~255자로 입력해 주세요');
                busy($('.btn.primary', af), async () => {
                    try {
                        await api.changeAddress(oid(o), address);
                        m.close();
                        toast('배송지를 바꿨어요', 'success');
                        load();
                    } catch (err) {
                        setFieldError(af.elements.shippingAddress, err.message);
                    } // 409 NOT_EDITABLE
                });
            };
        });
    }
}