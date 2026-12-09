package com.marketplace.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.marketplace.ms1.Ms1Application;

// Points the test at the MS1 application class, because this test
// lives in a different package from Ms1Application.
@SpringBootTest(classes = Ms1Application.class)
class Ms1ApplicationTests {

	@Test
	void contextLoads() {
	}

}