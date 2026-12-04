// 1. 회원가입 — POST /api/auth/signup
import { api } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, setFieldError, clearErrors, showServerErrors, toast, flash, go, busy, PHONE_RE, PASSWORD_RE } from '../../common/ui.js';

if (initLayout({ guest: true })) {
  const f = $('#signupForm');
  const el = f.elements;
  const btn = $('#submit');
  const update = () => (btn.disabled = ['name', 'email', 'phone', 'password', 'password2'].some((n) => !el[n].value.trim()));
  f.addEventListener('input', update);

  f.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearErrors(f);
    const v = Object.fromEntries(new FormData(f));
    let ok = true;
    const bad = (n, m) => { setFieldError(el[n], m); ok = false; };
    if (v.name.trim().length > 50) bad('name', '이름은 50자 이하예요');
    if (!/^\S+@\S+\.\S+$/.test(v.email) || v.email.length > 100) bad('email', '이메일 형식이 아니에요');
    if (!PHONE_RE.test(v.phone)) bad('phone', '숫자만 10~11자리로 입력해 주세요 (예: 01012345678)');
    if (!PASSWORD_RE.test(v.password)) bad('password', '8~20자, 영문·숫자·특수문자를 모두 넣어 주세요');
    if (v.password !== v.password2) bad('password2', '비밀번호가 서로 달라요');
    if (!ok) return;

    await busy(btn, async () => {
      try {
        await api.signup({ name: v.name.trim(), email: v.email.trim(), password: v.password, phone: v.phone });
        flash('가입이 완료됐어요. 로그인해 주세요', 'success');
        go('/login');
      } catch (err) {
        if (err.status === 409) bad('email', err.message || '이미 가입한 이메일이에요'); // DUPLICATE_EMAIL
        else if (!showServerErrors(f, err)) toast(err.message, 'error');
      }
    });
    update();
  });
}
