package com.example.Elearning.config;

import com.example.Elearning.security.CustomAccessDeniedHandler;
import com.example.Elearning.security.CustomJwtDecoder;
import com.example.Elearning.security.JwtAuthConverter;
import com.example.Elearning.security.JwtAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security configuration.
 *
 * Authentication strategy: OAuth2 Resource Server with custom JWT decoder (HS512).
 * No manual JwtAuthenticationFilter — Spring Security handles token extraction
 * and SecurityContext population automatically via the resource server setup.
 *
 * Authorization strategy:
 *  - Public endpoints: permitted without token
 *  - Role-based endpoints: ROLE_STUDENT, ROLE_INSTRUCTOR, ROLE_TEACHER, ROLE_ADMIN
 *  - All other requests: must be authenticated
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomJwtDecoder customJwtDecoder;
    private final JwtAuthConverter jwtAuthConverter;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    // ─────────────────────────────────────────────────────────────────────────
    // Password Encoder
    // ─────────────────────────────────────────────────────────────────────────

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CORS
    // ─────────────────────────────────────────────────────────────────────────

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Cache-Control", "Content-Type", "X-Requested-With"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Security Filter Chain
    // ─────────────────────────────────────────────────────────────────────────

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Stateless REST API — no CSRF, no session
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // Authorization rules
            .authorizeHttpRequests(auth -> auth

                // Spring Security dùng rule ĐẦU TIÊN khớp → rule cụ thể phải đứng trước rule chung

                // ── Auth ───────────────────────────────────────────────────────────
                .requestMatchers("/api/auth/**").permitAll()
                // Webhook cổng thanh toán: không có JWT, xác thực bằng API key trong PaymentWebhookController
                .requestMatchers(HttpMethod.POST, "/api/webhooks/**").permitAll()

                // ── Course: các GET cần đăng nhập/quyền, đặt trước rule public "/course/**" ──
                .requestMatchers(HttpMethod.GET, "/course/search/admin").hasAuthority("ROLE_ADMIN")
                .requestMatchers(HttpMethod.GET, "/course/*/student", "/course/teacher").authenticated()

                // ── Profile: "/profile/me" và "/profile/getAll" cũng khớp "/profile/*" nên phải đứng trước ──
                .requestMatchers(HttpMethod.GET, "/profile/me").authenticated()
                .requestMatchers(HttpMethod.GET, "/profile/getAll").hasAuthority("ROLE_ADMIN")

                // ── Public ─────────────────────────────────────────────────────────
                .requestMatchers(HttpMethod.GET,
                    "/category",
                    "/category/**",
                    "/course",
                    "/course/**",
                    "/profile/*",
                    "/review/get-reviewsForCourse",
                    "/instructor/stats"
                ).permitAll()

                // ── Category: chỉ admin được tạo/sửa/xóa ─────────────────────────────
                .requestMatchers(HttpMethod.POST,   "/category/**").hasAuthority("ROLE_ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/category/**").hasAuthority("ROLE_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/category/**").hasAuthority("ROLE_ADMIN")

                // ── Section list (kèm link video) chỉ cho giảng viên/admin; service kiểm tra chủ khóa học ──
                .requestMatchers(HttpMethod.GET, "/section/course/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER", "ROLE_ADMIN")

                // ── Tài khoản ngân hàng: chỉ giảng viên ──────────────────────────────
                .requestMatchers("/bank-account/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER")

                // ── Profile management (any authenticated user) ────────────────────
                .requestMatchers(HttpMethod.PUT,  "/profile/update").authenticated()
                .requestMatchers(HttpMethod.POST, "/profile/upload-avatar").authenticated()
                .requestMatchers(HttpMethod.POST, "/profile/change-password").authenticated()

                // ── Profile admin operations ───────────────────────────────────────
                .requestMatchers(HttpMethod.DELETE, "/profile/**").hasAuthority("ROLE_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/profile/*/status").hasAuthority("ROLE_ADMIN")

                // ── Student / Learning endpoints (bất kỳ user đã đăng nhập mua khóa đều học được) ──
                .requestMatchers("/student/**").hasAnyAuthority("ROLE_STUDENT", "ROLE_ADMIN")
                .requestMatchers("/lessonprogess/**").authenticated()
                .requestMatchers("/enrollment/my-enrollment").authenticated()
                .requestMatchers(HttpMethod.POST, "/enrollment").authenticated()
                .requestMatchers("/enrollment/status").authenticated()

                // ── Instructor endpoints ───────────────────────────────────────────
                .requestMatchers("/enrollment/instructor-students").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER", "ROLE_ADMIN")
                .requestMatchers("/instructor/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER")

                // ── Course / Section / Lesson write operations ─────────────────────
                .requestMatchers(HttpMethod.POST,   "/course/**", "/section/**", "/lesson/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER")
                .requestMatchers(HttpMethod.PUT,    "/course/**", "/section/**", "/lesson/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER")
                .requestMatchers(HttpMethod.PATCH,  "/course/**", "/section/**", "/lesson/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/course/**", "/section/**", "/lesson/**").hasAnyAuthority("ROLE_INSTRUCTOR", "ROLE_TEACHER")

                // ── Admin endpoints ────────────────────────────────────────────────
                .requestMatchers("/admin/**").hasAuthority("ROLE_ADMIN")

                // ── Payment requests ───────────────────────────────────────────────
                .requestMatchers("/payment-requests/all", "/payment-requests/stats").hasAuthority("ROLE_ADMIN")
                .requestMatchers("/payment-requests/**").hasAnyAuthority("ROLE_STUDENT", "ROLE_ADMIN", "ROLE_TEACHER", "ROLE_INSTRUCTOR")

                // ── Everything else requires authentication ────────────────────────
                .anyRequest().authenticated()
            )

            // OAuth2 Resource Server — JWT via custom decoder + converter
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .decoder(customJwtDecoder)
                    .jwtAuthenticationConverter(jwtAuthConverter)
                )
                .authenticationEntryPoint(authenticationEntryPoint)
            )

            // Exception handling
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            );

        return http.build();
    }
}
