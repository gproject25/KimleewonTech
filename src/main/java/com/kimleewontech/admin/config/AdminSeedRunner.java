package com.kimleewontech.admin.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.admin.repository.AdminRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.dto.request.UserCreateRequest;
import com.kimleewontech.user.dto.response.UserCreateResponse;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.AuthService;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 앱이 뜰 때 SUPER 관리자가 하나도 없으면 설정값(admin.seed.*)으로 SUPER 계정을 만든다.
 *
 * <ul>
 *   <li>설정이 없거나 SUPER가 이미 있으면 건너뛴다. (재시작해도 중복 생성 안 됨)</li>
 *   <li>같은 이메일 회원이 이미 있으면 만들지 않고 경고 로그만 남긴다.</li>
 *   <li>회원 생성 · 관리자 저장은 한 트랜잭션: 하나라도 실패하면 둘 다 취소된다.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminSeedProperties.class)
public class AdminSeedRunner implements ApplicationRunner {

	private final AdminSeedProperties adminSeedProperties;
	private final AdminRepository adminRepository;
	private final AuthService authService;
	private final UserService userService;
	private final TransactionTemplate transactionTemplate;

	@Override
	public void run(ApplicationArguments args) {
		if (!adminSeedProperties.isConfigured()) {
			log.warn("[관리자 시드] admin.seed 설정이 없어 SUPER 관리자를 만들지 않습니다.");
			return;
		}

		if (adminRepository.existsByAdminLevelAndDeletedAtIsNull(AdminLevel.SUPER)) {
			log.info("[관리자 시드] SUPER 관리자가 이미 있어 건너뜁니다.");
			return;
		}

		// 예외는 트랜잭션 바깥에서 잡는다 (안에서 잡으면 롤백 표시 때문에 커밋 시 앱 시작 실패)
		try {
			transactionTemplate.executeWithoutResult(status -> createSuperAdmin());
			log.info("[관리자 시드] SUPER 관리자를 만들었습니다.");
		} catch (BusinessException e) {
			if (e.getErrorCode() != ErrorCode.DUPLICATE_EMAIL) {
				throw e;
			}
			log.warn("[관리자 시드] 같은 이메일의 회원이 이미 있어 SUPER 관리자를 만들지 않습니다.");
		}
	}

	// 기존 회원가입으로 회원을 만들고 SUPER로 임명
	private void createSuperAdmin() {
		UserCreateResponse response = authService.createUser(UserCreateRequest.of(
			adminSeedProperties.getName(),
			adminSeedProperties.getEmail(),
			adminSeedProperties.getPassword(),
			adminSeedProperties.getPhone()));

		User user = userService.findUser(response.getUserId());
		adminRepository.save(Admin.create(user, AdminLevel.SUPER));
	}
}