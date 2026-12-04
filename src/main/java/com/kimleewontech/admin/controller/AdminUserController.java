package com.kimleewontech.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.admin.dto.request.AdminUserSearchRequest;
import com.kimleewontech.admin.dto.response.AdminUserFindResponse;
import com.kimleewontech.admin.service.AdminUserService;
import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.response.PageResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자의 회원 관리 API (회원 목록, 회원 삭제)
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/users")
public class AdminUserController {

	private final AdminUserService adminUserService;

	// 관리자 회원 목록: 이름·이메일 검색, 페이징 (주문 수·결제 금액, 관리자 등급 포함)
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<AdminUserFindResponse>>> findUsers(
		@Valid @ModelAttribute AdminUserSearchRequest request
	) {
		PageResponse<AdminUserFindResponse> response =
			adminUserService.findUsers(request.getKeyword(), request.toPageable());
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 관리자 회원 삭제: 관리자면 먼저 해제해야 하고, 진행 중인 주문이 있으면 삭제할 수 없습니다.
	@DeleteMapping("/{userId}")
	public ResponseEntity<Void> removeUser(@PathVariable Long userId) {
		adminUserService.removeUser(userId);
		return ResponseEntity.noContent().build();
	}
}