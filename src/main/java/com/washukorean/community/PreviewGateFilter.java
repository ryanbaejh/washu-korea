package com.washukorean.community;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class PreviewGateFilter extends OncePerRequestFilter {

    private static final String ACCESS =
            PreviewGateFilter.class.getName() + ".access";

    private final byte[] password;
    private long windowStart = System.currentTimeMillis();
    private int attempts;

    public PreviewGateFilter(PreviewSettings settings) {
        password = settings.getPassword()
                .getBytes(StandardCharsets.UTF_8);
    }

    // Shared limit for the entire preview instance.
    private synchronized boolean allowAttempt() {
        long now = System.currentTimeMillis();

        if (now - windowStart >= 60_000) {
            windowStart = now;
            attempts = 0;
        }

        if (attempts >= 30) {
            return false;
        }

        attempts++;
        return true;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        var session = request.getSession(false);

        if (session != null
                && Boolean.TRUE.equals(session.getAttribute(ACCESS))) {
            chain.doFilter(request, response);
            return;
        }

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Robots-Tag", "noindex, nofollow");

        if ("/preview".equals(request.getServletPath())) {
            if ("GET".equals(request.getMethod())) {
                showForm(request, response, 200, "");
                return;
            }

            if ("POST".equals(request.getMethod())) {
                if (!allowAttempt()) {
                    response.setHeader("Retry-After", "60");
                    showForm(request, response, 429,
                            "Too many attempts. Please wait one minute.");
                    return;
                }

                String supplied = request.getParameter("password");

                if (supplied != null
                        && supplied.length() <= 256
                        && MessageDigest.isEqual(
                        password,
                        supplied.getBytes(StandardCharsets.UTF_8))) {

                    request.getSession();
                    request.changeSessionId();
                    request.getSession().setAttribute(ACCESS, true);

                    response.setStatus(303);
                    response.setHeader("Location", "/");
                    return;
                }

                showForm(request, response, 403,
                        "Incorrect preview password.");
                return;
            }
        }

        if (request.getServletPath().startsWith("/api/")
                || !"GET".equals(request.getMethod())) {
            response.setStatus(403);
            return;
        }

        response.setStatus(303);
        response.setHeader("Location", "/preview");
    }

    private void showForm(
            HttpServletRequest request,
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {

        CsrfToken csrf = (CsrfToken) request.getAttribute(
                CsrfToken.class.getName());

        response.setStatus(status);
        response.setContentType("text/html;charset=UTF-8");
        response.setHeader("Content-Security-Policy",
                "default-src 'none'; form-action 'self'; "
                        + "frame-ancestors 'none'; base-uri 'none'");

        response.getWriter().write("""
                <!doctype html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1">
                    <title>Private preview</title>
                </head>
                <body>
                    <main>
                        <h1>WashU Korean Community — Private preview</h1>
                        <p>Enter the preview password provided to you.</p>
                        <p role="alert">%s</p>
                        <form method="post" action="/preview">
                            <input type="hidden" name="%s" value="%s">
                            <label for="password">Preview password</label>
                            <input id="password" name="password"
                                   type="password" required maxlength="128"
                                   autocomplete="current-password">
                            <button type="submit">Enter preview</button>
                        </form>
                    </main>
                </body>
                </html>
                """.formatted(
                HtmlUtils.htmlEscape(message),
                HtmlUtils.htmlEscape(csrf.getParameterName()),
                HtmlUtils.htmlEscape(csrf.getToken())
        ));
    }
}