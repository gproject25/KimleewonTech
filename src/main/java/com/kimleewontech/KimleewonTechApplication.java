package com.kimleewontech;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class KimleewonTechApplication {

	public static void main(String[] args) {
		// 실행 환경(로컬 KST PC, 배포 서버)과 상관없이 서버 시간을 UTC로 고정
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(KimleewonTechApplication.class, args);
	}
}
