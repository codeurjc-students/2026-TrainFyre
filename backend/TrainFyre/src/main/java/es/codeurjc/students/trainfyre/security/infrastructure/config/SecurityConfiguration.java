package es.codeurjc.students.trainfyre.security.infrastructure.config;

import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.frameoptions.XFrameOptionsHeaderWriter;
import org.springframework.security.web.header.writers.frameoptions.XFrameOptionsHeaderWriter.XFrameOptionsMode;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfiguration {

    /** Fewer than the threads of the server, so that a wave of sign-ins always leaves some for the rest of the web. */
    private static final int MAX_PASSWORDS_WAITING = 20;

    private static final String UNUSED_PERMISSIONS = "camera=(), microphone=(), geolocation=(), payment=()";

    /** What any web can show inside its own pages: public data, without a session or anything that can be changed. */
    private static final RequestMatcher BOXES = PathPatternRequestMatcher.pathPattern("/insertar/{box:estado|resumen|incidencias|puntualidad|comparativa}");

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticatedUserJwtConverter jwtAuthenticationConverter
    ) {

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::disable)
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN))
                        .permissionsPolicyHeader(permissions -> permissions.policy(UNUSED_PERMISSIONS))
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
                                new NegatedRequestMatcher(BOXES), new XFrameOptionsHeaderWriter(XFrameOptionsMode.DENY))))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/assets/**",
                                "/logo.jpg",
                                "/favicon.ico"
                        ).permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v2/auth/login", "/api/v2/auth/password-recovery",
                                "/api/v2/auth/password-reset").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v2/users", "/api/v2/users/email-confirmation").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v2/incidences", "/api/v2/incidences/{id}").permitAll()
                        .requestMatchers("/api/v2/incidences/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/v2/maps/**").permitAll()
                        .requestMatchers("/api/v2/maps/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/v2/statistics", "/api/v2/statistics/lines", "/api/v2/statistics/range", "/api/v2/statistics/days").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v2/statistics/punctuality", "/api/v2/statistics/punctuality/lines").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v2/trips/running", "/api/v2/trips/departures").permitAll()
                        .requestMatchers("/api/v2/sources").hasRole(Role.ADMIN.name())
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));

        return http.build();
    }

    @Configuration(proxyBeanMethods = false)
    @Profile("dev")
    public static class DevSwaggerSecurityConfiguration {

        @Bean
        @Order(1)
        public SecurityFilterChain swaggerSecurityFilterChain(HttpSecurity http) {
            http
                    .securityMatcher("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs.yaml", "/v3/api-docs/**")
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(session -> session
                            .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

            return http.build();
        }
    }

    /**
     * Only the API looks at the origin. The browser also sends it for the scripts and styles of the web, which are public and
     * can be served on any port.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(properties.cors().allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setExposedHeaders(List.of(HttpHeaders.RETRY_AFTER));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new ConcurrencyLimitedPasswordEncoder(
                Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(), Runtime.getRuntime().availableProcessors(),
                MAX_PASSWORDS_WAITING);
    }


    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"));
    }
}
