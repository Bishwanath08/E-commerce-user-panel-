
package org.userPanal.e_Commerce_user_panal.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException; // Make sure this import is present
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException; // Make sure this import is present
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        String acceptHeader = request.getHeader("Accept");
        // Check if the request is for an API endpoint (expects JSON/XML)
        // This is crucial: check if the request URI starts with /api/ or is /cart/checkout
        boolean isApiRequest = (request.getRequestURI().startsWith("/api/") ||
                request.getRequestURI().equals("/cart/checkout") || // Explicitly handle this
                (acceptHeader != null && (acceptHeader.contains(MediaType.APPLICATION_JSON_VALUE) || acceptHeader.contains(MediaType.APPLICATION_XML_VALUE))));

        if (isApiRequest) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("timestamp", String.valueOf(System.currentTimeMillis()));
            errorResponse.put("status", String.valueOf(HttpStatus.UNAUTHORIZED.value()));
            errorResponse.put("error", "Unauthorized");
            errorResponse.put("message", authException.getMessage() != null ? authException.getMessage() : "Authentication required. Please log in again.");
            errorResponse.put("hint", "Your session may have expired or you are not authenticated. Please log in.");
            response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
        } else {
            // For traditional web page requests (expecting HTML), redirect to login
            response.sendRedirect("/auth-model"); // Redirect to your login page
        }
    }
}