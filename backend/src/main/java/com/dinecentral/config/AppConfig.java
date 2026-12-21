package com.dinecentral.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @Configuration classes declare @Bean objects: things Spring creates once and injects
 * wherever they are needed. We expose a system Clock so services never call "now" directly.
 */
@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
