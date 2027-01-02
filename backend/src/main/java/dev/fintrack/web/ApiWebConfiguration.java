package dev.fintrack.web;

import dev.fintrack.validation.InvalidRequestException;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Collections;
import dev.fintrack.entries.EntryVersion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
class ApiWebConfiguration implements WebMvcConfigurer {
    @Bean
    Clock referenceClock() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/v1/expenses")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type", "Accept")
                .allowCredentials(false);
        registry.addMapping("/api/v1/expenses/summary")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET")
                .allowedHeaders("Content-Type", "Accept")
                .allowCredentials(false);
        for (String route : new String[] {"/api/v1/expenses/{id}", "/api/v1/incomes/{id}"}) {
            registry.addMapping(route)
                    .allowedOrigins("http://localhost:3000")
                    .allowedMethods("GET", "PUT")
                    .allowedHeaders("Content-Type", "Accept", "If-Match")
                    .exposedHeaders("ETag")
                    .allowCredentials(false);
        }
        registry.addMapping("/api/v1/incomes")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type", "Accept")
                .allowCredentials(false);
        registry.addMapping("/api/v1/financial-summary")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET")
                .allowedHeaders("Content-Type", "Accept")
                .allowCredentials(false);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                if (CorsUtils.isPreFlightRequest(request)) return true;
                boolean summary = "/api/v1/expenses/summary".equals(request.getServletPath())
                        || "/api/v1/financial-summary".equals(request.getServletPath());
                boolean individual = !summary && request.getServletPath().matches("/api/v1/(expenses|incomes)/[^/]+");
                if (individual) {
                    EntryVersion.id(request.getServletPath().substring(request.getServletPath().lastIndexOf('/') + 1));
                    if (request.getQueryString() != null && !request.getQueryString().isEmpty()) {
                        throw new InvalidRequestException();
                    }
                    if ("PUT".equals(request.getMethod())) {
                        EntryVersion.header(Collections.list(request.getHeaders("If-Match")));
                    }
                }
                if (!individual && (summary || (request.getQueryString() != null && !request.getQueryString().isEmpty()))) {
                    var parameters = request.getParameterMap();
                    if (!"GET".equals(request.getMethod()) || parameters.size() != 2
                            || !parameters.containsKey(summary ? "year" : "startDate")
                            || !parameters.containsKey(summary ? "month" : "endDate")
                            || parameters.values().stream().anyMatch(values -> values.length != 1)) {
                        throw new InvalidRequestException();
                    }
                }
                if ("GET".equals(request.getMethod()) && request.getInputStream().read() != -1) {
                    throw new InvalidRequestException();
                }
                return true;
            }
        }).addPathPatterns("/api/v1/expenses", "/api/v1/expenses/summary",
                "/api/v1/incomes", "/api/v1/financial-summary", "/api/v1/expenses/{id}", "/api/v1/incomes/{id}");
    }
}
