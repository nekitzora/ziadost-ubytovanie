package sk.euba.ubyt.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index(@AuthenticationPrincipal OidcUser user) {
        return user == null ? "index" : "redirect:/po-prihlaseni";
    }

    // Po prihlásení presmeruje podľa roly (S.01)
    @GetMapping("/po-prihlaseni")
    public String poPrihlaseni(Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return admin ? "redirect:/admin" : "redirect:/student";
    }
}
