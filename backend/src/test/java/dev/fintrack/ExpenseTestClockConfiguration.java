package dev.fintrack;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
class ExpenseTestClockConfiguration {
    @Bean
    @Primary
    Clock testClock() {
        return Clock.fixed(Instant.parse("2026-12-20T02:59:59Z"), ZoneOffset.UTC);
    }
}
