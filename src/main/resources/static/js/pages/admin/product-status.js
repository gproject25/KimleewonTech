// A6-1. 상품 상태 변경 — PATCH /api/admin/products/{productId}/statuses
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, num, productBadge, toast, flash, go, busy, pathId, PRODUCT_STATUS } from '../../common/ui.js';
import { findAdminProduct, forget } from './product-store.js';

if (initLayout({ admin: true })) {
  const id = pathId();
  const saveBtn = $('#saveBtn');
  let status = null;
  try {
    const p = await findAdminProduct(id);
    status = p.status;
    $('#statusProduct').innerHTML = `<b>${esc(p.name)}</b> · 재고 ${num(p.stock)}`;
    $('#statusCurrent').innerHTML = `현재 ${productBadge(p.status)}`;
    saveBtn.disabled = false;
  } catch (err) {
    toast(err.message, 'error');
  }

  const picks = $$('#statusPicker button');
  const mark = () => picks.forEach((b) => b.classList.toggle('on', b.dataset.v === status));
  mark();
  picks.forEach((b) => (b.onclick = () => { status = b.dataset.v; mark(); }));

  saveBtn.onclick = () => busy(saveBtn, async () => {
    try {
      const r = await api.admin.updateStatus(id, status);
      forget(id);
      if (r?.status && r.status !== status) flash(`재고가 0이라 ${PRODUCT_STATUS[r.status]}(으)로 저장됐어요`);
      else flash('상태를 바꿨어요', 'success');
      go('/admin/products');
    } catch (err) {
      toast(err.message, 'error');
    }
  });
}
