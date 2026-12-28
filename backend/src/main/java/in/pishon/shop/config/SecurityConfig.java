package in.pishon.shop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final PishonProperties pishon;

    public SecurityConfig(PishonProperties pishon) {
        this.pishon = pishon;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsSource()))
                // Stateless bearer-token API; the webhook arrives with no CSRF token.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // --- public storefront ---
                        .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/settings/public").permitAll()
                        // Includes /api/checkout/reconcile/{token}, which is
                        // authorised by the order's private tracking token.
                        .requestMatchers(HttpMethod.POST, "/api/checkout/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/coupons/validate").permitAll()
                        // Reviews: reading is public; writing is authorised by the
                        // order's private tracking token, checked in the controller.
                        .requestMatchers(HttpMethod.GET, "/api/reviews/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/reviews").permitAll()
                        // Tracking is authorised by the unguessable token in the path.
                        .requestMatchers(HttpMethod.GET, "/api/track/**").permitAll()
                        // Anonymous visitor steps for the owner's Visitors page.
                        .requestMatchers(HttpMethod.POST, "/api/visits").permitAll()
                        // Cashfree carries no JWT; it authenticates by HMAC signature.
                        .requestMatchers(HttpMethod.POST, "/api/payments/cashfree/webhook").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/auth/forgot-password").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/auth/reset-password").permitAll()
                        .requestMatchers("/actuator/health", "/h2-console/**", "/uploads/**", "/brand/**").permitAll()
                        // Error dispatches must not be re-authenticated, or a failed
                        // validation on a public endpoint comes back as 401.
                        .requestMatchers("/error").permitAll()

                        // --- owner only ---
                        .requestMatchers("/api/admin/settings/**").hasRole("OWNER")
                        .requestMatchers("/api/admin/staff/**").hasRole("OWNER")
                        .requestMatchers("/api/admin/reports/**").hasRole("OWNER")
                        .requestMatchers("/api/admin/visits/**").hasRole("OWNER")
                        // Pricing and stock are the owner's to change, not fulfilment staff's.
                        .requestMatchers("/api/admin/products/**").hasRole("OWNER")
                        .requestMatchers("/api/admin/coupons/**").hasRole("OWNER")

                        // --- any authenticated admin (owner or staff) ---
                        .requestMatchers("/api/admin/**").hasAnyRole("OWNER", "STAFF")

                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(authConverter())))
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    /** Reads the "scope" claim, which already carries the ROLE_ prefix. */
    private JwtAuthenticationConverter authConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthorityPrefix("");
        authorities.setAuthoritiesClaimName("scope");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    private CorsConfigurationSource corsSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(pishon.getAppBaseUrl()));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
