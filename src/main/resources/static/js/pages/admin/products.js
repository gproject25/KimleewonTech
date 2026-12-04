// A6. 상품 관리 — GET /api/admin/products, DELETE /api/admin/products/{productId}
import { api, list } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, won, num, pid, productBadge, fmtDate, emptyHtml, errorHtml, pagerHtml, params, qs, go, options, toast, confirmModal, PRODUCT_STATUS } from '../../common/ui.js';
import { remember } from './product-store.js';

if (initLayout({ admin: true })) {
  const { keyword = '', status = '', sort = 'LATEST', page = '1' } = params();
  const form = $('#searchForm');
  form.elements.keyword.value = keyword;
  form.elements.status.innerHTML = options(PRODUCT_STATUS, status, '전체 상태');
  form.elements.sort.value = sort;
  const submit = () => go('/admin/products', Object.fromEntries(new FormData(form)));
  form.onsubmit = (e) => { e.preventDefault(); submit(); };
  $$('select', form).forEach((s) => (s.onchange = submit));

  async function load() {
    try {
      const data = await api.admin.products({ keyword, status, sort, page, size: 20 });
      const arr = list(data);
      $('#productTable').innerHTML = arr.length ? `
        <div class="card table-card"><table>
          <thead><tr><th>상품</th><th>등록자</th><th>상태</th><th class="r">재고</th><th class="r">가격</th><th class="r"></th></tr></thead>
          <tbody>${arr.map((p) => `<tr data-id="${pid(p)}" data-name="${esc(p.name)}">
            <td><b>${esc(p.name)}</b><div class="muted small">${fmtDate(p.createdAt)}</div></td>
            <td>${esc(p.adminName ?? '-')}</td>
            <td>${productBadge(p.status)}</td>
            <td class="r">${num(p.stock)}</td>
            <td class="r">${won(p.price)}</td>
            <td class="r nowrap">
              <a class="btn sm" data-go href="/admin/products/${pid(p)}/edit">수정</a>
              <a class="btn sm" data-go href="/admin/products/${pid(p)}/status">상태</a>
              <button class="btn sm ghost-danger" data-del="${pid(p)}">삭제</button>
            </td>
          </tr>`).join('')}</tbody></table></div>
        <p class="muted small">삭제하면 관리자 목록에서도 빠져요 (주문 기록은 유지). 다시 팔 수 있게 숨기려면 상태를 판매중단(DISCONTINUED)으로 바꾸세요.</p>`
        : emptyHtml('상품이 없어요', '<a class="btn primary" href="/admin/products/new">+ 상품 등록</a>');
      $('#pager').innerHTML = pagerHtml(data, (p) => '/admin/products' + qs({ keyword, status, sort, page: p }));

      // 수정 · 상태 화면은 단건 조회 API가 없어서 누른 행을 넘겨 줌
      $$('[data-go]').forEach((a) => (a.onclick = () => {
        const p = arr.find((x) => String(pid(x)) === a.closest('tr').dataset.id);
        if (p) remember(p);
      }));
      $$('[data-del]').forEach((b) => (b.onclick = async () => {
        const name = b.closest('tr').dataset.name;
        if (!(await confirmModal({ title: `${name}을(를) 삭제할까요?`, body: '손님 화면과 관리자 목록에서 모두 빠지고 장바구니에서도 빠져요. 지난 주문 기록은 남아요.', ok: '삭제', danger: true }))) return;
        try { await api.admin.deleteProduct(b.dataset.del); toast('상품을 삭제했어요'); await load(); } catch (err) { toast(err.message, 'error'); }
      }));
    } catch (err) {
      $('#productTable').innerHTML = errorHtml(err);
    }
  }
  load();
}
