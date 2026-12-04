package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;
import com.clothingstore.clothing_store_be.exception.common.ProblemDetailFactory;
import com.clothingstore.clothing_store_be.exception.common.ProblemJsonResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

@RequiredArgsConstructor
public class ProblemJsonAccessDeniedHandler implements AccessDeniedHandler {

    private final ProblemDetailFactory problemDetailFactory;
    private final ProblemJsonResponseWriter problemJsonResponseWriter;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        problemJsonResponseWriter.writeProblem(response, problemDetailFactory.createCodedProblem(HttpStatus.FORBIDDEN,
                ErrorMessages.ACCESS_DENIED_TITLE, ErrorMessages.ACCESS_DENIED_DETAIL, ErrorCode.ACCESS_DENIED));
    }
}
