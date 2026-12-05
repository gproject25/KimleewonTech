package com.kimleewontech.user.service;

import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.util.EscapeUtil;
import com.kimleewontech.user.dto.info.UserOrderDetailedInfo;
import com.kimleewontech.user.dto.request.UserUpdateRequest;
import com.kimleewontech.user.dto.response.UserFindResponse;
import com.kimleewontech.user.dto.response.UserUpdateResponse;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
	// 속성
	private final UserRepository userRepository;
	private final AuditorAware<Long> auditorAware;

	// 기능
	// 1. 내 정보 조회
	public UserFindResponse findMyInfo(Long userId) {
		return UserFindResponse.from(findUser(userId));
	}

	// 2. 내 정보 변경
	@Transactional
	public UserUpdateResponse updateMyInfo(Long userId, UserUpdateRequest request) {
		User user = findUser(userId);
		user.updatePhone(request.getPhone());
		return UserUpdateResponse.from(user);
	}

	// 3. 회원 조회
	public User findUser(Long userId) {
		return userRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
	}

	// 4. 회원 목록 조회 (다른 도메인 공용, 이름·이메일 검색)
	public Page<User> findUsers(String keyword, Pageable pageable) {
		return userRepository.findUsersByKeyword(EscapeUtil.escapeKeyword(keyword), pageable);
	}

	// 5. 회원 삭제 (다른 도메인 공용)
	@Transactional
	public void removeUser(Long userId) {

		// 1. 회원 조회
		User user = findUser(userId);

		// 2. 삭제한 사람 (현재 로그인한 회원 id, 없으면 0)
		Long deletedBy = auditorAware.getCurrentAuditor().orElse(null);

		// 3. 소프트 삭제 (deleted_at, deleted_by 기록)
		user.softDelete(deletedBy);
	}

	// 관리자 주문 상세에서 사용
	public UserOrderDetailedInfo findOrderDetailedInfo(Long userId) {

		//탈퇴/삭제된 회원도 조회
		User user = userRepository.findById(userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

		return UserOrderDetailedInfo.from(user);
	}
}