package com.minimal.streaming.infra.interceptor;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Provider
@ApplicationScoped
public class CorsResponseFilter implements ContainerResponseFilter {

    @ConfigProperty(name = "api.cors.allowed-origins", defaultValue = "http://localhost:3000")
    String allowedOriginsConfig;

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        String origin = request.getHeaderString("Origin");
        if (origin == null) return;
        if (response.getHeaders().containsKey("Access-Control-Allow-Origin")) return;

        Set<String> allowed = Arrays.stream(allowedOriginsConfig.split(","))
                .map(String::trim)
                .collect(Collectors.toSet());

        if (allowed.contains(origin) || allowed.contains("*")) {
            response.getHeaders().putSingle("Access-Control-Allow-Origin", origin);
            response.getHeaders().putSingle("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
            response.getHeaders().putSingle("Access-Control-Allow-Headers", "Content-Type, Accept, Authorization");
            response.getHeaders().putSingle("Vary", "Origin");
        }
    }
}
