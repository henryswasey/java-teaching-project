package com.example.gatekeeper.service;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Registered first, so a rejected v1 request still gets the retirement notice.
        registry.addInterceptor(new V1DeprecationInterceptor()).addPathPatterns("/v1/**");
        // Every API address needs the identity header, including versions added later.
        // /error is Spring's own error page. The Actuator health check is not affected.
        registry.addInterceptor(new RequiredIdentityInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/error");
    }
}
