package com.reflow.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

// T2 단계의 최소 보안 설정.
// 로그인·회원 기능은 T5·T6에서 구현한다. 지금은 아래 GET API만 임시로 허용하고 나머지는 모두 막는다.
// CSRF 보호는 기본값(활성화)을 그대로 유지한다.
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        // TODO(T6): 승인제 도입 시 아래 업무 API는 인증된 ACTIVE 사용자만 허용하도록 변경
                        .requestMatchers(HttpMethod.GET,
                                "/api/predict/next", "/api/waste/history", "/api/model/info").permitAll()
                        .anyRequest().authenticated()
                )
                // 인증되지 않은 요청은 로그인 화면으로 보내지 않고 401을 돌려준다(PRD 7장).
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                );

        return http.build();
    }

    // 아직 회원 기능이 없으므로 사용자 0명인 저장소를 등록한다.
    // 이 Bean이 없으면 Spring Boot가 임시 계정을 만들고 비밀번호를 로그에 출력한다.
    // TODO(T6): DB 회원 정보를 읽는 UserDetailsService로 교체
    @Bean
    public UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager();
    }
}
