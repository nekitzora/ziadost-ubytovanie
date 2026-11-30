package sk.euba.ubyt;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(
            HttpSecurity http,
            @Value("${kc.public}") String kcPublic,
            @Value("${app.public-url:http://localhost:8080}") String appPublicUrl) throws Exception {
        String redirectAfterLogout = appPublicUrl.endsWith("/") ? appPublicUrl : appPublicUrl + "/";
        String keycloakLogout = kcPublic + "/realms/ubyt/protocol/openid-connect/logout"
                + "?client_id=ubyt-app&post_logout_redirect_uri=" + redirectAfterLogout;
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/css/**", "/error").permitAll()
                .requestMatchers("/2fa", "/2fa/**").authenticated()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/student/**").hasRole("STUDENT")
                .anyRequest().authenticated())
            .oauth2Login(o -> o.defaultSuccessUrl("/2fa", true))
            .addFilterAfter(new TwoFactorFilter(), AuthorizationFilter.class)
            // id_token_hint: Keycloak odhlási bez ďalšieho potvrdzovania
            .logout(l -> l.logoutSuccessHandler((request, response, auth) -> {
                String url = keycloakLogout;
                if (auth != null && auth.getPrincipal() instanceof OidcUser user) {
                    url += "&id_token_hint=" + user.getIdToken().getTokenValue();
                }
                response.sendRedirect(url);
            }));
        return http.build();
    }

    // Roly z Keycloaku (claim "roles") -> ROLE_STUDENT / ROLE_ADMIN
    @Bean
    GrantedAuthoritiesMapper keycloakRoles() {
        return authorities -> {
            Set<GrantedAuthority> mapped = new HashSet<>(authorities);
            for (GrantedAuthority a : authorities) {
                if (a instanceof OidcUserAuthority oidc) {
                    List<String> roles = oidc.getIdToken().getClaimAsStringList("roles");
                    if (roles != null) {
                        roles.forEach(r -> mapped.add(new SimpleGrantedAuthority("ROLE_" + r.toUpperCase())));
                    }
                }
            }
            return mapped;
        };
    }
}
