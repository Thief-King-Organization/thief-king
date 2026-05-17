package com.example.thief_king;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
	"spring.docker.compose.enabled=true",
	"spring.docker.compose.file=../docker-compose.yaml"
})
class ThiefKingApplicationTests {

	@Test
	void contextLoads() {
	}

}
