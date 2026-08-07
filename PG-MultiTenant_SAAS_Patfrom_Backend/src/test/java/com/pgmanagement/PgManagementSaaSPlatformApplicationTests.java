package com.pgmanagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Was previously in package com.demo, at src/test/java/com/demo/... — a different
// package tree than com.pgmanagement.PgManagementSaaSPlatformApplication. @SpringBootTest
// without an explicit `classes=` walks UP the test class's own package looking for
// @SpringBootConfiguration, so it could never have found the real app config; this test
// would fail with "Unable to find a @SpringBootConfiguration" the moment anyone ran it.
// Moved into the real package so the context actually loads.
@SpringBootTest
class PgManagementSaaSPlatformApplicationTests {

	@Test
	void contextLoads() {
	}

}
