package org.userPanal.e_Commerce_user_panal.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.userPanal.e_Commerce_user_panal.dto.*;
import org.userPanal.e_Commerce_user_panal.jwt.JwtTokenUtil;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.service.CartService;
import org.userPanal.e_Commerce_user_panal.service.UserService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/auth")
public class AuthUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtTokenUtil jwtUtil;

    @Autowired
    private CartService cartService;


    @GetMapping("/login-signup-page")
    public String showLoginSignupPageHtml() {
        return "login-signUp";
    }

    @PostMapping("/signup/send-otp")
    public ResponseEntity<Map<String, String>> initiateRegistration(@Valid @RequestBody SignupRequest request) {
        Map<String, String> response = new HashMap<>();
        try {
            userService.initiateSignupAndSendOtp(request);
            response.put("message", "OTP sent to " + request.getMobileNumber() + ". Please enter OTP to complete registration.");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (DataIntegrityViolationException e) {
            response.put("message", "Email or username already exists.");
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            response.put("message", "Registration initiation failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }


    @PostMapping("/signup/verify-otp")
    public ResponseEntity<Map<String, String>> verifyRegistrationOtp(@RequestBody OtpRequest request) {
        Map<String, String> response = new HashMap<>();

        try {
            TblUser newUser = userService.verifySignupOtp(request.getMobileNumber(), request.getOtp());
            response.put("message", "Registration successful! You are now logged in.");
            response.put("user", Map.of("username", newUser.getUsername(), "mobileNumber", newUser.getMobile()).toString());
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {

            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (UsernameNotFoundException e) {

            response.put("message", "User not found after registration process: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        } catch (Exception e) {
            response.put("message", "Registration verification failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/login/send-otp")
    public ResponseEntity<Map<String, String>> initiateLogin(@RequestBody OtpRequest request) {
        Map<String, String> response = new HashMap<>();

        try {
            userService.initiateLoginOtp(request.getMobileNumber());
            response.put("message", "OTP sent to " + request.getMobileNumber() + ". Please verify.");
            return ResponseEntity.ok(response);
        } catch (UsernameNotFoundException e) {

            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (Exception e) {

            response.put("message", "Login initiation failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/login/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyLoginOtp(@RequestBody LoginRequest request, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (userService.validateLoginOtp(request.getMobileNumber(), request.getOtp())) {

                UserDetails userDetails = userService.loadUserByUsername(request.getMobileNumber());
                String token = jwtUtil.generateToken(userDetails);

                Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null,
                        userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);

                TblUser loggedInUser = userService.findUserByMobile(request.getMobileNumber());

                List<CartItemDto> sessionCartItem = cartService.getCartItemsForDisplay(session);

                if (!sessionCartItem.isEmpty()) {
                    cartService.mergeSessionCartToUserCart(sessionCartItem, session, loggedInUser);

                }
                List<CartItemDto> userCartItems = cartService.getCartItemsForCurrentUser();

                String redirectUrl = userCartItems.isEmpty() ? "/" : "/cart/checkout";

                response.put("message", "Login successful!");
                response.put("authToken", token);

                response.put("user", Map.of(
                        "username", loggedInUser.getUsername(),
                        "mobileNumber", loggedInUser.getMobile()
                ));
                response.put("redirectUrl", redirectUrl);
                return ResponseEntity.ok().body(response);
            } else {
                response.put("message", "Invalid or expired OTP.");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (UsernameNotFoundException e) {
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (Exception e) {
            response.put("message", "Login verification failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }

    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, String>> resendOtp(@RequestBody ResendOtpRequest request) {
        Map<String, String> response = new HashMap<>();
        try {
            if ("signup".equalsIgnoreCase(request.getType())) {
                userService.resendRegistrationOtp(request.getMobileNumber());
            } else if ("login".equalsIgnoreCase(request.getType())) {
                userService.resendLoginOtp(request.getMobileNumber());
            } else {
                throw new IllegalArgumentException("Invalid OTP resend type. Must be 'login' or 'signup'.");
            }
            response.put("message", "New OTP sent to " + request.getMobileNumber() + ".");
            return ResponseEntity.ok(response);
        } catch (UsernameNotFoundException | IllegalStateException | IllegalArgumentException e) {

            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {

            response.put("message", "Error resending OTP: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        SecurityContextHolder.clearContext();
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/auth-model";
    }
}
