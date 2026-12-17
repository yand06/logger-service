package com.laawe.purchasing.logger;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "gateway.shared-secret=test-gateway-secret")
class LoggerServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
