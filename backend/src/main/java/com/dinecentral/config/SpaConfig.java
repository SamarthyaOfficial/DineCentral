package com.dinecentral.config;

import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the built website from inside the backend (production image only; in development the Vite server
 * does it). The site is a single-page app: an address like /orders/5 is not a file, so we answer with
 * index.html and let the browser code show the right screen. API addresses never fall back to it.
 */
@Configuration
public class SpaConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String path, Resource location) throws IOException {
                        Resource file = super.getResource(path, location);
                        if (file != null) {
                            return file;
                        }
                        boolean page = !path.startsWith("api/") && !path.startsWith("actuator") && !path.contains(".");
                        Resource index = new ClassPathResource("static/index.html");
                        return page && index.exists() ? index : null;
                    }
                });
    }
}
