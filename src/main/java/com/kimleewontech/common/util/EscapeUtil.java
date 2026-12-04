package com.kimleewontech.common.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class EscapeUtil {
	public String escapeKeyword(String keyword) {
		// 기능 : 검색어를 LIKE 검색용으로 이스케이프 (없으면 null → 검색 조건 제외)
		if (keyword == null || keyword.isBlank()) {
			return null;
		}
		return keyword.strip()
			.replace("\\", "\\\\")
			.replace("%", "\\%")
			.replace("_", "\\_");
	}
}
