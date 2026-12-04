package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.exception.auth.ProblemJsonAccessDeniedHandler;
import com.clothingstore.clothing_store_be.exception.auth.ProblemJsonAuthenticationEntryPoint;
import com.clothingstore.clothing_store_be.exception.common.ProblemJsonRequestRejectedHandler;
import com.clothingstore.clothing_store_be.exception.common.ProblemDetailFactory;
import com.clothingstore.clothing_store_be.exception.common.ProblemJsonResponseWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.header.writers.CacheControlHeadersWriter;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@Import(JwtConfig.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            ProblemJsonAuthenticationEntryPoint authenticationEntryPoint,
            ProblemJsonAccessDeniedHandler accessDeniedHandler) {
        RequestMatcher adminRequests = PathPatternRequestMatcher.withDefaults()
                .matcher(SecurityConstants.ADMIN_PATH_PATTERN);
        RequestMatcher authRequests = PathPatternRequestMatcher.withDefaults()
                .matcher(SecurityConstants.AUTH_PATH_PATTERN);
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .cacheControl(HeadersConfigurer.CacheControlConfig::disable)
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
                                new OrRequestMatcher(adminRequests, authRequests), new CacheControlHeadersWriter())))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(adminRequests).hasRole(SecurityConstants.ADMIN_ROLE)
                        .anyRequest().permitAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .bearerTokenResolver(adminOnlyBearerTokenResolver(adminRequests))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesClaimAuthenticationConverter()))
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    @Bean
    RequestRejectedHandler problemJsonRequestRejectedHandler(ProblemDetailFactory problemDetailFactory,
            ProblemJsonResponseWriter problemJsonResponseWriter) {
        return new ProblemJsonRequestRejectedHandler(problemDetailFactory, problemJsonResponseWriter);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    ProblemJsonResponseWriter problemJsonResponseWriter(JsonMapper jsonMapper) {
        return new ProblemJsonResponseWriter(jsonMapper.rebuild()
                .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
                .build());
    }

    @Bean
    ProblemJsonAuthenticationEntryPoint problemJsonAuthenticationEntryPoint(ProblemDetailFactory problemDetailFactory,
            ProblemJsonResponseWriter problemJsonResponseWriter) {
        return new ProblemJsonAuthenticationEntryPoint(problemDetailFactory, problemJsonResponseWriter);
    }

    @Bean
    ProblemJsonAccessDeniedHandler problemJsonAccessDeniedHandler(ProblemDetailFactory problemDetailFactory,
            ProblemJsonResponseWriter problemJsonResponseWriter) {
        return new ProblemJsonAccessDeniedHandler(problemDetailFactory, problemJsonResponseWriter);
    }

    private static BearerTokenResolver adminOnlyBearerTokenResolver(RequestMatcher adminRequests) {
        DefaultBearerTokenResolver headerBearerTokenResolver = new DefaultBearerTokenResolver();
        return request -> adminRequests.matches(request) ? headerBearerTokenResolver.resolve(request) : null;
    }

    private static JwtAuthenticationConverter rolesClaimAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName(SecurityConstants.ROLES_CLAIM);
        authoritiesConverter.setAuthorityPrefix(SecurityConstants.ROLE_AUTHORITY_PREFIX);
        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return authenticationConverter;
    }
}
