package es.codeurjc.students.trainfyre.common.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Serves the compiled files of the web client. The name of each one has a hash of its content, so a new version has
 * new names and browsers can keep the files for a year without asking for them again.
 */
@Configuration(proxyBeanMethods = false)
public class ClientAssetsWebConfiguration implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Red phase: not implemented yet.
    }
}
