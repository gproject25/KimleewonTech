package com.kimleewontech.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
	// 공통
	REQUEST_FORMAT_INVALID(HttpStatus.BAD_REQUEST, "COMMON_001", "잘못된 요청 형식입니다."),
	INVALID_INPUT(HttpStatus.BAD_REQUEST, "COMMON_002", "입력값이 올바르지 않습니다."),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON_003", "서버 내부 오류가 발생했습니다."),
	REQUEST_URL_INVALID(HttpStatus.NOT_FOUND, "COMMON_004", "URL 경로가 잘못되었습니다."),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON_005", "지원하지 않는 HTTP 메서드입니다."),
	DATA_INTEGRITY_VIOLATION(HttpStatus.CONFLICT, "COMMON_006", "데이터 무결성 위반이 발생했습니다."),

	// 인증 + 인가
	USER_UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "AUTH_001", "인증이 필요합니다."),
	INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH_002", "유효하지 않은 토큰입니다."),
	ACCESS_DENIED(HttpStatus.FORBIDDEN, "AUTH_003", "접근 권한이 없습니다."),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH_004", "이메일 또는 비밀번호가 올바르지 않습니다."),

	// 사용자
	DUPLICATE_EMAIL(HttpStatus.CONFLICT, "USER_001", "이미 가입한 이메일입니다."),
	USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_002", "회원을 찾을 수 없습니다."),
	INVALID_PASSWORD(HttpStatus.BAD_REQUEST, "USER_003", "비밀번호가 일치하지 않습니다."),

	// 상품
	PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "PRODUCT_001", "상품을 찾을 수 없습니다."),
	OUT_OF_STOCK(HttpStatus.CONFLICT, "PRODUCT_002", "재고가 부족하거나 주문할 수 없는 상품입니다."),
	INVALID_PRODUCT_PRICE(HttpStatus.BAD_REQUEST, "PRODUCT_003", "상품 가격은 0원 이상이어야 합니다."),
	INVALID_PRODUCT_STOCK(HttpStatus.BAD_REQUEST, "PRODUCT_004", "재고는 0개 이상이어야 합니다."),
	STOCK_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "PRODUCT_005", "재고는 재고 변경 API를 통해 수정해야 합니다."),

	// 카트
	CART_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "CART_001", "장바구니 항목을 찾을 수 없습니다."),

	//주문
	ORDER_AMOUNT_INVALID(HttpStatus.BAD_REQUEST, "ORDER_001", "결제 금액이 0원인 주문은 생성할 수 없습니다."),
	ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "ORDER_002", "주문을 찾을 수 없습니다."),
	ORDER_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "ORDER_003", "조회 기간이 올바르지 않습니다."),
	ORDER_ADDRESS_NOT_EDITABLE(HttpStatus.CONFLICT, "ORDER_004", "배송 준비가 시작된 주문은 배송지를 변경할 수 없습니다."),
	ORDER_NOT_CANCELLABLE(HttpStatus.CONFLICT, "ORDER_005", "결제대기 상태의 주문만 취소할 수 있습니다."),
	ORDER_STATUS_NOT_UPDATABLE(HttpStatus.CONFLICT, "ORDER_006", "다음 단계로 변경할 수 없는 주문 상태입니다."),
	ORDER_STATUS_CHANGED(HttpStatus.CONFLICT, "ORDER_007", "다른 처리로 주문 상태가 바뀌었습니다. 새로고침 후 다시 확인해 주세요."),

	//결제
	PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "PAYMENT_001", "결제 정보를 찾을 수 없습니다."),
	PAYMENT_NOT_PAID(HttpStatus.BAD_REQUEST, "PAYMENT_002", "결제가 완료되지 않았습니다."),
	AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "PAYMENT_003", "결제 금액이 일치하지 않습니다."),
	NOT_REFUNDABLE(HttpStatus.CONFLICT, "PAYMENT_004", "환불할 수 없는 주문입니다."),
	PAYMENT_CANCEL_FAILED(HttpStatus.BAD_GATEWAY, "PAYMENT_005", "결제 취소에 실패했습니다. 잠시 후 다시 시도해 주세요."),
	PAYMENT_STATUS_NOT_UPDATABLE(HttpStatus.CONFLICT, "PAYMENT_006", "변경할 수 없는 결제 상태입니다."),
	PAYMENT_GATEWAY_ERROR(HttpStatus.BAD_GATEWAY, "PAYMENT_007", "결제 서버와 통신에 실패했습니다. 잠시 후 다시 시도해 주세요."),

	// 관리자
	ALREADY_ADMIN(HttpStatus.CONFLICT, "ADMIN_001", "이미 관리자인 회원입니다."),
	ADMIN_NOT_FOUND(HttpStatus.NOT_FOUND, "ADMIN_002", "관리자가 아니거나 이미 해제된 회원입니다."),
	CANNOT_REVOKE_SELF(HttpStatus.CONFLICT, "ADMIN_003", "자기 자신은 관리자에서 해제할 수 없습니다."),
	CANNOT_DELETE_ADMIN_USER(
		HttpStatus.CONFLICT, "ADMIN_004", "관리자로 임명된 회원은 삭제할 수 없습니다. 먼저 관리자에서 해제해 주세요."
	),
	ORDER_IN_PROGRESS(HttpStatus.CONFLICT, "ADMIN_005", "진행 중인 주문이 있는 회원입니다."),
	DASHBOARD_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "ADMIN_006",
		"조회 기간이 올바르지 않습니다. (시작일은 종료일보다 늦을 수 없고, 최대 1년까지 조회할 수 있습니다)"),

	// 이미지
	IMAGE_UPLOAD_FAILED(HttpStatus.BAD_GATEWAY, "IMAGE_001", "이미지 업로드에 실패했습니다. 잠시 후 다시 시도해 주세요."),
	IMAGE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "IMAGE_002", "이미지는 10MB 이하만 업로드할 수 있습니다."),

	;

	private final HttpStatus status;
	private final String code;
	private final String message;
}
