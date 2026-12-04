package com.kimleewontech.common.exception;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.response.ValidationErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	// HTTP 요청 형식 예외 처리
	@ExceptionHandler({
		HttpMessageNotReadableException.class,
		MethodArgumentTypeMismatchException.class,
		MissingServletRequestParameterException.class,
		HttpMediaTypeNotSupportedException.class
	})
	public ResponseEntity<ApiResponse<Void>> handleHttpFormatException(HttpServletRequest request, Exception e) {
		printWarnLog(request, e.getMessage());
		return buildResponseEntity(ErrorCode.REQUEST_FORMAT_INVALID);
	}

	// Bean Validation 예외 처리
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Void>> handleValidationException(HttpServletRequest request,
		MethodArgumentNotValidException e) {
		BindingResult bindingResult = e.getBindingResult();
		List<ValidationErrorResponse> validationErrors = e.getBindingResult().getFieldErrors().stream().map(error ->
			new ValidationErrorResponse(
				error.getField(),
				error.isBindingFailure() ? bindingFailureMessage(bindingResult, error) : error.getDefaultMessage()
			)).toList();
		return handleValidationErrors(request, validationErrors);
	}

	// Controller 메서드 파라미터 검증 예외 처리
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ApiResponse<Void>> handleHandlerMethodValidationException(
		HttpServletRequest request,
		HandlerMethodValidationException e
	) {
		List<ValidationErrorResponse> validationErrors = e.getParameterValidationResults().stream()
			.flatMap(result -> result.getResolvableErrors().stream()
				.map(error -> new ValidationErrorResponse(
					result.getMethodParameter().getParameterName(),
					error.getDefaultMessage()
				))
			)
			.toList();
		return handleValidationErrors(request, validationErrors);
	}

	// 잘못된 URL 요청을 처리
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleNoResourceFoundException(HttpServletRequest request,
		NoResourceFoundException e) {
		printWarnLog(request, e.getMessage());
		return buildResponseEntity(ErrorCode.REQUEST_URL_INVALID);
	}

	// 요청 파라미터 제약 조건 위반 처리
	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(HttpServletRequest request,
		ConstraintViolationException e) {

		List<ValidationErrorResponse> validationErrors = e.getConstraintViolations()
			.stream()
			.map(violation -> new ValidationErrorResponse(
				violation.getPropertyPath().toString(),
				violation.getMessage()
			))
			.toList();

		return handleValidationErrors(request, validationErrors);
	}

	// 커스텀 비즈니스 예외 처리
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<Void>> handleBusinessException(
		HttpServletRequest request,
		BusinessException e
	) {
		printWarnLog(request, e.getMessage());
		return buildResponseEntity(e.getErrorCode());
	}

	// DB 무결성 위반 예외 처리
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolationException(
		HttpServletRequest request,
		DataIntegrityViolationException e
	) {
		printErrorLog(request, e);
		return buildResponseEntity(ErrorCode.DATA_INTEGRITY_VIOLATION);
	}

	// 잘못된 HTTP 메서드 요청 처리
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiResponse<Void>> handleHttpRequestMethodNotSupportedException(
		HttpServletRequest request,
		HttpRequestMethodNotSupportedException e
	) {
		printWarnLog(request, e.getMessage());
		return buildResponseEntity(ErrorCode.METHOD_NOT_ALLOWED);
	}

	// 메서드 보안(@PreAuthorize) 권한 부족 처리
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(
		HttpServletRequest request,
		AccessDeniedException e
	) {
		printWarnLog(request, e.getMessage());
		return buildResponseEntity(ErrorCode.ACCESS_DENIED);
	}

	// 업로드 파일 크기 초가 10mb
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceededException(
		HttpServletRequest request,
		MaxUploadSizeExceededException e
	) {
		printWarnLog(request, e.getMessage());
		return buildResponseEntity(ErrorCode.IMAGE_TOO_LARGE);
	}

	// Default 예외 처리
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleException(
		HttpServletRequest request,
		Exception e
	) {
		printErrorLog(request, e);
		return buildResponseEntity(ErrorCode.INTERNAL_ERROR);
	}

	// ============================== Response ===============================

	private ResponseEntity<ApiResponse<Void>> buildResponseEntity(ErrorCode errorCode) {
		return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
	}

	private ResponseEntity<ApiResponse<Void>> handleValidationErrors(HttpServletRequest request,
		List<ValidationErrorResponse> validationErrors) {

		String message = validationErrors.stream()
			.map(error -> error.getField() + ": " + error.getMessage())
			.collect(Collectors.joining(", "));

		printWarnLog(request, message);
		return buildValidationResponseEntity(ErrorCode.INVALID_INPUT, validationErrors);
	}

	private ResponseEntity<ApiResponse<Void>> buildValidationResponseEntity(ErrorCode errorCode,
		List<ValidationErrorResponse> validationErrors) {
		return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode, validationErrors));
	}

	// 타입 변환 실패 안내 문구 (필드 타입에 맞게)
	private String bindingFailureMessage(BindingResult bindingResult, FieldError error) {
		Class<?> type = bindingResult.getFieldType(error.getField());
		if (type == null) {
			return "입력 형식이 올바르지 않습니다.";
		}

		// enum: 허용 값 목록 안내
		if (type.isEnum()) {
			String allowed = Arrays.stream(type.getEnumConstants())
				.map(constant -> ((Enum<?>)constant).name())
				.collect(Collectors.joining(", "));
			return allowed + " 중 하나를 입력해 주세요.";
		}
		// 숫자: Long/Integer 등 (int 같은 기본형 포함)
		if (Number.class.isAssignableFrom(type) || (type.isPrimitive() && type != boolean.class)) {
			return "숫자를 입력해 주세요.";
		}

		// 날짜: LocalDate
		if (type == LocalDate.class) {
			return "날짜는 yyyy-MM-dd 형식으로 입력해 주세요.";
		}

		return "입력 형식이 올바르지 않습니다.";
	}

	// 예상 가능 -> warn
	private void printWarnLog(HttpServletRequest request, String message) {
		log.warn("[API - WARN] {} {} - {}",
			request.getMethod(),
			request.getRequestURI(),
			message
		);
	}

	// 예상 못 한 -> error
	private void printErrorLog(HttpServletRequest request, Exception e) {
		log.error("[API - ERROR] {} {} - {}",
			request.getMethod(),
			request.getRequestURI(),
			e.getMessage(),
			e
		);
	}
}
