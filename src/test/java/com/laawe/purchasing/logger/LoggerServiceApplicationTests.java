package com.laawe.purchasing.logger;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = "gateway.shared-secret=test-gateway-secret")
class LoggerServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
