package com.kimleewontech.common.config;

import java.io.IOException;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.filter.JwtAuthFilter;
import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.security.jwt.JwtProvider;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {
	private final ObjectMapper objectMapper;
	private final JwtProvider jwtProvider;

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		return http
			.csrf(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

			// 401: 토큰 없음 / 만료 / 위조
			// 403: 로그인은 했지만 권한 부족
			.exceptionHandling(exception -> exception
				.authenticationEntryPoint((request, response, authException) -> {
					ErrorCode errorCode = (ErrorCode)request.getAttribute("authError");
					writeError(request, response, errorCode != null ? errorCode : ErrorCode.USER_UNAUTHORIZED);
				})
				.accessDeniedHandler((request, response, accessDeniedException) ->
					writeError(request, response, ErrorCode.ACCESS_DENIED))
			)

			// 권한
			.authorizeHttpRequests(auth -> auth
				// 화면 (Thymeleaf)
				.requestMatchers(PathRequest.toStaticResources().atCommonLocations())
				.permitAll()  // css, js, images, favicon
				.requestMatchers(HttpMethod.GET, "/", "/signup", "/login", "/cart", "/checkout",
					"/products/**", "/orders/**", "/mypage/**", "/admin/**")
				.permitAll()
				.requestMatchers("/error")
				.permitAll()

				// Api
				.requestMatchers(HttpMethod.POST, "/api/payment/webhooks")
				.permitAll()
				.requestMatchers(HttpMethod.GET, "/actuator/health")
				.permitAll()
				.requestMatchers("/api/auth/signup", "/api/auth/login")
				.permitAll()
				.requestMatchers(HttpMethod.GET, "/api/customer/products", "/api/customer/products/**")
				.permitAll()
				.requestMatchers(
					"/api/customer/carts/**",
					"/api/customer/orders/**",
					"/api/customer/payments/**"
				)
				.hasRole("USER")
				.requestMatchers("/api/admin/admins/**")
				.hasAuthority("ADMIN_SUPER")
				.requestMatchers("/api/admin/**")
				.hasRole("ADMIN")

				.anyRequest()
				.authenticated()
			)
			.addFilterBefore(new JwtAuthFilter(jwtProvider), UsernamePasswordAuthenticationFilter.class)
			.build();
	}

	// 401/403 공통 응답 + log
	private void writeError(HttpServletRequest request, HttpServletResponse response, ErrorCode errorCode) throws
		IOException {
		log.warn("[SECURITY - WARN] {} {} - {}",
			request.getMethod(),
			request.getRequestURI(),
			errorCode.name()
		);

		response.setStatus(errorCode.getStatus().value());
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(errorCode)));
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}

