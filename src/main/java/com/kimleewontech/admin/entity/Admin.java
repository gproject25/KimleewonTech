package com.kimleewontech.admin.entity;

import java.time.LocalDateTime;

import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.common.entity.BaseEntity;
import com.kimleewontech.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "admins")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Admin extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", unique = true)
	private User user;

	@Enumerated(EnumType.STRING)
	@Column(name = "admin_level", nullable = false, length = 20)
	private AdminLevel adminLevel;

	// 임명시각, 재임명하면 갱신된다.
	@Column(name = "appointed_at")
	private LocalDateTime appointedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Admin(User user, AdminLevel adminLevel) {
		this.user = user;
		this.adminLevel = adminLevel;
		this.appointedAt = LocalDateTime.now();
	}

	public static Admin create(User user, AdminLevel adminLevel) {
		return Admin.builder().user(user).adminLevel(adminLevel).build();
	}

	public boolean isSuper() {
		return adminLevel == AdminLevel.SUPER;
	}

	// user_id가 UNIQUE라 해제된 관리자를 다시 임명할 때는 새로 만들지 않고 기존행을 복구한다.
	public void reappoint(AdminLevel adminLevel) {
		restore();
		this.adminLevel = adminLevel;
		this.appointedAt = LocalDateTime.now();
	}
}
