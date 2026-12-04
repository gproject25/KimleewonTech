package com.kimleewontech.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.admin.dto.request.AdminCreateRequest;
import com.kimleewontech.admin.dto.response.AdminCreateResponse;
import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.security.auth.AuthMember;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/admins")
public class AdminController {

	private final AdminService adminService;

	@PostMapping
	public ResponseEntity<ApiResponse<AdminCreateResponse>> createAdmin(
		@AuthenticationPrincipal AuthMember authMember, @Valid @RequestBody AdminCreateRequest request
	) {
		AdminCreateResponse response = adminService.createAdmin(authMember.getMemberId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, HttpStatus.CREATED));
	}

	@DeleteMapping("/{userId}")
	public ResponseEntity<Void> removeAdmin(
		@AuthenticationPrincipal AuthMember authMember, @PathVariable Long userId
	) {
		adminService.removeAdmin(authMember.getMemberId(), userId);
		return ResponseEntity.noContent().build();
	}
}
