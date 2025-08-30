package org.userPanal.e_Commerce_user_panal.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.repository.UserRepository;
import org.userPanal.e_Commerce_user_panal.security.MyUserDetails;


@Configuration
@EnableWebSecurity
@EnableWebMvc
public class SecurityConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Autowired
    private  MD5PasswordEncoder md5PasswordEncoder;

    @Autowired
    private  JwtAuthenticationFilter jwtAuthFilter;

    @Autowired
    private UserDetailsService myUserDetailsService;

    @Autowired
    private AuthenticationSuccessHandler loginSuccessHandler;

    @Autowired
    private UserRepository userRepository;




    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {

        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName(null);

        httpSecurity
                .userDetailsService(myUserDetailsService)
                .csrf(csrf -> csrf
                        // CRITICAL: Use string patterns for ignoringRequestMatchers for simplicity and reliability
                        .ignoringRequestMatchers(
                                "/api/auth/login/send-otp",
                                "/api/auth/login/verify-otp",
                                "/api/auth/signup/send-otp",
                                "/api/auth/signup/verify-otp",
                                "/api/auth/resend-otp",
                                "/products/add-to-cart-ajax", // Assuming this is public AJAX

                                // Also ignore static resources for CSRF if they might receive POSTs
                                "/css/**", "/js/**", "/images/**", "/uploads/**", "/favicon.ico"
                        )
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(requestHandler)
                )
                .authorizeHttpRequests(authorize -> authorize

                        .requestMatchers("/api/auth/**").permitAll()

                        // Static Resources and Public Views
                        .requestMatchers(
                                "/", "/login", "/verifyOtp", "/dashboard", "/auth-model", // Your main public pages
                                "/css/**", "/js/**", "/images/**", "/templates/**", "/fragments/**", "/static/**", "/uploads/**", "/favicon.ico" // Static resources
                        ).permitAll()

                        // Public Product Browsing and Public Cart Actions
                        .requestMatchers("/category/**", "/subCategory/**", "/products/**", "/cart/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/cart/cart-content").permitAll()
                        .requestMatchers(HttpMethod.GET, "/cart/checkout-page").permitAll()
                        .requestMatchers(HttpMethod.POST, "/cart/update-quantity").permitAll()
                        .requestMatchers(HttpMethod.POST, "/cart/remove-item").permitAll()

                        .requestMatchers("/cart/checkout").authenticated()
                        .requestMatchers("/checkout").authenticated()
                        .requestMatchers("/orders/**").authenticated()

                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return httpSecurity.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return md5PasswordEncoder;
    }

    @Bean
    public AuthenticationEntryPoint unauthorizedHandler() {
        return (request, response, authException) -> {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized: " + authException.getMessage());
        };
    }


    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return mobile -> {
            TblUser user = userRepository.findByMobile(mobile)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found with mobile: " + mobile));

            if (user.getMobile() == null || user.getMobile().trim().isEmpty()) {
                throw new UsernameNotFoundException("User mobile cannot be null or empty for user: " + mobile);
            }

            return new MyUserDetails(user);
        };
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String path = uploadDir;
        if (!path.endsWith("/") && !path.endsWith("\\")) {
            path += "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + path); // Serves from file system

        // --- ADD THESE HANDLERS FOR YOUR STATIC ASSETS ---
        registry.addResourceHandler("/css/**")
                .addResourceLocations("classpath:/static/css/");

        registry.addResourceHandler("/js/**")
                .addResourceLocations("classpath:/static/js/");

        registry.addResourceHandler("/images/**")
                .addResourceLocations("classpath:/static/images/");

        // If you have any other static assets directly under /static
        registry.addResourceHandler("/**") // This is a general handler for anything not caught by others
                .addResourceLocations("classpath:/static/", "classpath:/public/", "classpath:/resources/", "classpath:/META-INF/resources/");
    }

    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(myUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }
}
