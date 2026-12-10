package tn.isims.oliveconnect;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "oliveconnect.base.en-memoire=true")   // base BaseX temporaire (étape 8)
class OliveConnectApplicationTests {

	@Test
	void contextLoads() {
	}

}
