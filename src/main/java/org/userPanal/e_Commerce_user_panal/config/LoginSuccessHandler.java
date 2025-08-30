package org.userPanal.e_Commerce_user_panal.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.userPanal.e_Commerce_user_panal.dto.CartItemDto;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.security.MyUserDetails;
import org.userPanal.e_Commerce_user_panal.service.CartService;
import org.userPanal.e_Commerce_user_panal.service.UserService;

import java.io.IOException;
import java.util.List;

@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler  {

    @Autowired
    private CartService cartService;

    @Autowired
    @Lazy
    private UserService userService;


    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {

        HttpSession session = request.getSession(false); // Don't create new session
        if (session != null && authentication.getPrincipal() instanceof MyUserDetails userDetails) {
            Long userId = userDetails.getUserId();
            if (userId != null) {
                // Fetch session cart items
                List<CartItemDto> sessionCartItems = cartService.getCartItemsForDisplay(session);

                if (!sessionCartItems.isEmpty()) {
                    // Load the user from DB
                    TblUser user = userService.findUserById(userId);

                    List<CartItemDto> sessionCart = (List<CartItemDto>) session.getAttribute("SESSION_CART_KEY");

                    cartService.mergeSessionCartToUserCart(sessionCart, session ,user);
                }
            }
        }

        // ✅ Redirect to homepage or desired path
        response.sendRedirect(request.getContextPath() + "/cart/checkout");
    }
}
