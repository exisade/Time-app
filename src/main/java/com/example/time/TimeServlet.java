package com.example.time;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.WebApplicationTemplateResolver;
import org.thymeleaf.web.IWebApplication;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Serves {@code GET /time}: renders the current time, adjusted for an optional
 * {@code timezone} query parameter (format {@code UTC}, {@code UTC+N}, {@code UTC-N}).
 *
 * <p>Resolution order for the timezone to display:</p>
 * <ol>
 *     <li>The {@code timezone} query parameter, if present and valid (already
 *     guaranteed by {@link TimezoneValidateFilter} by the time this servlet runs).
 *     When used, it is also persisted into a {@code lastTimezone} cookie.</li>
 *     <li>The {@code lastTimezone} cookie, if the query parameter was absent.</li>
 *     <li>{@code UTC}, if neither of the above is present.</li>
 * </ol>
 *
 * <p>All HTML rendering is delegated to Thymeleaf; this servlet only computes
 * data and populates the template context.</p>
 */
@WebServlet(name = "TimeServlet", urlPatterns = "/time")
public class TimeServlet extends HttpServlet {

    private static final String COOKIE_NAME = "lastTimezone";
    private static final int COOKIE_MAX_AGE_SECONDS = 30 * 24 * 60 * 60; // 30 days
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private transient JakartaServletWebApplication application;
    private transient ITemplateEngine templateEngine;

    @Override
    public void init() throws ServletException {
        super.init();
        this.application = JakartaServletWebApplication.buildApplication(getServletContext());
        this.templateEngine = buildTemplateEngine(this.application);
    }

    private static ITemplateEngine buildTemplateEngine(final IWebApplication webApplication) {
        final WebApplicationTemplateResolver templateResolver =
                new WebApplicationTemplateResolver(webApplication);
        templateResolver.setTemplateMode(TemplateMode.HTML);
        templateResolver.setPrefix("/WEB-INF/templates/");
        templateResolver.setSuffix(".html");
        templateResolver.setCacheable(true);
        templateResolver.setCacheTTLMs(3_600_000L);

        final TemplateEngine engine = new TemplateEngine();
        engine.setTemplateResolver(templateResolver);
        return engine;
    }

    @Override
    protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
            throws ServletException, IOException {

        final String timezoneParam = request.getParameter("timezone");
        final String timezoneLabel = resolveTimezoneLabel(request, response, timezoneParam);
        final int offsetHours = TimezoneUtil.parseOffsetHours(timezoneLabel);

        final OffsetDateTime now = OffsetDateTime.now(ZoneOffset.ofHours(offsetHours));
        final String formattedTime = now.format(TIME_FORMATTER);
        final String normalizedLabel = TimezoneUtil.toLabel(offsetHours);

        response.setContentType("text/html;charset=UTF-8");

        final IWebExchange webExchange = this.application.buildExchange(request, response);
        final WebContext context = new WebContext(webExchange, webExchange.getLocale());
        context.setVariable("currentTime", formattedTime);
        context.setVariable("timezone", normalizedLabel);

        this.templateEngine.process("time", context, response.getWriter());
    }

    /**
     * Determines which timezone label should be used for this request, and
     * updates the {@code lastTimezone} cookie when a new value was supplied
     * explicitly via the query parameter.
     */
    private String resolveTimezoneLabel(final HttpServletRequest request,
                                         final HttpServletResponse response,
                                         final String timezoneParam) {
        if (timezoneParam != null && !timezoneParam.isBlank()) {
            // TimezoneValidateFilter already guaranteed this value is valid.
            final Cookie cookie = new Cookie(COOKIE_NAME, timezoneParam);
            cookie.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
            cookie.setMaxAge(COOKIE_MAX_AGE_SECONDS);
            response.addCookie(cookie);
            return timezoneParam;
        }

        final String cookieValue = readCookie(request, COOKIE_NAME);
        if (cookieValue != null && TimezoneUtil.isValid(cookieValue)) {
            return cookieValue;
        }

        return TimezoneUtil.DEFAULT_TIMEZONE;
    }

    private static String readCookie(final HttpServletRequest request, final String name) {
        final Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (final Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
