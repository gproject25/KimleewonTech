// 16. 내 정보 변경 — PATCH /api/users/me (전화번호만)
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, setFieldError, clearErrors, showServerErrors, toast, flash, go, busy, PHONE_RE } from '../../common/ui.js';

if (initLayout({ auth: true })) {
  const f = $('#editForm');
  const btn = $('#saveBtn');
  try {
    const me = await api.me();
    $('#meName').textContent = me.name;
    $('#meEmail').textContent = me.email;
    f.elements.phone.value = me.phone || '';
  } catch (err) {
    toast(err.message, 'error');
  }

  const save = () => busy(btn, async () => {
    clearErrors(f);
    const phone = f.elements.phone.value.trim();
    if (!PHONE_RE.test(phone)) return setFieldError(f.elements.phone, '숫자만 10~11자리로 입력해 주세요 (예: 01012345678)');
    try {
      await api.updateMe(phone);
      flash('저장했어요', 'success');
      go('/mypage');
    } catch (err) {
      if (!showServerErrors(f, err)) setFieldError(f.elements.phone, err.message);
    }
  });
  f.onsubmit = (e) => { e.preventDefault(); save(); };
  btn.onclick = save;
}
