// 6·8·9. 주문서 — 주문 생성 → PortOne 결제창 → 결제 확인
import {api} from '../../common/api.js';
import {initLayout} from '../../common/layout.js';
import {
    $,
    busy,
    cid,
    clearErrors,
    errorHtml,
    esc,
    flash,
    go,
    num,
    oid,
    setFieldError,
    showServerErrors,
    toast,
    won
} from '../../common/ui.js';

if (initLayout({auth: true})) {
    let ids = [];
    try {
        ids = JSON.parse(sessionStorage.getItem('kt.checkout') || '[]');
    } catch {
    }
    if (!ids.length) go('/cart', null, {replace: true});
    else load();

    async function load() {
        let items;
        try {
            items = ((await api.cart())?.cartItems || []).filter((i) => ids.includes(cid(i)));
        } catch (err) {
            $('#checkoutItems').innerHTML = errorHtml(err);
            return;
        }
        if (!items.length) return go('/cart', null, {replace: true});

        const sub = (i) => Number(i.subtotal ?? i.price * i.quantity);
        $('#checkoutItems').innerHTML = items
            .map((i) => `<div class="line"><span>${esc(i.productName)} × ${num(i.quantity)}</span><b>${won(sub(i))}</b></div>`).join('');
        $('#checkoutTotal').textContent = won(items.reduce((s, i) => s + sub(i), 0));

        const f = $('#checkoutForm');
        f.addEventListener('submit', (e) => e.preventDefault());
        const payBtn = $('#payBtn');
        payBtn.disabled = false;
        payBtn.onclick = () => busy(payBtn, async () => {
            clearErrors(f);
            const address = f.elements.shippingAddress.value.trim();
            if (!address) return setFieldError(f.elements.shippingAddress, '배송지를 입력해 주세요');
            if (address.length > 255) return setFieldError(f.elements.shippingAddress, '배송지는 255자 이하예요');

            // 1) 주문 생성: 재고 차감 + 결제 READY, portonePaymentId 발급
            let order;
            try {
                order = await api.createOrder(ids, address); // { orderId, orderNumber, totalAmount, status, portonePaymentId }
            } catch (err) {
                if (!showServerErrors(f, err)) toast(err.message, 'error'); // 409 OUT_OF_STOCK
                return;
            }
            sessionStorage.removeItem('kt.checkout');

            // PortOne 설정 전: 주문만 결제대기로 만들고 끝 (키 넣으면 자동으로 결제창 흐름으로)
            const {storeId, channelKey} = document.body.dataset;
            if (!storeId || !channelKey || typeof PortOne === 'undefined') {
                flash('주문이 결제대기로 저장됐어요 (결제 설정 전이라 결제창은 생략)');
                return go(`/orders/${oid(order)}`);
            }

            // 2) PortOne 결제창 (금액 · ID는 서버가 준 값 그대로)
            let res;
            try {
                const me = await api.me(); // KG이니시스는 구매자 정보 필요
                res = await PortOne.requestPayment({
                    storeId,
                    channelKey,
                    paymentId: order.portonePaymentId,
                    orderName: `주문 ${order.orderNumber}`,
                    totalAmount: order.totalAmount,
                    currency: 'CURRENCY_KRW',
                    payMethod: 'CARD',
                    customer: {fullName: me.name, phoneNumber: me.phone, email: me.email},
                });
            } catch (err) {
                res = {code: 'SDK_ERROR', message: err?.message};
            }

            // 창을 닫았거나 PG 오류 → confirm 부르지 않음 (주문은 결제대기로 남고 30분 뒤 자동 만료) ★
            if (res?.code !== undefined) {
                flash(res.message || '결제가 완료되지 않았어요. 주문은 결제대기로 남아 있어요');
                return go(`/orders/${oid(order)}`);
            }

            // 3) 결제 확인: 서버가 PortOne에 재조회해서 PAID + 금액 확인
            try {
                await api.confirmPayment(oid(order), order.portonePaymentId);
                flash('결제가 완료됐어요');
            } catch (err) {
                // ★ 4xx: 서버가 확인한 결과 (PAYMENT_NOT_PAID · AMOUNT_MISMATCH 등) → 주문은 결제대기로 남음
                // ★ 5xx · 네트워크: 확인만 실패한 것 → 실제 결제됐다면 웹훅이 반영
                if (err.status >= 400 && err.status < 500) flash(err.message);
                else flash('결제 확인 중이에요. 잠시 후 주문 내역에서 확인해 주세요');
            }
            go(`/orders/${oid(order)}`);
        });
    }
}