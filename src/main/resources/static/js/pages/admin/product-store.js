// 명세에 관리자 상품 단건 조회(GET /api/admin/products/{id})가 없어서 쓰는 도우미
// 1) A6 목록에서 누른 행을 sessionStorage에 기억 → 2) 없으면 관리자 목록을 넘겨 가며 찾음
// 설명 · 이미지는 관리자 목록에 없어서 손님 상세 API로 채움 (판매중단 상품은 비어 있음)
// → 단건 조회 API가 생기면 findAdminProduct 안을 api 한 줄로 바꾸면 됩니다.
import { api, list } from '../../common/api.js';
import { pid } from '../../common/ui.js';

const key = (id) => `kt.adminProduct.${id}`;
export const remember = (p) => sessionStorage.setItem(key(pid(p)), JSON.stringify(p));
export const forget = (id) => sessionStorage.removeItem(key(id));

export async function findAdminProduct(id) {
  let p = null;
  try { p = JSON.parse(sessionStorage.getItem(key(id)) || 'null'); } catch {}
  for (let page = 1; !p && page <= 50; page++) {
    const data = await api.admin.products({ page, size: 100 });
    p = list(data).find((x) => String(pid(x)) === String(id)) || null;
    if (page >= (data?.totalPages || 1)) break;
  }
  if (!p) throw new Error('상품을 찾을 수 없어요');
  try {
    const d = await api.product(id);
    p = { ...p, description: d.description ?? p.description, imageUrl: d.imageUrl ?? p.imageUrl };
  } catch {}
  return p;
}
