// A3. 회원 관리 (+ A3-1 관리자 임명 팝업) — GET /api/admin/users, POST · DELETE /api/admin/admins, DELETE /api/admin/users/{userId}
import { api, auth, list } from '../../common/api.js';
import { initLayout } from '../../common/layout.js';
import { $, $$, esc, won, num, uid, fmtDate, emptyHtml, errorHtml, pagerHtml, params, qs, go, toast, modal, confirmModal, busy } from '../../common/ui.js';

if (initLayout({ admin: true })) {
  const { keyword = '', page = '1' } = params();
  const isSuper = auth.level() === 'SUPER';
  if (!isSuper) $('#superNote').textContent = '관리자 임명 · 해제는 SUPER만 할 수 있어요';
  const form = $('#searchForm');
  form.elements.keyword.value = keyword;
  form.onsubmit = (e) => { e.preventDefault(); go('/admin/users', Object.fromEntries(new FormData(form))); };

  let myId = null;
  try { myId = uid(await api.me()); } catch {}

  async function load() {
    try {
      const data = await api.admin.users({ keyword, page, size: 20 });
      const arr = list(data);
      $('#userTable').innerHTML = arr.length ? `
        <div class="card table-card"><table>
          <thead><tr><th>이름</th><th>이메일</th><th>전화번호</th><th class="r">주문</th><th class="r">결제 금액</th><th>권한</th><th class="r"></th></tr></thead>
          <tbody>${arr.map(row).join('')}</tbody></table></div>`
        : emptyHtml('회원이 없어요');
      $('#pager').innerHTML = pagerHtml(data, (p) => '/admin/users' + qs({ keyword, page: p }));
      bind();
    } catch (err) {
      $('#userTable').innerHTML = errorHtml(err);
    }
  }

  function row(u) {
    const lv = u.adminLevel;
    const id = uid(u);
    const self = id === myId;
    const btns = [];
    if (isSuper && !lv) btns.push(`<button class="btn sm" data-appoint="${id}">관리자 임명</button>`);
    if (isSuper && lv && !self) btns.push(`<button class="btn sm" data-dismiss="${id}">관리자 해제</button>`);
    if (!lv) btns.push(`<button class="btn sm ghost-danger" data-del="${id}">삭제</button>`);
    return `<tr data-name="${esc(u.name)}" data-email="${esc(u.email)}">
      <td><b>${esc(u.name)}</b>${self ? ' <span class="muted small">(나)</span>' : ''}<div class="muted small">가입 ${fmtDate(u.createdAt)}</div></td>
      <td>${esc(u.email)}</td>
      <td>${esc(u.phone || '')}</td>
      <td class="r">${num(u.orderCount ?? 0)}건</td>
      <td class="r">${won(u.totalPaidAmount ?? 0)}</td>
      <td>${lv ? `<span class="badge ${lv === 'SUPER' ? 'blue' : 'amber'}">${esc(lv)}</span>` : '<span class="muted">회원</span>'}</td>
      <td class="r nowrap">${btns.join(' ')}</td>
    </tr>`;
  }

  function bind() {
    // A3-1 관리자 임명 팝업
    $$('[data-appoint]').forEach((b) => (b.onclick = () => {
      const r = b.closest('tr');
      const m = modal(`
        <h2>관리자 임명</h2>
        <p class="muted">${esc(r.dataset.name)} · ${esc(r.dataset.email)}</p>
        <div class="muted small">등급 선택</div>
        <div class="segmented" id="levelPicker">
          <button type="button" data-v="SUPER">SUPER</button>
          <button type="button" data-v="MANAGER" class="on">MANAGER</button>
        </div>
        <p class="muted small">임명된 회원은 다시 로그인하면 관리자 화면을 쓸 수 있어요</p>
        <div class="modal-actions"><button class="btn primary" id="appointBtn">임명하기</button><button class="btn" data-close>취소</button></div>`);
      let level = 'MANAGER';
      $$('#levelPicker button', m.el).forEach((x) => (x.onclick = () => {
        level = x.dataset.v;
        $$('#levelPicker button', m.el).forEach((y) => y.classList.toggle('on', y === x));
      }));
      $('#appointBtn', m.el).onclick = (e) => busy(e.currentTarget, async () => {
        try { await api.admin.appoint(Number(b.dataset.appoint), level); m.close(); toast(`${r.dataset.name}님을 ${level}로 임명했어요`, 'success'); await load(); }
        catch (err) { toast(err.message, 'error'); } // 403 ACCESS_DENIED, 409 ALREADY_ADMIN
      });
    }));
    $$('[data-dismiss]').forEach((b) => (b.onclick = async () => {
      const name = b.closest('tr').dataset.name;
      if (!(await confirmModal({ title: `${name}님의 관리자 권한을 해제할까요?`, body: '이미 받은 관리자 토큰은 만료될 때까지 유효해요', ok: '해제' }))) return;
      try { await api.admin.dismiss(Number(b.dataset.dismiss)); toast('관리자 권한을 해제했어요'); await load(); } catch (err) { toast(err.message, 'error'); }
    }));
    $$('[data-del]').forEach((b) => (b.onclick = async () => {
      const name = b.closest('tr').dataset.name;
      if (!(await confirmModal({ title: `${name}님을 삭제할까요?`, body: '탈퇴와 같은 방식으로 처리돼요. 진행 중인 주문이 있으면 삭제할 수 없어요.', ok: '삭제', danger: true }))) return;
      try { await api.admin.deleteUser(Number(b.dataset.del)); toast('회원을 삭제했어요'); await load(); } catch (err) { toast(err.message, 'error'); }
    }));
  }

  load();
}
