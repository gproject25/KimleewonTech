// 3. 상품 목록 · 검색 · 정렬 — GET /api/customer/products
import { api, list } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, esc, won, pid, isSoldOut, productThumb, emptyHtml, errorHtml, pagerHtml, params, qs, go } from '../../common/ui.js';

const PAGE_SIZE = 8;

if (initLayout()) {
  const { keyword = '', sort = 'LATEST', page = '1' } = params();
  const form = $('#searchForm');
  form.elements.keyword.value = keyword;
  form.elements.sort.value = sort;
  const submit = () => go('/products', { keyword: form.elements.keyword.value.trim(), sort: form.elements.sort.value });
  form.addEventListener('submit', (e) => { e.preventDefault(); submit(); });
  form.elements.sort.addEventListener('change', submit);

  try {
    const data = await api.products({ keyword, sort, page, size: PAGE_SIZE });
    const items = list(data);
    $('#productGrid').innerHTML = items.length
      ? `<div class="product-grid">${items.map(card).join('')}</div>`
      : emptyHtml(keyword ? `"${keyword}"에 맞는 상품이 없어요` : '등록된 상품이 없어요');
    $('#pager').innerHTML = pagerHtml(data, (p) => '/products' + qs({ keyword, sort, page: p }));
  } catch (err) {
    $('#productGrid').innerHTML = errorHtml(err);
  }
}

function card(p) {
  const sold = isSoldOut(p);
  return `
    <a class="product-card ${sold ? 'soldout' : ''}" href="/products/${pid(p)}">
      ${productThumb(p)}
      <div class="pc-body">
        <div class="pc-name">${esc(p.name)}</div>
        <div class="pc-price">${won(p.price)} ${sold ? '<span class="badge gray">품절</span>' : ''}</div>
      </div>
    </a>`;
}
