package com.washukorean.community;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
/** Bounded, per-account login throttle. Install in the security chain before authentication. */
public class LoginThrottle extends OncePerRequestFilter {
    private record Window(long start,int attempts) {}
    private final Map<String,Window> attempts=new HashMap<>();
    private synchronized boolean allow(String account) {
        long now=Instant.now().getEpochSecond();
        attempts.entrySet().removeIf(e->now-e.getValue().start>=900);
        Window previous=attempts.get(account);
        if(previous==null && attempts.size()>=10000) return false;
        Window next=previous==null?new Window(now,1):new Window(previous.start,previous.attempts+1);
        attempts.put(account,next);return next.attempts<=20;
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        if(request.getServletPath().equals("/login") && request.getMethod().equals("POST")) {
            String name=Objects.requireNonNullElse(request.getParameter("username"),"").trim().toLowerCase(Locale.ROOT);
            if(name.length()>254 || !allow(name)) {response.setStatus(429);response.setHeader("Retry-After","900");response.setContentType("text/plain;charset=UTF-8");response.getWriter().write("Too many sign-in attempts. Try again in 15 minutes. / 15분 후 다시 시도하세요.");return;}
        }
        chain.doFilter(request,response);
    }
}
