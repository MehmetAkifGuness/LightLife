package com.akif.lightlife.config;

import com.akif.lightlife.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CORS ayarlarını aktif ediyoruz
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable) // Basitlik için kapalı, production'da açılabilir.
            
            // Oturum yönetimini (Session) aktif ediyoruz
            .securityContext(context -> context
                .securityContextRepository(new HttpSessionSecurityContextRepository())
            )
            
            .authorizeHttpRequests(auth -> auth
                // 1. Herkese açık olan yollar (Giriş yapmadan erişilebilir)
                .requestMatchers(
                    "/", 
                    "/index.html", 
                    "/assets/**", 
                    "/css/**", 
                    "/js/**", 
                    "/images/**",
                    "/api/v1/kullanicilar/kayit",
                    "/api/v1/kullanicilar/giris",
                    "/api/v1/diyetisyen/kayit",
                    "/api/v1/diyetisyen/giris",
                    "/swagger-ui/**", 
                    "/v3/api-docs/**",
                    "/actuator/health" // Bulut sunucuların sağlık kontrolü yapabilmesi için eklendi
                ).permitAll()
                
                // 2. Geri kalan HER ŞEY giriş yapmayı gerektirir
                .anyRequest().authenticated()
            )
            
            // Varsayılan form login'i kapattık, çünkü kendi controller'ımızı kullanacağız
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // CORS yapılandırması: Farklı domainlerden gelecek isteklere güvenli bir şekilde izin verir
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Güvenlik için canlıya alırken "*" yerine kendi frontend domaininizi (örn: https://benimsitem.com) yazmanız önerilir.
        configuration.setAllowedOriginPatterns(Arrays.asList("*")); 
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "Accept"));
        configuration.setAllowCredentials(true); // Session ve Cookie'lerin geçmesine izin verir
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}