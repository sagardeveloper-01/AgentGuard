package com.agentguard.security.filter;

import com.agentguard.security.jwt.JwtTokenValidator;
import com.agentguard.security.principal.AgentPrincipal;
import com.agentguard.security.principal.UserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtTokenValidator jwtTokenValidator;

    public JwtAuthenticationFilter(JwtTokenValidator jwtTokenValidator) {
        this.jwtTokenValidator = jwtTokenValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Map<String, Object> claims = jwtTokenValidator.parseAndValidateToken(token);

                String principalType = (String) claims.get("principalType");
                String userId = (String) claims.get("userId");
                String agentId = (String) claims.get("agentId");
                String email = (String) claims.get("email");
                String role = (String) claims.get("role");

                UsernamePasswordAuthenticationToken authentication = null;

                if ("AI_AGENT".equalsIgnoreCase(principalType) && agentId != null) {
                    AgentPrincipal principal = new AgentPrincipal(agentId, userId, role);
                    authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                } else if (userId != null) {
                    UserPrincipal principal = new UserPrincipal(userId, email, role);
                    authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                }

                if (authentication != null) {
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                log.debug("JWT authentication filter skipped request: {}", e.getMessage());
                // Do not throw here; let Spring Security FilterChain handle unauthorized access
            }
        }

        filterChain.doFilter(request, response);
    }
}
