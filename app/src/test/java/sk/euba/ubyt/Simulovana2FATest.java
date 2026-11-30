package sk.euba.ubyt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import sk.euba.ubyt.web.TwoFactorController;

// Automatizované testy bez GUI pre UC.01 Prihlásiť sa – simulované 2FA jedným tlačidlom (študent aj admin)
class Simulovana2FATest {

    private final TwoFactorFilter filter = new TwoFactorFilter();
    private final TwoFactorController controller = new TwoFactorController();

    @AfterEach
    void vycistiKontext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void neoverenyStudentAjAdminJePresmerovanyNa2fa() throws Exception {
        overPresmerovanie("/student", "student1", "ROLE_STUDENT");
        overPresmerovanie("/admin", "admin1", "ROLE_ADMIN");
    }

    @Test
    void poKliknutiTlacidla2faPustiStudentaAjAdmina() throws Exception {
        overPriechodPoPotvrdeni("/student", "student1", "ROLE_STUDENT");
        overPriechodPoPotvrdeni("/admin", "admin1", "ROLE_ADMIN");
    }

    private void overPresmerovanie(String cesta, String login, String rola) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(login, "n/a", List.of(new SimpleGrantedAuthority(rola))));

        MockHttpServletRequest req = new MockHttpServletRequest("GET", cesta);
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(req, res, chain);

        assertThat(res.getRedirectedUrl()).isEqualTo("/2fa");
    }

    private void overPriechodPoPotvrdeni(String cesta, String login, String rola) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(login, "n/a", List.of(new SimpleGrantedAuthority(rola))));

        MockHttpSession session = new MockHttpSession();
        String redirect = controller.potvrdit(session);
        assertThat(redirect).isEqualTo("redirect:/po-prihlaseni");
        assertThat(session.getAttribute(TwoFactorController.SESSION_KEY)).isEqualTo(Boolean.TRUE);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", cesta);
        req.setSession(session);
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(req, res, chain);

        assertThat(res.getRedirectedUrl()).isNull();
        assertThat(chain.getRequest()).isSameAs(req);
    }
}
