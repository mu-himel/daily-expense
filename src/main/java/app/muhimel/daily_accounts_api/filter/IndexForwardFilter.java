package app.muhimel.daily_accounts_api.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class IndexForwardFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                                throws ServletException, IOException {
        String uri = request.getRequestURI();

        // "/products/" -> "/products"
        String path = uri.endsWith("/") ? uri.substring(0, uri.length() - 1) : uri;

        if ("GET".equals(request.getMethod())
                && !path.isEmpty()                       // "/" is handled by Spring's welcome page
                && !path.startsWith("/api/")
                && !path.startsWith("/_next/")
                && !path.substring(path.lastIndexOf('/') + 1).contains(".")) {  // skip files like app.js

            String target = path + "/index.html";
            if (new ClassPathResource("static" + target).exists()) {
                request.getRequestDispatcher(target).forward(request, response);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
