package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;
import com.clothingstore.clothing_store_be.exception.common.ProblemDetailFactory;
import com.clothingstore.clothing_store_be.exception.common.ProblemJsonResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

@RequiredArgsConstructor
public class ProblemJsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ProblemDetailFactory problemDetailFactory;
    private final ProblemJsonResponseWriter problemJsonResponseWriter;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authenticationException) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, SecurityConstants.BEARER_TOKEN_TYPE);
        problemJsonResponseWriter.writeProblem(response, problemDetailFactory.createCodedProblem(HttpStatus.UNAUTHORIZED,
                ErrorMessages.AUTHENTICATION_REQUIRED_TITLE, ErrorMessages.AUTHENTICATION_REQUIRED_DETAIL,
                ErrorCode.AUTHENTICATION_REQUIRED));
    }
}
