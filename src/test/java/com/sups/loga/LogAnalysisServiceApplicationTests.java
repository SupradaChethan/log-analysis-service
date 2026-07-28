package com.sups.loga;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "azure.openai.endpoint=https://test.openai.azure.com/",
    "azure.openai.api-key=test-key",
    "azure.openai.deployment-name=test-deployment"
})
class LogAnalysisServiceApplicationTests {

    @Test
    void contextLoads() {
        // Test that the Spring context loads successfully
    }
}
