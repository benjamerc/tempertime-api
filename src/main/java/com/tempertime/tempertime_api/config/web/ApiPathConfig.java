package com.tempertime.tempertime_api.config.web;

import com.tempertime.tempertime_api.TempertimeApiApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiPathConfig implements WebMvcConfigurer {

    private final String apiBasePath;

    public ApiPathConfig(@Value("${application.api.base-path}") String apiBasePath) {
        this.apiBasePath = apiBasePath;
    }

    // Restricted to the application's package, so the Springdoc controllers are not moved under the base path.
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(apiBasePath, HandlerTypePredicate.forAnnotation(RestController.class)
                .and(HandlerTypePredicate.forBasePackageClass(TempertimeApiApplication.class)));
    }
}
