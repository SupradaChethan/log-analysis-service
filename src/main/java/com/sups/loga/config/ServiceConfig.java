package com.sups.loga.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "services")
@Data
public class ServiceConfig {

    private Map<String, ServiceDetails> registry = new HashMap<>();

    @Data
    public static class ServiceDetails {
        private String name;
        private String description;
        private String logPath;
        private String codebasePath;
        private String environment;
    }
}
