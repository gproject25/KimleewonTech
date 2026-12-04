package com.kimleewontech.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.user.dto.request.UserRemoveRequest;
import com.kimleewontech.user.dto.request.UserUpdateRequest;
import com.kimleewontech.user.dto.response.UserFindResponse;
import com.kimleewontech.user.dto.response.UserUpdateResponse;
import com.kimleewontech.user.facade.UserRemoveFacade;
import com.kimleewontech.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class UserController {
	// 속성
	private final UserService userService;
	private final UserRemoveFacade userRemoveFacade;

	// 기능
	// 1. 내 정보 조회
	@GetMapping
	public ResponseEntity<ApiResponse<UserFindResponse>> findMyInfo(
		@AuthenticationPrincipal AuthMember authMember) {

		// 1. 서비스 처리
		UserFindResponse response = userService.findMyInfo(authMember.getMemberId());

		// 2. 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 2. 내 정보 변경
	@PatchMapping
	public ResponseEntity<ApiResponse<UserUpdateResponse>> updateMyInfo(
		@AuthenticationPrincipal AuthMember authMember,
		@Valid @RequestBody UserUpdateRequest request) {

		// 1. 서비스 처리
		UserUpdateResponse response = userService.updateMyInfo(authMember.getMemberId(), request);

		// 2. 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 3. 회원 탈퇴
	@DeleteMapping
	public ResponseEntity<Void> removeMyAccount(
		@AuthenticationPrincipal AuthMember authMember,
		@Valid @RequestBody UserRemoveRequest request) {

		// 1. 서비스 처리
		userRemoveFacade.removeMyAccount(authMember.getMemberId(), request);

		// 2. 반환
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
}