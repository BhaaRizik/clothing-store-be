package com.clothingstore.clothing_store_be.controller.admin;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.exception.auth.ProblemJsonAccessDeniedHandler;
import com.clothingstore.clothing_store_be.exception.auth.ProblemJsonAuthenticationEntryPoint;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@TestConfiguration(proxyBeanMethods = false)
public class AdminUrlRuleBypassSecurityConfiguration {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    SecurityFilterChain adminUrlRuleBypassFilterChain(HttpSecurity http,
            ProblemJsonAuthenticationEntryPoint authenticationEntryPoint,
            ProblemJsonAccessDeniedHandler accessDeniedHandler) {
        http
                .securityMatcher(SecurityConstants.ADMIN_PATH_PATTERN)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }
}
