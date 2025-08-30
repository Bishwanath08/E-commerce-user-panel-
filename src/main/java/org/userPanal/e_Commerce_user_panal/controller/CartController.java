package org.userPanal.e_Commerce_user_panal.controller;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.userPanal.e_Commerce_user_panal.dto.CartItemDto;
import org.userPanal.e_Commerce_user_panal.jwt.JwtTokenUtil;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.service.CartService;
import org.userPanal.e_Commerce_user_panal.service.CategoryService;
import org.userPanal.e_Commerce_user_panal.service.ProductService;
import org.userPanal.e_Commerce_user_panal.service.UserService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Controller
@RequestMapping("/cart")
public class CartController {
    private static final Logger logger = LoggerFactory.getLogger(CartController.class);

    @Autowired
    private CartService cartService;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private ProductService productService;
    @Autowired
    private JwtTokenUtil jwtTokenUtil;
    @Autowired
    private UserService userService;


    @GetMapping("/cart-content")
    public String getCartContent(Model model, Authentication authentication, HttpSession session) {
        List<CartItemDto> cartItems = cartService.getCartItemsForDisplay( session);
        double cartTotal = cartService.calculateCartTotal(cartItems);

        String infoMessage = null;
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated() && !authentication.getName().equals("anonymousUser"));

        if (!isAuthenticated) {
            if (cartItems.isEmpty()) {
                infoMessage = "Your cart is currently empty. Start shopping!";
            } else {
                infoMessage = "You are not logged in. Items in your cart will be saved to your account when you log in.";
            }
        } else if (authentication == null || !authentication.isAuthenticated() || authentication.getName().equals("anonymousUser")) {
            infoMessage = "You are not logged in. Items in your cart will be saved when you log in.";
        }


        model.addAttribute("cartItems", cartItems);
        model.addAttribute("cartTotal", cartTotal);
        model.addAttribute("infoMessage", infoMessage);


        return "fragments/cart_content :: cartContentFragment";

    }

    @GetMapping("/checkout-page")
    public String showCheckoutPageHtml() {
        return "fragments/checkout";
    }

    @GetMapping("/checkout")
    public ResponseEntity<?> getCheckoutDetails(@RequestHeader("Authorization") String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Authorization header missing");
        }
        String jwt = authHeader.substring(7);
        String mobile = jwtTokenUtil.extractMobile(jwt);

        UserDetails userDetails = userService.loadUserByUsername(mobile);


        if (!jwtTokenUtil.isTokenValid(jwt, userDetails)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid or expired token."));
        }

        TblUser user = userService.findUserByMobile(mobile);
        List<CartItemDto> cartItems = cartService.getCartItemsDtoForUser(user);
        BigDecimal cartTotal = cartService.getCartTotalForUser(user);

        if (cartItems.isEmpty() || cartTotal.compareTo(BigDecimal.ZERO) == 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Your cart is empty. Please add items before checking out."));
        }

        BigDecimal taxRate = new BigDecimal("0.18");
        BigDecimal taxAmount = cartTotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal orderTotal = cartTotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> response = new HashMap<>();
        response.put("cartItems", cartItems);
        response.put("cartTotal", cartTotal);
        response.put("taxAmount", taxAmount);
        response.put("orderTotal", orderTotal);

        if (user != null) {
            response.put("userDetails", Map.of(
                    "fullName", user.getFullName() != null ? user.getFullName() : "",
                    "mobile", user.getMobile() != null ? user.getMobile() : "",
                    "email", user.getEmail() != null ? user.getEmail() : "",
                    "address", user.getAddress() != null ? user.getAddress() : "",
                    "city", user.getCity() != null ? user.getCity() : "",
                    "zipCode", user.getZipCode() != null ? user.getZipCode() : ""
            ));
        }
        return ResponseEntity.ok(response);
    }


    @PostMapping("/update-quantity")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateCartItemQuantity(
                                                                      @RequestParam("productId") Long productId,
                                                                      @RequestParam("quantity") Integer quantity,
                                                                      HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        try {
            cartService.updateItemQuantity( productId, quantity, session);
            response.put("success", true);
            response.put("message", "Cart quantity updated successfully.");
            List<CartItemDto> currentCartItems = cartService.getCartItemsForDisplay( session);
            response.put("cartItemCount", cartService.getCartItemCount(currentCartItems));
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "An unexpected error occurred while updating cart.");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }


    @PostMapping("/remove-item")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> removeCartItem(HttpSession session,
                                                              @RequestParam("productId") Long productId) {
        Map<String, Object> response = new HashMap<>();
        try {
            cartService.removeItemFromCart(productId, session);

            response.put("success", true);
            response.put("message", "Item removed from cart.");
            List<CartItemDto> currentCartItems = cartService.getCartItemsForDisplay(session);
            response.put("cartItemCount", cartService.getCartItemCount(currentCartItems));
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "An unexpected error occurred while removing item.");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/modal-content")
    public String getCartModalContent(Model model) {
        return "fragments/cart_content :: cart-content-fragment";
    }
}