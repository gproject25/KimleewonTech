package com.kimleewontech.admin.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;

public interface AdminRepository extends JpaRepository<Admin, Long> {

	boolean existsByUserIdAndDeletedAtIsNull(Long userId);

	Optional<Admin> findByUserIdAndDeletedAtIsNull(Long userId);

	Optional<Admin> findByUserId(Long userId);

	// 여러 회원 중에 해제되지 않은 관리자만 한 번에 조회합니다.
	List<Admin> findAllByUserIdInAndDeletedAtIsNull(List<Long> userIds);

	// 삭제되지 않은 해당 등급 관리자가 있는지 확인합니다. (첫 SUPER 시드에서 사용)
	boolean existsByAdminLevelAndDeletedAtIsNull(AdminLevel adminLevel);
}
