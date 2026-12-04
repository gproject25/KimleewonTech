package com.kimleewontech.admin.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.dto.request.AdminCreateRequest;
import com.kimleewontech.admin.dto.response.AdminCreateResponse;
import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.admin.repository.AdminRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

	private final AdminRepository adminRepository;
	private final UserService userService;

	public boolean isAdmin(Long userId) {
		return adminRepository.existsByUserIdAndDeletedAtIsNull(userId);
	}

	public Optional<AdminLevel> findAdminLevel(Long userId) {
		return adminRepository.findByUserIdAndDeletedAtIsNull(userId).map(Admin::getAdminLevel);
	}

	public Admin findAdmin(Long userId) {
		return adminRepository.findByUserIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ADMIN_NOT_FOUND));
	}

	// 회원 목록용: 여러 회원의 관리자 등급을 한 번에 조회합니다. (관리자가 아닌 회원은 Map에 없습니다.)
	public Map<Long, AdminLevel> findAdminLevels(List<Long> userIds) {
		if (userIds.isEmpty()) {
			return new HashMap<>();
		}

		List<Admin> admins = adminRepository.findAllByUserIdInAndDeletedAtIsNull(userIds);

		Map<Long, AdminLevel> adminLevels = new HashMap<>();
		for (Admin admin : admins) {
			adminLevels.put(admin.getUser().getId(), admin.getAdminLevel());
		}
		return adminLevels;
	}

	@Transactional
	public AdminCreateResponse createAdmin(Long loginUserId, AdminCreateRequest request) {
		validateSuper(loginUserId);

		User user = userService.findUser(request.getUserId());
		Optional<Admin> foundAdmin = adminRepository.findByUserId(user.getId());

		if (foundAdmin.isEmpty()) {
			Admin admin = adminRepository.save(Admin.create(user, request.getAdminLevel()));
			return AdminCreateResponse.from(admin);
		}

		Admin admin = foundAdmin.get();
		if (!admin.isDeleted()) {
			throw new BusinessException(ErrorCode.ALREADY_ADMIN);
		}
		admin.reappoint(request.getAdminLevel());
		return AdminCreateResponse.from(admin);
	}

	@Transactional
	public void removeAdmin(Long loginUserId, Long userId) {
		if (loginUserId.equals(userId)) {
			throw new BusinessException(ErrorCode.CANNOT_REVOKE_SELF);
		}
		validateSuper(loginUserId);

		Admin admin = findAdmin(userId);
		admin.softDelete(loginUserId);
	}

	// 토큰의 권한은 로그인 시점 값이라, 해제되거나 등급이 바뀐 SUPER가 남은 토큰으로 임명·해제하지 못하게 DB에서 한 번 더 확인합니다.
	private void validateSuper(Long loginUserId) {
		boolean isSuper = adminRepository.findByUserIdAndDeletedAtIsNull(loginUserId)
			.map(Admin::isSuper)
			.orElse(false);
		if (!isSuper) {
			throw new BusinessException(ErrorCode.ACCESS_DENIED);
		}
	}
}