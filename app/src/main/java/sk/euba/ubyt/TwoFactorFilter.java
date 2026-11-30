package sk.euba.ubyt;

import java.io.IOException;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import sk.euba.ubyt.web.TwoFactorController;

// Vynúti potvrdenie simulovanej 2FA pred vstupom do aplikácie pre študentov aj administrátorov
public class TwoFactorFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (jePovolenaCesta(path)) {
            chain.doFilter(request, response);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            HttpSession session = request.getSession(false);
            boolean overene = session != null && Boolean.TRUE.equals(session.getAttribute(TwoFactorController.SESSION_KEY));
            if (!overene) {
                response.sendRedirect(request.getContextPath() + "/2fa");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private static boolean jePovolenaCesta(String path) {
        return "/".equals(path)
                || "/2fa".equals(path)
                || path.startsWith("/2fa/")
                || "/logout".equals(path)
                || "/error".equals(path)
                || path.startsWith("/css/")
                || path.startsWith("/oauth2/")
                || path.startsWith("/login/");
    }
}
