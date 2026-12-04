// A5. 상품 등록 (POST /api/admin/products) · A7. 상품 수정 (PATCH /api/admin/products/{productId}, 바뀐 값만)
// 둘 다 multipart(FormData): 이미지는 imageFile 필드로 함께 보냄 (선택)
// 두 화면이 같은 스크립트를 씀: <form data-mode="new|edit">
import {api} from '../../common/api.js';
import {initLayout} from '../../common/layout.js';
import {$, busy, clearErrors, flash, go, pathId, setFieldError, showServerErrors, toast} from '../../common/ui.js';
import {findAdminProduct, forget} from './product-store.js';

// ★ 서버 검증(ProductCreateRequest · ProductUpdateRequest, multipart 10MB)과 같은 기준
const IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const MAX_IMAGE_SIZE = 10 * 1024 * 1024;

if (initLayout({admin: true})) {
    const f = $('#productForm');
    const isNew = f.dataset.mode === 'new';
    const btn = $('#submit');
    const preview = $('#imagePreview'); // ★
    let original = null;

    if (!isNew) {
        btn.disabled = true;
        try {
            original = await findAdminProduct(pathId());
            $('#formTitle').textContent = `${original.name} 수정`;
            ['name', 'price', 'description'].forEach((k) => (f.elements[k].value = original[k] ?? '')); // ★ imageUrl 제거
            showPreview(original.imageUrl); // ★ 현재 이미지 미리보기
            btn.disabled = false;
        } catch (err) {
            toast(err.message, 'error');
        }
    }

    // ★ 파일을 고르면 바로 미리보기 (형식 · 크기는 여기서 먼저 확인)
    f.elements.imageFile.onchange = () => {
        clearErrors(f);
        const file = f.elements.imageFile.files[0];
        if (!file) return showPreview(original?.imageUrl);
        const msg = imageError(file);
        if (msg) {
            setFieldError(f.elements.imageFile, msg);
            f.elements.imageFile.value = '';
            return showPreview(original?.imageUrl);
        }
        showPreview(URL.createObjectURL(file));
    };

    f.onsubmit = (e) => {
        e.preventDefault();
        const v = read();
        if (!v) return;
        busy(btn, async () => {
            try {
                if (isNew) {
                    // ★ JSON body → FormData
                    const form = new FormData();
                    form.append('name', v.name);
                    form.append('price', v.price);
                    form.append('stock', v.stock);
                    form.append('status', v.status);
                    if (v.description) form.append('description', v.description);
                    if (v.imageFile) form.append('imageFile', v.imageFile);
                    await api.admin.createProduct(form);
                    flash('상품을 등록했어요', 'success');
                } else {
                    // ★ 바뀐 값만 FormData에 담음 (안 보낸 값은 서버에서 그대로 유지)
                    const form = new FormData();
                    ['name', 'price', 'description'].forEach((k) => {
                        if ((v[k] ?? '') !== (original[k] ?? '')) form.append(k, v[k]);
                    });
                    if (v.imageFile) form.append('imageFile', v.imageFile);
                    if (![...form.keys()].length) return toast('바뀐 내용이 없어요');
                    await api.admin.updateProduct(pathId(), form);
                    forget(pathId());
                    flash('저장했어요', 'success');
                }
                go('/admin/products');
            } catch (err) {
                if (!showServerErrors(f, err)) toast(err.message, 'error');
            }
        });
    };

    function read() {
        clearErrors(f);
        const el = f.elements;
        const v = {
            name: el.name.value.trim(),
            price: el.price.value === '' ? NaN : Number(el.price.value),
            description: el.description.value.trim(),
            imageFile: el.imageFile.files[0] || null, // ★ imageUrl → imageFile
        };
        let ok = true;
        const bad = (n, m) => {
            setFieldError(el[n], m);
            ok = false;
        };
        if (!v.name || v.name.length > 100) bad('name', '상품명을 1~100자로 입력해 주세요');
        if (!Number.isInteger(v.price) || v.price < 0) bad('price', '0 이상의 숫자를 입력해 주세요');
        if (v.imageFile && imageError(v.imageFile)) bad('imageFile', imageError(v.imageFile)); // ★
        if (isNew) {
            v.stock = el.stock.value === '' ? NaN : Number(el.stock.value);
            v.status = el.status.value;
            if (!Number.isInteger(v.stock) || v.stock < 0) bad('stock', '0 이상의 숫자를 입력해 주세요');
        }
        return ok ? v : null;
    }

    // ★ 이미지 형식 · 크기 확인 (문제 없으면 null)
    function imageError(file) {
        if (!IMAGE_TYPES.includes(file.type)) return 'JPG, PNG, WebP 형식의 이미지만 올릴 수 있어요';
        if (file.size > MAX_IMAGE_SIZE) return '이미지는 10MB 이하만 올릴 수 있어요';
        if (file.size === 0) return '빈 파일은 올릴 수 없어요';
        return null;
    }

    // ★ 미리보기 표시 (url이 없으면 숨김)
    function showPreview(url) {
        preview.hidden = !url;
        if (url) preview.src = url;
        else preview.removeAttribute('src');
    }
}