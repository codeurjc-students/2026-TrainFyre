package es.codeurjc.students.trainfyre.common.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;

/**
 * Serves the PMTiles files of the base map from a directory of the server ({@code trainfyre.basemap.directory},
 * {@code ./basemap} by default), so the browser needs no external map service. PMTiles are read with HTTP range
 * requests, which the resource handler answers. A missing directory or file is just a 404: the map then draws
 * the lines without a base.
 */
@Configuration(proxyBeanMethods = false)
public class BasemapWebConfiguration implements WebMvcConfigurer {

    private static final Duration MAX_AGE = Duration.ofDays(1);

    private final Path directory;

    public BasemapWebConfiguration(@Value("${trainfyre.basemap.directory:./basemap}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/basemap/**")
                .addResourceLocations(directory.toUri().toString())
                .setCacheControl(CacheControl.maxAge(MAX_AGE).cachePublic())
                .setEtagGenerator(BasemapWebConfiguration::identityOf);
    }

    /** Changes when the file is replaced: the reader of the browser then discards the pieces it had. */
    private static String identityOf(Resource file) {
        try {
            return "\"" + file.lastModified() + "-" + file.contentLength() + "\"";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
