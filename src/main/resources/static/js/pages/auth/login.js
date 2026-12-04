// 2. 로그인 — POST /api/auth/login
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, setFieldError, clearErrors, go, busy } from '../../common/ui.js';

if (initLayout({ guest: true })) {
  const f = $('#loginForm');
  const btn = $('#submit');
  f.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearErrors(f);
    const v = Object.fromEntries(new FormData(f));
    if (!v.email || !v.password) return setFieldError(f.elements.password, '이메일과 비밀번호를 입력해 주세요');
    await busy(btn, async () => {
      try {
        const d = await api.login({ email: v.email.trim(), password: v.password });
        const next = sessionStorage.getItem('afterLogin');
        sessionStorage.removeItem('afterLogin');
        // admin이 true면 관리자 대시보드로 (명세)
        if (d.admin) go('/admin/dashboard');
        else go(next && !next.startsWith('/admin') && !next.startsWith('/login') ? next : '/products');
      } catch (err) {
        setFieldError(f.elements.password, err.message || '이메일 또는 비밀번호가 올바르지 않아요'); // INVALID_LOGIN
      }
    });
  });
}
