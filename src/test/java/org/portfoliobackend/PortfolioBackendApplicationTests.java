package org.portfoliobackend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIf("org.portfoliobackend.MongoConfigured#configured")
class PortfolioBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
