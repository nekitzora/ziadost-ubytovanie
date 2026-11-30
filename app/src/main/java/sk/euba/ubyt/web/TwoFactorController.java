package sk.euba.ubyt.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.servlet.http.HttpSession;

// Simulované dvojfaktorové overenie (2FA) – jedným kliknutím pre študentov aj administrátorov
@Controller
public class TwoFactorController {

    public static final String SESSION_KEY = "2FA_OVERENE";

    @GetMapping("/2fa")
    public String zobraz(@AuthenticationPrincipal OidcUser user, Authentication auth, HttpSession session, Model model) {
        if (Boolean.TRUE.equals(session.getAttribute(SESSION_KEY))) {
            return "redirect:/po-prihlaseni";
        }
        boolean admin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("rolaText", admin ? "Administrátor" : "Študent");
        model.addAttribute("isAdmin", admin);
        if (user != null) {
            model.addAttribute("pouzivatelMeno", user.getFullName());
            model.addAttribute("pouzivatelLogin", user.getPreferredUsername());
        } else if (auth != null) {
            model.addAttribute("pouzivatelMeno", auth.getName());
            model.addAttribute("pouzivatelLogin", auth.getName());
        }
        return "2fa";
    }

    @PostMapping("/2fa/potvrdit")
    public String potvrdit(HttpSession session) {
        session.setAttribute(SESSION_KEY, Boolean.TRUE);
        return "redirect:/po-prihlaseni";
    }
}
