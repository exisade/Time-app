package com.example.time;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Intercepts every request to {@code /time} and validates the optional
 * {@code timezone} query parameter before the request is allowed to reach
 * {@link TimeServlet}.
 *
 * <p>If the parameter is present but not a recognizable {@code UTC[+-]N} label,
 * the filter short-circuits the chain and responds with {@code 400 Bad Request}
 * and a body of {@code "Invalid timezone"}. The servlet is never invoked in that case.</p>
 */
@WebFilter(filterName = "TimezoneValidateFilter", urlPatterns = "/time")
public class TimezoneValidateFilter implements jakarta.servlet.Filter {

    @Override
    public void doFilter(final ServletRequest request,
                          final ServletResponse response,
                          final FilterChain chain) throws IOException, ServletException {

        final HttpServletRequest httpRequest = (HttpServletRequest) request;
        final HttpServletResponse httpResponse = (HttpServletResponse) response;

        final String timezoneParam = httpRequest.getParameter("timezone");

        if (timezoneParam != null && !timezoneParam.isBlank() && !TimezoneUtil.isValid(timezoneParam)) {
            httpResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            httpResponse.setContentType("text/plain;charset=UTF-8");
            httpResponse.getWriter().write("Invalid timezone");
            return; // Do NOT continue the chain; servlet must not execute.
        }

        chain.doFilter(request, response);
    }
}
