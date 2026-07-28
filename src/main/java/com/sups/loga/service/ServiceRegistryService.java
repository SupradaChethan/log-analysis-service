package com.sups.loga.service;

import com.sups.loga.config.ServiceConfig;
import com.sups.loga.model.ServiceInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServiceRegistryService {

    private final ServiceConfig serviceConfig;

    public List<ServiceInfo> getAvailableServices() {
        return serviceConfig.getRegistry().entrySet().stream()
                .map(entry -> ServiceInfo.builder()
                        .id(entry.getKey())
                        .name(entry.getValue().getName())
                        .description(entry.getValue().getDescription())
                        .environment(entry.getValue().getEnvironment())
                        .build())
                .collect(Collectors.toList());
    }

    public ServiceConfig.ServiceDetails getServiceDetails(String serviceName) {
        return serviceConfig.getRegistry().get(serviceName);
    }

    public boolean serviceExists(String serviceName) {
        return serviceName != null && serviceConfig.getRegistry().containsKey(serviceName);
    }
}
