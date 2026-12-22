package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Puts the cache of the map responses in front of the map endpoints, after the security filters.
 */
@Configuration(proxyBeanMethods = false)
public class MapResponseCacheConfiguration {

    @Bean
    public MapResponseCache mapResponseCache() {
        return new MapResponseCache();
    }

    @Bean
    public FilterRegistrationBean<MapResponseCacheFilter> mapResponseCacheFilter(MapResponseCache cache) {
        var registration = new FilterRegistrationBean<>(new MapResponseCacheFilter(cache));
        registration.addUrlPatterns(MapResponseCache.MAPS_PATH, MapResponseCache.MAPS_PATH + "/*");
        return registration;
    }
}
