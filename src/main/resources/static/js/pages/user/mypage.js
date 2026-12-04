// 15. 내 정보 — GET /api/users/me (+ 17. 회원탈퇴 DELETE /api/users/me)
import { api, auth } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, esc, fmtDate, errorHtml, field, setFieldError, clearErrors, modal, busy, flash, go } from '../../common/ui.js';

if (initLayout({ auth: true })) {
  const root = $('#mypage');
  try {
    const me = await api.me();
    const admin = auth.isAdmin();
    root.innerHTML = `
      <div class="split">
        <div class="card">
          <div class="line"><span class="muted">이름</span><b>${esc(me.name)}</b></div>
          <div class="line"><span class="muted">이메일</span><b>${esc(me.email)}</b></div>
          <div class="line"><span class="muted">전화번호</span><b>${esc(me.phone)}</b></div>
        </div>
        <aside class="card summary">
          <div class="muted">가입일</div>
          <div class="status-lg">${fmtDate(me.createdAt)}</div>
          <a class="btn block" href="/mypage/edit">내 정보 변경</a>
          ${admin ? '<p class="muted small">관리자는 탈퇴할 수 없어요 (SUPER에게 해제 요청)</p>' : '<button class="btn block ghost-danger" id="withdrawBtn">회원탈퇴</button>'}
        </aside>
      </div>`;
    $('#withdrawBtn')?.addEventListener('click', openWithdraw);
  } catch (err) {
    root.innerHTML = errorHtml(err);
  }
}

// 17. 회원탈퇴 확인 팝업
function openWithdraw() {
  const m = modal(`
    <h2>정말 탈퇴할까요?</h2>
    <p class="muted">진행 중인 주문(결제대기~배송중)이 있으면 탈퇴할 수 없어요. 탈퇴하면 같은 이메일로 다시 가입할 수 없어요.</p>
    <form id="withdrawForm" novalidate>${field('password', '비밀번호 확인', { type: 'password' })}
      <div class="modal-actions"><button class="btn danger">탈퇴하기</button><button type="button" class="btn" data-close>취소</button></div>
    </form>`);
  const wf = $('#withdrawForm', m.el);
  wf.onsubmit = (e) => {
    e.preventDefault();
    clearErrors(wf);
    const password = wf.elements.password.value;
    if (!password) return setFieldError(wf.elements.password, '비밀번호를 입력해 주세요');
    busy($('.btn.danger', wf), async () => {
      try {
        await api.withdraw(password);
        auth.clear();
        flash('탈퇴가 완료됐어요');
        go('/products');
      } catch (err) {
        setFieldError(wf.elements.password, err.message); // 400 INVALID_PASSWORD, 409 ORDER_IN_PROGRESS
      }
    });
  };
}
