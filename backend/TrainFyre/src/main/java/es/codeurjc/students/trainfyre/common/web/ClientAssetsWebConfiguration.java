package es.codeurjc.students.trainfyre.common.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/**
 * Serves the compiled files of the web client. The name of each one has a hash of its content, so a new version has
 * new names and browsers can keep the files for a year without asking for them again.
 */
@Configuration(proxyBeanMethods = false)
public class ClientAssetsWebConfiguration implements WebMvcConfigurer {

    private static final Duration MAX_AGE = Duration.ofDays(365);

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(MAX_AGE).cachePublic().immutable());
    }
}
