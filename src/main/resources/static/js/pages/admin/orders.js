// A2. 주문 관리 — GET /api/admin/orders (상태 변경은 주문 상세 화면에서)
import {api, list} from '../../common/api.js';
import {initLayout} from '../../common/layout.js';
import {
    $,
    emptyHtml,
    errorHtml,
    esc,
    fmtDate,
    go,
    oid,
    options,
    ORDER_STATUS,
    orderBadge,
    pagerHtml,
    params,
    qs,
    won
} from '../../common/ui.js';

if (initLayout({admin: true})) {
    const {keyword = '', status = '', page = '1'} = params();
    const form = $('#searchForm');
    form.elements.keyword.value = keyword;
    form.elements.status.innerHTML = options(ORDER_STATUS, status, '전체 상태');
    const submit = () => go('/admin/orders', Object.fromEntries(new FormData(form)));
    form.onsubmit = (e) => {
        e.preventDefault();
        submit();
    };
    form.elements.status.onchange = submit;

    async function load() {
        try {
            const data = await api.admin.orders({keyword, status, page, size: 20});
            const arr = list(data);
            $('#orderTable').innerHTML = arr.length ? `
        <div class="card table-card"><table>
          <thead><tr><th>주문번호</th><th>회원</th><th>주문일</th><th class="r">금액</th><th>상태</th><th class="r"></th></tr></thead>
          <tbody>${arr.map((o) => `<tr>
            <td><b>${esc(o.orderNumber)}</b></td>
            <td>${esc(o.userEmail || '')}</td>
            <td>${fmtDate(o.createdAt, true)}</td>
            <td class="r">${won(o.totalAmount)}</td>
            <td>${orderBadge(o.status)}</td>
            <td class="r"><a class="btn sm" href="/admin/orders/${oid(o)}">상세보기</a></td>
          </tr>`).join('')}</tbody></table></div>
        <p class="muted small">주문 상태는 상세보기에서 바꿀 수 있어요</p>`
                : emptyHtml('주문이 없어요');
            $('#pager').innerHTML = pagerHtml(data, (p) => '/admin/orders' + qs({keyword, status, page: p}));
        } catch (err) {
            $('#orderTable').innerHTML = errorHtml(err);
        }
    }

    load();
}