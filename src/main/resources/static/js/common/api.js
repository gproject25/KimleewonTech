// API 호출 + JWT 보관. 경로·필드는 팀 API 상세 명세(12/1 기준)를 따릅니다.
// 명세가 바뀌면 이 파일의 api 객체만 고치면 됩니다.

const TOKEN_KEY = 'kt.accessToken';
const ADMIN_KEY = 'kt.adminLevel'; // 로그인 응답의 adminLevel (SUPER / MANAGER / 없음)

const store = {
    get(k) {
        try {
            return localStorage.getItem(k);
        } catch {
            return mem[k] ?? null;
        }
    },
    set(k, v) {
        mem[k] = v;
        try {
            localStorage.setItem(k, v);
        } catch {
        }
    },
    del(k) {
        delete mem[k];
        try {
            localStorage.removeItem(k);
        } catch {
        }
    },
};
const mem = {};

function decodeJwt(t) {
    try {
        const b = t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        const bin = atob(b + '==='.slice((b.length + 3) % 4));
        const json = decodeURIComponent(bin.split('').map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0')).join(''));
        return JSON.parse(json);
    } catch {
        return null;
    }
}

export const auth = {
    get token() {
        return store.get(TOKEN_KEY);
    },
    save(token, adminLevel) {
        store.set(TOKEN_KEY, String(token).replace(/^Bearer\s+/i, ''));
        if (adminLevel) store.set(ADMIN_KEY, adminLevel);
        else store.del(ADMIN_KEY);
    },
    clear() {
        store.del(TOKEN_KEY);
        store.del(ADMIN_KEY);
    },
    payload() {
        const t = this.token;
        if (!t) return null;
        const p = decodeJwt(t);
        if (p?.exp && p.exp * 1000 < Date.now()) {
            this.clear();
            return null;
        }
        return p || {}; // 디코딩 못 해도 토큰이 있으면 로그인 상태로 봄
    },
    isLoggedIn() {
        return !!this.payload();
    },
    // 로그인 응답의 admin / adminLevel 기준 (토큰의 ROLE_ADMIN도 인식)
    level() {
        if (!this.isLoggedIn()) return null;
        const p = this.payload();
        return store.get(ADMIN_KEY) || p.adminLevel || p.level || null;
    },
    isAdmin() {
        if (!this.isLoggedIn()) return false;
        if (this.level()) return true;
        const p = this.payload();
        const r = p.role ?? p.auth ?? p.roles ?? p.authorities ?? '';
        return (Array.isArray(r) ? r.join(',') : String(r)).includes('ADMIN');
    },
};

export class ApiError extends Error {
    constructor(status, message, body) {
        super(message);
        this.status = status;
        this.code = body?.code;
        this.body = body;
    }
}

async function send(method, path, body) {
    const token = auth.token;
    // FormData(파일 업로드)는 브라우저가 multipart Content-Type(boundary 포함)을 직접 넣음
    const isForm = body instanceof FormData;
    const res = await fetch(path, {
        method,
        headers: {
            ...(body !== undefined && !isForm ? {'Content-Type': 'application/json'} : {}),
            ...(token ? {Authorization: `Bearer ${token}`} : {}),
        },
        body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    });
    const text = await res.text(); // 204는 본문 없음
    let data = null;
    try {
        data = text ? JSON.parse(text) : null;
    } catch {
        data = {message: text};
    }
    return {status: res.status, data};
}

// 성공 응답 { code: "SUCCESS", status, timestamp, data } → data
const unwrap = (d) => (d && typeof d === 'object' && !Array.isArray(d) && 'data' in d ? d.data : d);

async function request(method, path, body) {
    const hadToken = !!auth.token;
    let r;
    try {
        r = await send(method, path, body);
    } catch {
        throw new ApiError(0, '서버에 연결하지 못했어요');
    }
    if (r.status === 401 && hadToken) {
        auth.clear();
        sessionStorage.setItem('afterLogin', location.pathname + location.search);
        location.href = '/login';
        throw new ApiError(401, '로그인이 만료됐어요. 다시 로그인해 주세요', r.data);
    }
    if (r.status >= 400) {
        // 에러 응답 { code: "ORDER_001", message, status, timestamp, validationErrors? }
        const d = r.data || {};
        const msg = d.message ||
            (r.status === 403 ? '권한이 없어요' : r.status === 404 ? '찾을 수 없어요' : '요청을 처리하지 못했어요');
        throw new ApiError(r.status, msg, d);
    }
    return unwrap(r.data);
}

const q = (o) => {
    const s = new URLSearchParams(Object.entries(o || {}).filter(([, v]) => v !== '' && v != null)).toString();
    return s ? '?' + s : '';
};

// PageResponse<T>: { content[], currentPage(1부터), pageSize, totalPages, totalElements }
export const list = (d) => (Array.isArray(d) ? d : d?.content ?? []);

export const api = {
    // ---- 회원 (공개 /api/auth, 공용 /api/users) ----
    signup: (b) => request('POST', '/api/auth/signup', b), // 201 { userId, email, name }
    async login(b) {
        const d = await request('POST', '/api/auth/login', b); // { accessToken, tokenType, admin, adminLevel }
        if (!d?.accessToken) throw new ApiError(500, '토큰을 받지 못했어요');
        auth.save(d.accessToken, d.admin ? d.adminLevel || 'MANAGER' : null);
        return d;
    },
    me: () => request('GET', '/api/users/me'),
    updateMe: (phone) => request('PATCH', '/api/users/me', {phone}),
    withdraw: (password) => request('DELETE', '/api/users/me', {password}), // 204

    // ---- 상품 (손님) ----
    products: (o) => request('GET', '/api/customer/products' + q(o)), // keyword, sort(LATEST·PRICE_ASC·PRICE_DESC), page, size
    product: (id) => request('GET', `/api/customer/products/${id}`),

    // ---- 장바구니 ----
    cart: () => request('GET', '/api/customer/carts/me'), // { cartId, cartItems[], totalAmount }
    addCart: (productId, quantity) => request('POST', '/api/customer/carts/me/items', {productId, quantity}),
    updateCart: (cartItemId, quantity) => request('PATCH', `/api/customer/carts/me/items/${cartItemId}`, {quantity}),
    removeCart: (cartItemId) => request('DELETE', `/api/customer/carts/me/items/${cartItemId}`),

    // ---- 주문 ----
    createOrder: (cartItemIds, shippingAddress) => request('POST', '/api/customer/orders', {
        cartItemIds,
        shippingAddress
    }),
    orders: (o) => request('GET', '/api/customer/orders' + q(o)), // keyword, status, period | startDate·endDate, sort, page, size(≤10)
    order: (id) => request('GET', `/api/customer/orders/${id}`),
    changeAddress: (id, shippingAddress) => request('PATCH', `/api/customer/orders/${id}/shipping-addresses`, {shippingAddress}),
    cancelOrder: (id) => request('POST', `/api/customer/orders/${id}/cancel`),

    // ---- 결제 ----
    confirmPayment: (orderId, portonePaymentId) => request('POST', '/api/customer/payments/confirm', {
        orderId,
        portonePaymentId
    }),
    refund: (orderId, reason) => request('POST', '/api/customer/payments/refunds', {orderId, reason}),

    // ---- 관리자 ----
    admin: {
        dashboard: (from, to) => request('GET', '/api/admin/dashboards' + q({from, to})),
        orders: (o) => request('GET', '/api/admin/orders' + q(o)), // keyword, status, page, size
        order: (id) => request('GET', `/api/admin/orders/${id}`),  // 추가: 주문 상세 { order, customer, payment, refund }
        updateOrderStatus: (id) => request('PATCH', `/api/admin/orders/${id}/status`), // 수정: body 없음 (서버가 다음 단계로 변경)
        users: (o) => request('GET', '/api/admin/users' + q(o)),
        deleteUser: (userId) => request('DELETE', `/api/admin/users/${userId}`),
        appoint: (userId, adminLevel) => request('POST', '/api/admin/admins', {userId, adminLevel}),
        dismiss: (userId) => request('DELETE', `/api/admin/admins/${userId}`),
        // 상품 · 재고 관리 목록 (A6, A4 공용): keyword, stockLte, status, sort(LATEST·STOCK_ASC·PRICE_ASC), page, size
        products: (o) => request('GET', '/api/admin/products' + q(o)),
        createProduct: (b) => request('POST', '/api/admin/products', b),
        updateProduct: (id, b) => request('PATCH', `/api/admin/products/${id}`, b), // 보낸 값만 수정
        updateStock: (id, stock) => request('PATCH', `/api/admin/products/${id}/stocks`, {stock}),
        updateStatus: (id, status) => request('PATCH', `/api/admin/products/${id}/statuses`, {status}),
        deleteProduct: (id) => request('DELETE', `/api/admin/products/${id}`),
    },
};
