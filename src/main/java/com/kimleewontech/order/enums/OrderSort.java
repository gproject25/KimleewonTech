package com.kimleewontech.order.enums;

import static org.springframework.data.domain.Sort.Direction.*;

import org.springframework.data.domain.Sort;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderSort {
	LATEST(Sort.by(DESC, "id")), // 최신순 (기본)
	OLDEST(Sort.by(ASC, "id"));  // 오래된 순

	private final Sort sort;
}
