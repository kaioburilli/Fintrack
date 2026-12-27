package dev.fintrack.expenses;

import java.time.Clock;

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
class ExpenseWebConfiguration implements WebMvcConfigurer {
    @Bean
    Clock expenseClock() {
        return Clock.system(ExpenseValidator.REFERENCE_ZONE);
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
                if (summary || (request.getQueryString() != null && !request.getQueryString().isEmpty())) {
                    var parameters = request.getParameterMap();
                    if (!"GET".equals(request.getMethod()) || parameters.size() != 2
                            || !parameters.containsKey(summary ? "year" : "startDate")
                            || !parameters.containsKey(summary ? "month" : "endDate")
                            || parameters.values().stream().anyMatch(values -> values.length != 1)) {
                        throw new InvalidExpenseRequestException();
                    }
                }
                if ("GET".equals(request.getMethod()) && request.getInputStream().read() != -1) {
                    throw new InvalidExpenseRequestException();
                }
                return true;
            }
        }).addPathPatterns("/api/v1/expenses", "/api/v1/expenses/summary",
                "/api/v1/incomes", "/api/v1/financial-summary");
    }
}
