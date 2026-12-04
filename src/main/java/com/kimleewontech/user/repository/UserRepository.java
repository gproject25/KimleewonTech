package com.kimleewontech.user.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.user.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

	boolean existsByEmail(String email);

	Optional<User> findByEmailAndDeletedAtIsNull(String email);

	Optional<User> findByIdAndDeletedAtIsNull(Long id);

	@Query("SELECT u FROM User u "
		+ "WHERE u.deletedAt IS NULL "
		+ "AND (:keyword IS NULL "
		+ "OR u.name LIKE CONCAT('%', :keyword, '%') ESCAPE '\\' "
		+ "OR u.email LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')")
	Page<User> findUsersByKeyword(@Param("keyword") String keyword, Pageable pageable);
}
