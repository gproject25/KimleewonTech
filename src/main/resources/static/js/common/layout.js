// 모든 화면 공통: 상단 메뉴 상태, 로그인/관리자 확인, 다음 페이지 토스트
// 페이지 스크립트 맨 위에서 initLayout({ auth | admin | guest }) 호출 → false면 그 화면을 그리지 않음
import { auth } from './api.js';
import { $, $$, esc, toast } from './ui.js';

export function initLayout({ auth: needLogin = false, admin = false, guest = false } = {}) {
  const path = location.pathname;
  const loggedIn = auth.isLoggedIn();

  if ((needLogin || admin) && !loggedIn) {
    sessionStorage.setItem('afterLogin', path + location.search);
    location.replace('/login');
    return false;
  }
  if (guest && loggedIn) {
    location.replace(auth.isAdmin() ? '/admin/dashboard' : '/products');
    return false;
  }

  // 메뉴 강조
  $$('[data-nav]').forEach((a) => {
    const p = a.getAttribute('href');
    a.classList.toggle('on', path === p || path.startsWith(p + '/'));
  });

  // 오른쪽 버튼
  const area = $('#userArea');
  if (area) {
    const isAdminHeader = document.body.classList.contains('admin');
    area.innerHTML = !loggedIn
      ? `<a href="/login" class="btn sm">로그인</a><a href="/signup" class="btn sm primary">회원가입</a>`
      : isAdminHeader
        ? `<span class="badge ${auth.level() === 'SUPER' ? 'blue' : 'amber'}">${esc(auth.level() || 'ADMIN')}</span><a href="/products" class="btn sm">쇼핑몰 보기</a><button class="btn sm" id="logout">로그아웃</button>`
        // 관리자로 로그인한 경우에만 작은 "관리자" 상자 (손님 · 비로그인에게는 안 보임)
        : `${auth.isAdmin() ? `<a href="/admin/dashboard" class="admin-chip" title="관리자 페이지로">관리자 <b>${esc(auth.level() || '')}</b></a>` : ''}<button class="btn sm" id="logout">로그아웃</button>`;
    $('#logout')?.addEventListener('click', () => { auth.clear(); location.href = '/products'; });
  }

  // 이전 페이지에서 남긴 토스트
  const f = sessionStorage.getItem('kt.flash');
  if (f) {
    sessionStorage.removeItem('kt.flash');
    try { const { msg, type } = JSON.parse(f); toast(msg, type); } catch {}
  }

  if (admin && !auth.isAdmin()) {
    $('main').innerHTML = `<div class="empty"><h1>403</h1><p>관리자만 볼 수 있는 화면이에요</p><a class="btn" href="/products">쇼핑몰로</a></div>`;
    return false;
  }
  return true;
}
