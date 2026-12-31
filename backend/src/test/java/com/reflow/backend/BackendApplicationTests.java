package com.reflow.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

// DB 연결까지 확인하는 테스트. DB 접속 환경변수가 없으면 건너뛴다.
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
