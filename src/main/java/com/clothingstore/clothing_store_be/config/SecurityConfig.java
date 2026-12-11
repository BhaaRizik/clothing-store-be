package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.CheckoutConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.exception.auth.ProblemJsonAccessDeniedHandler;
import com.clothingstore.clothing_store_be.exception.auth.ProblemJsonAuthenticationEntryPoint;
import com.clothingstore.clothing_store_be.exception.common.ProblemJsonRequestRejectedHandler;
import com.clothingstore.clothing_store_be.exception.common.ProblemDetailFactory;
import com.clothingstore.clothing_store_be.exception.common.ProblemJsonResponseWriter;
import com.clothingstore.clothing_store_be.model.auth.DummyPasswordHash;
import com.clothingstore.clothing_store_be.service.auth.ActiveAccountAuthenticationService;
import com.clothingstore.clothing_store_be.service.auth.ActiveAdminAuthenticationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authorization.AuthenticatedAuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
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

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@Import(JwtConfig.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            ProblemJsonAuthenticationEntryPoint authenticationEntryPoint,
            ProblemJsonAccessDeniedHandler accessDeniedHandler,
            JwtDecoder jwtDecoder,
            ActiveAdminAuthenticationService activeAdminAuthenticationService,
            ActiveAccountAuthenticationService activeAccountAuthenticationService) {
        RequestMatcher adminRequests = PathPatternRequestMatcher.withDefaults()
                .matcher(SecurityConstants.ADMIN_PATH_PATTERN);
        RequestMatcher authRequests = PathPatternRequestMatcher.withDefaults()
                .matcher(SecurityConstants.AUTH_PATH_PATTERN);
        RequestMatcher accountRequests = PathPatternRequestMatcher.withDefaults()
                .matcher(SecurityConstants.ACCOUNT_PATH_PATTERN);
        RequestMatcher checkoutPaymentRequests = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.POST, CheckoutConstants.CHECKOUT_PATH + CheckoutConstants.PAYMENTS_PATH);
        AuthenticationManager adminAuthenticationManager =
                jwtAuthenticationManager(jwtDecoder, activeAdminAuthenticationService::authenticateActiveAdmin);
        AuthenticationManager accountAuthenticationManager =
                jwtAuthenticationManager(jwtDecoder, activeAccountAuthenticationService::authenticateActiveAccount);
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
                                new OrRequestMatcher(adminRequests, authRequests, accountRequests),
                                new CacheControlHeadersWriter())))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(adminRequests).hasRole(SecurityConstants.ADMIN_ROLE)
                        .requestMatchers(accountRequests).hasRole(SecurityConstants.CUSTOMER_ROLE)
                        .requestMatchers(checkoutPaymentRequests).access(AuthorizationManagers.anyOf(
                                AuthenticatedAuthorizationManager.anonymous(),
                                AuthorityAuthorizationManager.hasRole(SecurityConstants.CUSTOMER_ROLE)))
                        .anyRequest().permitAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .bearerTokenResolver(protectedRequestsBearerTokenResolver(
                                new OrRequestMatcher(adminRequests, accountRequests, checkoutPaymentRequests)))
                        .authenticationManagerResolver(request -> adminRequests.matches(request)
                                ? adminAuthenticationManager
                                : accountAuthenticationManager)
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
        DelegatingPasswordEncoder delegatingPasswordEncoder = new DelegatingPasswordEncoder(
                SecurityConstants.PBKDF2_PASSWORD_ENCODING_ID,
                Map.of(SecurityConstants.PBKDF2_PASSWORD_ENCODING_ID, Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8(),
                        SecurityConstants.BCRYPT_PASSWORD_ENCODING_ID, new BCryptPasswordEncoder()));
        delegatingPasswordEncoder.setDefaultPasswordEncoderForMatches(new BCryptPasswordEncoder());
        return delegatingPasswordEncoder;
    }

    @Bean
    DummyPasswordHash dummyPasswordHash(PasswordEncoder passwordEncoder) {
        byte[] randomPassword = new byte[SecurityConstants.DUMMY_PASSWORD_BYTES];
        new SecureRandom().nextBytes(randomPassword);
        return new DummyPasswordHash(passwordEncoder.encode(Base64.getUrlEncoder().withoutPadding()
                .encodeToString(randomPassword)));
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

    private static BearerTokenResolver protectedRequestsBearerTokenResolver(RequestMatcher protectedRequests) {
        DefaultBearerTokenResolver headerBearerTokenResolver = new DefaultBearerTokenResolver();
        return request -> protectedRequests.matches(request) ? headerBearerTokenResolver.resolve(request) : null;
    }

    private static AuthenticationManager jwtAuthenticationManager(JwtDecoder jwtDecoder,
            Converter<Jwt, ? extends AbstractAuthenticationToken> activeUserAuthenticationConverter) {
        JwtAuthenticationProvider jwtAuthenticationProvider = new JwtAuthenticationProvider(jwtDecoder);
        jwtAuthenticationProvider.setJwtAuthenticationConverter(activeUserAuthenticationConverter);
        return new ProviderManager(jwtAuthenticationProvider);
    }
}
