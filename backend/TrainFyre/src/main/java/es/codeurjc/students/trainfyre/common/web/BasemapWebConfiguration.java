package es.codeurjc.students.trainfyre.common.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Serves the PMTiles files of the base map from a directory of the server, so the browser needs no external map
 * service. PMTiles are read with HTTP range requests, which the resource handler answers.
 */
@Configuration(proxyBeanMethods = false)
public class BasemapWebConfiguration implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        throw new UnsupportedOperationException("not implemented");
    }
}
