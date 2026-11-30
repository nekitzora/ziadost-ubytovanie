package sk.euba.ubyt.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.StavOdvolania;
import sk.euba.ubyt.repo.OdvolanieRepository;

// Údaje pre spoločné časti stránok (bočný panel, prihlásený používateľ)
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModel {

    private final OdvolanieRepository odvolania;

    @ModelAttribute
    public void pridaj(@AuthenticationPrincipal OidcUser user, HttpServletRequest request, Model model) {
        model.addAttribute("uri", request.getRequestURI());
        if (user != null) {
            model.addAttribute("pouzivatelMeno", user.getFullName());
            model.addAttribute("pouzivatelLogin", user.getPreferredUsername());
            if (request.getRequestURI().startsWith("/admin")) {
                model.addAttribute("nevybaveneOdvolania", odvolania.countByStav(StavOdvolania.PREHODNOCUJE_SA));
            }
        }
    }
}
