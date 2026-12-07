// 공통 UI 헬퍼
export const $ = (s, r = document) => r.querySelector(s);
export const $$ = (s, r = document) => [...r.querySelectorAll(s)];
export const esc = (v) =>
    String(v ?? '').replace(/[&<>"']/g, (c) => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[c]));
export const num = (n) => Number(n || 0).toLocaleString('ko-KR');
export const won = (n) => num(n) + '원';

// 명세의 ID 필드 이름
export const pid = (o) => o?.productId ?? o?.id;
export const oid = (o) => o?.orderId ?? o?.id;
export const cid = (o) => o?.cartItemId ?? o?.id;
export const uid = (o) => o?.userId ?? o?.id;

// 손님 API는 status 대신 soldOut(Boolean)
export const isSoldOut = (p) => p?.soldOut ?? p?.status === 'SOLDOUT';

export const PHONE_RE = /^\d{10,11}$/; // 숫자만 10~11자리
export const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z\d\s]).{8,20}$/; // 8~20자, 영문·숫자·특수문자

export const ORDER_STATUS = {
    PENDING_PAYMENT: '결제대기',
    ORDERED: '주문완료',
    PREPARING: '상품준비중',
    READY_TO_SHIP: '배송준비중',
    SHIPPING: '배송중',
    DELIVERED: '배송완료',
    REFUND_REQUESTED: '환불처리중',
    REFUNDED: '환불완료',
    CANCELLED: '주문취소',
    EXPIRED: '결제기한 만료',
};
export const ORDER_PERIOD = {
    ONE_MONTH: '1개월', THREE_MONTHS: '3개월', SIX_MONTHS: '6개월', ONE_YEAR: '1년',
    TWO_YEARS: '2년', THREE_YEARS: '3년', FOUR_YEARS: '4년', FIVE_YEARS: '5년',
};
export const PRODUCT_STATUS = {ON_SALE: '판매중', SOLDOUT: '품절', DISCONTINUED: '판매중단'};

const ORDER_TONE = {
    PENDING_PAYMENT: 'amber',
    ORDERED: 'blue',
    PREPARING: 'blue',
    READY_TO_SHIP: 'blue',
    SHIPPING: 'green',
    DELIVERED: 'green',
    REFUND_REQUESTED: 'amber',
    REFUNDED: 'gray',
    CANCELLED: 'gray',
    EXPIRED: 'gray',
};
const PRODUCT_TONE = {ON_SALE: 'green', SOLDOUT: 'gray', DISCONTINUED: 'red'};
export const orderBadge = (s) => `<span class="badge ${ORDER_TONE[s] || 'gray'}">${esc(ORDER_STATUS[s] || s)}</span>`;
export const productBadge = (s) => `<span class="badge ${PRODUCT_TONE[s] || 'gray'}">${esc(PRODUCT_STATUS[s] || s)}</span>`;

// <select> 옵션
export const options = (obj, cur, all) =>
    (all ? `<option value="">${all}</option>` : '') +
    Object.entries(obj).map(([k, v]) => `<option value="${k}" ${k === cur ? 'selected' : ''}>${v}</option>`).join('');

// "상품 A 외 1건"
export const orderTitle = (o) => {
    const items = o?.orderItems || [];
    if (!items.length) return o?.orderNumber || '';
    return items[0].productName + (items.length > 1 ? ` 외 ${items.length - 1}건` : '');
};

export function fmtDate(v, withTime) {
    if (!v) return '-';
    const d = new Date(v);
    if (isNaN(d)) return esc(v);
    const p = (n) => String(n).padStart(2, '0');
    const s = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
    return withTime ? `${s} ${p(d.getHours())}:${p(d.getMinutes())}` : s;
}

// ---- 주소 · 이동 ----
export const params = () => Object.fromEntries(new URLSearchParams(location.search));
// 템플릿이 <main th:data-id="${id}"> 로 넣어 준 경로 변수
export const pathId = () => document.querySelector('main')?.dataset.id;
export const qs = (o) => {
    const s = new URLSearchParams(Object.entries(o || {}).filter(([, v]) => v !== '' && v != null)).toString();
    return s ? '?' + s : '';
};

export function go(path, query, {replace} = {}) {
    const url = path + qs(query);
    if (replace) location.replace(url);
    else location.href = url;
}

// 다음 페이지에서 보여 줄 토스트 (페이지 이동 후 layout.js가 표시)
export const flash = (msg, type = 'info') => sessionStorage.setItem('kt.flash', JSON.stringify({msg, type}));

// ---- 폼 ----
export function setFieldError(input, msg) {
    input.classList.add('invalid');
    const e = input.closest('.field')?.querySelector('.err');
    if (e) e.textContent = msg;
}

export function clearErrors(form) {
    $$('.invalid', form).forEach((i) => i.classList.remove('invalid'));
    $$('.err', form).forEach((e) => (e.textContent = ''));
}

// 서버 validationErrors[] → 입력칸 아래. 표시했으면 true
export function showServerErrors(form, err) {
    const list = err?.body?.validationErrors;
    if (!Array.isArray(list) || !list.length) return false;
    let shown = false;
    list.forEach((v) => {
        const name = v.field ?? v.fieldName ?? v.name;
        const input = name && form.elements[name];
        if (input) {
            setFieldError(input, v.message ?? v.reason ?? '입력값을 확인해 주세요');
            shown = true;
        }
    });
    return shown;
}

// 모달 안 입력칸 (모달은 JS로 만드니까 여기서)
export const field = (name, label, {type = 'text', ph = '', value = ''} = {}) => `
  <label class="field"><span>${esc(label)}</span>
    <input name="${name}" type="${type}" placeholder="${esc(ph)}" value="${esc(value)}" autocomplete="off"><em class="err"></em>
  </label>`;

// ---- 알림 ----
export function toast(msg, type = 'info', action) {
    let box = $('#toasts');
    if (!box) {
        box = document.createElement('div');
        box.id = 'toasts';
        document.body.append(box);
    }
    const t = document.createElement('div');
    t.className = 'toast ' + type;
    t.innerHTML = `<span>${esc(msg)}</span>${action ? `<a href="${esc(action.href)}">${esc(action.label)}</a>` : ''}`;
    box.append(t);
    setTimeout(() => t.classList.add('out'), 2800);
    setTimeout(() => t.remove(), 3200);
}

export function modal(html) {
    const back = document.createElement('div');
    back.className = 'modal-back';
    back.innerHTML = `<div class="modal" role="dialog" aria-modal="true">${html}</div>`;
    document.body.append(back);
    const onKey = (e) => e.key === 'Escape' && close();

    function close() {
        back.remove();
        document.removeEventListener('keydown', onKey);
    }

    document.addEventListener('keydown', onKey);
    back.addEventListener('click', (e) => {
        if (e.target === back || e.target.closest('[data-close]')) close();
    });
    setTimeout(() => back.querySelector('input, .btn.primary')?.focus(), 30);
    return {el: back.firstElementChild, close};
}

export function confirmModal({title, body = '', ok = '확인', danger = false}) {
    return new Promise((resolve) => {
        const m = modal(`
      <h2>${esc(title)}</h2>${body ? `<p class="muted">${body}</p>` : ''}
      <div class="modal-actions">
        <button class="btn ${danger ? 'danger' : 'primary'}" data-ok>${esc(ok)}</button>
        <button class="btn" data-close>취소</button>
      </div>`);
        m.el.querySelector('[data-ok]').onclick = () => {
            m.close();
            resolve(true);
        };
    });
}

// ★ 아직 지원하지 않는 기능 안내 (현재: 주문 상세의 결제하기)
export function notImplemented(what = '결제', extra = '') {
    return new Promise((resolve) => {
        const m = modal(`
      <div class="notice-icon">!</div>
      <h2>${esc(what)} 기능은 아직 준비 중이에요</h2>
      <p class="muted">이 화면에서는 아직 지원하지 않아요. 주문서에서 새로 주문하면 바로 결제할 수 있어요.</p>
      ${extra ? `<p class="muted small">${extra}</p>` : ''}
      <div class="modal-actions"><button class="btn primary" data-close>확인</button></div>`);
        new MutationObserver((_, obs) => {
            if (!m.el.isConnected) {
                obs.disconnect();
                resolve();
            }
        })
            .observe(document.body, {childList: true});
    });
}

// ---- 상품 이미지 (imageUrl이 없으면 이름으로 만든 타일) ----
const label = (name = '') => name.split(/\s+/).slice(-1)[0].slice(0, 8);

export function productThumb(p, cls = '') {
    const hue = ((Number(pid(p)) || 1) * 47) % 360;
    const img = p.imageUrl ? `<img src="${esc(p.imageUrl)}" alt="" loading="lazy" onerror="this.remove()">` : '';
    return `<div class="thumb ${cls}" style="--h:${hue}">${img}<span>${esc(label(p.name ?? p.productName))}</span></div>`;
}

// ---- 상태 표시 ----
export const loadingHtml = `<div class="loading"><span class="spinner"></span></div>`;
export const emptyHtml = (msg, extra = '') => `<div class="empty"><p>${esc(msg)}</p>${extra}</div>`;
export const errorHtml = (err) => emptyHtml(err?.message || '불러오지 못했어요');

// 페이지 번호 (currentPage 1부터)
export function pagerHtml(data, href) {
    const cur = Number(data?.currentPage) || 1;
    const total = Number(data?.totalPages) || 1;
    if (total <= 1) return '';
    const start = Math.max(1, Math.min(cur - 4, total - 9));
    const end = Math.min(total, start + 9);
    const link = (p, t, dis) => (dis ? `<span class="dis">${t}</span>` : `<a href="${href(p)}" class="${p === cur ? 'on' : ''}">${t}</a>`);
    let h = link(cur - 1, '‹', cur <= 1);
    for (let p = start; p <= end; p++) h += link(p, p);
    return h + link(cur + 1, '›', cur >= total);
}

// 버튼 연타 방지
export async function busy(btn, fn) {
    if (!btn || btn.dataset.busy) return;
    btn.dataset.busy = '1';
    btn.disabled = true;
    try {
        return await fn();
    } finally {
        delete btn.dataset.busy;
        if (btn.isConnected) btn.disabled = false;
    }
}