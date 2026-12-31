package com.reflow.backend.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

// 최소 보안 설정.
// 아직 로그인 기능이 없어 아래 API만 허용하고 나머지는 모두 막는다.
// CSRF 보호는 켜 둔다. 화면(React)이 토큰을 읽어 보낼 수 있도록 쿠키 방식으로 전달한다.
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // 415·406·500 등은 서버가 내부에서 /error로 다시 넘겨 응답을 만든다.
                        // 이 내부 이동까지 막으면 모든 오류가 401로 바뀐다. 밖에서 /error를 직접 부르는 것은 계속 막힌다.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        // 로그인 기능을 넣으면 아래 업무 API는 인증된 사용자만 허용하도록 바꿔야 한다.
                        .requestMatchers(HttpMethod.GET,
                                "/api/predict/next", "/api/waste/history", "/api/model/info",
                                "/api/simulations", "/api/simulations/*",
                                "/api/regions", "/api/regions/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/simulations/compare", "/api/simulations").permitAll()
                        .anyRequest().authenticated()
                )
                // 토큰을 XSRF-TOKEN 쿠키로 보내고, POST 요청의 X-XSRF-TOKEN 헤더와 같은지 검사한다.
                .csrf(csrf -> csrf.spa())
                // 인증되지 않은 요청은 로그인 화면으로 보내지 않고 401을 돌려준다.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        // CSRF 토큰이 없거나 틀리면 403을 돌려준다.
                        // sendError()를 쓰면 /error 경로가 다시 보안 검사에 걸려 401로 바뀌므로 상태만 직접 지정한다.
                        .accessDeniedHandler((request, response, e) ->
                                response.setStatus(HttpStatus.FORBIDDEN.value()))
                );

        return http.build();
    }

    // 아직 회원 기능이 없으므로 사용자 0명인 저장소를 등록한다.
    // 이 Bean이 없으면 Spring Boot가 임시 계정을 만들고 비밀번호를 로그에 출력한다.
    // 회원 기능을 넣을 때 DB 회원 정보를 읽는 UserDetailsService로 교체한다.
    @Bean
    public UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager();
    }
}
