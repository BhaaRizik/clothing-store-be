package com.clothingstore.clothing_store_be.exception.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.security.web.firewall.RequestRejectedHandler;

import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
public class ProblemJsonRequestRejectedHandler implements RequestRejectedHandler {

    private final ProblemDetailFactory problemDetailFactory;
    private final ProblemJsonResponseWriter problemJsonResponseWriter;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            RequestRejectedException requestRejectedException) throws IOException {
        problemJsonResponseWriter.writeProblem(response, problemDetailFactory.createValidationProblem(List.of()));
    }
}
