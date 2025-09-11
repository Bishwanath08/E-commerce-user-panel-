package org.userPanal.e_Commerce_user_panal.service;

import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.dto.CartItemDto;
import org.userPanal.e_Commerce_user_panal.model.TblCartItem;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.repository.CartRepository;
import org.userPanal.e_Commerce_user_panal.repository.ProductRepository;
import org.userPanal.e_Commerce_user_panal.repository.UserRepository;
import org.userPanal.e_Commerce_user_panal.security.MyUserDetails;
import java.math.BigDecimal;
import java.util.*;


@Service
public class CartService {

    private static final String SESSION_CART_KEY = "sessionCart";
    private static final Logger logger = LoggerFactory.getLogger(CartService.class);

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CartRepository cartRepository;

    private TblUser getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            Object principal = authentication.getPrincipal();
            if (principal instanceof MyUserDetails) {
                return ((MyUserDetails) principal).getUserId();
            }
        }
        return null;
    }


    public List<CartItemDto> getCartItemsForDisplay(HttpSession session) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken));

        if (isAuthenticated) {
            TblUser userId = getCurrentUserId();
            if (userId == null) {
                return getSessionCartItems(session);
            }

            List<TblCartItem> dbItems = cartRepository.findByUserId(userId.getId());
            List<CartItemDto> dtoList = new ArrayList<>();
            for (TblCartItem dbItem : dbItems) {
                dtoList.add(convertToDto(dbItem));
            }
            return dtoList;

        } else {
            return getSessionCartItems(session);
        }
    }


    public List<CartItemDto> getSessionCartItems(HttpSession session) {
                List<CartItemDto> sessionCart = (List<CartItemDto>) session.getAttribute(SESSION_CART_KEY);
        if (sessionCart == null) {
            sessionCart = new ArrayList<>();
            session.setAttribute(SESSION_CART_KEY, sessionCart);
        }
        return sessionCart;
    }


    public void addItemToCart(Long productId, Integer quantityToAdd, HttpSession session) {
            if (quantityToAdd == null || quantityToAdd < 1) {
            throw new IllegalArgumentException("Quantity to add must be at least 1.");
        }

        TblProducts product = productRepository.findById(productId).orElseThrow(() ->
                new IllegalArgumentException("Product not found with ID: " + productId));

        if (quantityToAdd > product.getQuantity()) {
            throw new IllegalArgumentException("Not enough stock for " + product.getProductName()
                    + ". Available: " + product.getQuantity());
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken));

        Double itemPrice = product.isOnSale() ? product.getDiscountPrice() : product.getPrice();
        if (itemPrice == null) itemPrice = 0.0;

        if (isAuthenticated) {
            TblUser userId = getCurrentUserId();
            TblUser user = userRepository.findById(userId.getId())
                    .orElseThrow(() -> new IllegalArgumentException("User not found for authenticated ID: " + userId));


            TblCartItem existingItem = cartRepository.findByUserAndProduct(user, product).orElse(null);

            if (existingItem != null) {
                int newQty = existingItem.getQuantity() + quantityToAdd;
                if (newQty >  product.getQuantity()) {
                    newQty = product.getQuantity();
                }
                existingItem.setQuantity(newQty);
                existingItem.setPrice(itemPrice);
                cartRepository.save(existingItem);
                System.out.println("Updated cart item for userId=" + userId + " productId=" + productId);

            } else {
                TblCartItem newItem = new TblCartItem();
                newItem.setUser(user);
                newItem.setProduct(product);
                newItem.setQuantity(quantityToAdd);
                newItem.setPrice(itemPrice);
                newItem.setProductName(product.getProductName());
                newItem.setProductImage(product.getImage());
                TblCartItem saved =  cartRepository.save(newItem);
                System.out.println("New cart item saved with ID=" + saved.getId());
            }
        } else {

            List<CartItemDto> currentSessionCart = getSessionCartItems(session);

            CartItemDto existingItem = currentSessionCart.stream()
                    .filter(item -> item.getProductId().equals(productId))
                    .findFirst()
                    .orElse(null);
//            for (CartItemDto item : currentSessionCart) {
//                if (item.getProductId() != null && item.getProductId().equals(productId)) {
//                    existingItem = item;
//                    break;
//                }
//            }
            if (existingItem != null) {
                int newQty = existingItem.getQuantity() + quantityToAdd;
                if (newQty > product.getQuantity()) {
                    newQty = product.getQuantity();
                }
                existingItem.setQuantity(newQty);
                existingItem.setSubtotal(BigDecimal.valueOf(itemPrice * existingItem.getQuantity()));
            } else {
                CartItemDto newItem = new CartItemDto(
                        product,
                        product.getProductName(),
                        product.getImage(),
                        itemPrice,
                        quantityToAdd,
                        product.getQuantity()
                );
                currentSessionCart.add(newItem);
            }
            session.setAttribute(SESSION_CART_KEY, currentSessionCart);
        }
    }


    public void updateItemQuantity(Long productId, Integer newQuantity, HttpSession session) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken));

        if (isAuthenticated) {
            TblUser userId = getCurrentUserId();
            TblUser user = userRepository.findById(userId.getId())
                    .orElseThrow(() -> new IllegalArgumentException("User not found for authenticated ID: " + userId));
            TblProducts product = productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

            TblCartItem existingItem = cartRepository.findByUserAndProduct(user, product)
                    .orElseThrow(() -> new IllegalArgumentException("Item not found in cart to update."));

            if (newQuantity < 1) {
                cartRepository.delete(existingItem);
            } else {
                if (newQuantity > product.getQuantity()) {
                    throw new IllegalArgumentException("Not enough stock for " + product.getProductName()
                            + ". Available: " + product.getQuantity());
                }
                existingItem.setQuantity(newQuantity);
                cartRepository.save(existingItem);
            }
        } else {
            List<CartItemDto> currentSessionCart = getSessionCartItems(session);

            CartItemDto existingItem = null;
            for (CartItemDto item : currentSessionCart) {
                if (item.getProductId() != null && item.getProductId().equals(productId)) {
                    existingItem = item;
                    break;
                }
            }

            if (existingItem != null) {
                if (newQuantity < 1) {
                    // manual remove (instead of removeIf)
                    Iterator<CartItemDto> iterator = currentSessionCart.iterator();
                    while (iterator.hasNext()) {
                        CartItemDto item = iterator.next();
                        if (item.getProductId() != null && item.getProductId().equals(productId)) {
                            iterator.remove();
                            break;
                        }
                    }
                } else {
                    TblProducts product = productRepository.findById(productId)
                            .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

                    if (newQuantity > product.getQuantity()) {
                        throw new IllegalArgumentException("Not enough stock for " + product.getProductName()
                                + ". Available: " + product.getQuantity());
                    }

                    existingItem.setQuantity(newQuantity);
                    Double currentItemPrice = existingItem.getPrice();
                    if (currentItemPrice == null) currentItemPrice = 0.0;
                    existingItem.setSubtotal(BigDecimal.valueOf(currentItemPrice * existingItem.getQuantity()));
                }
                session.setAttribute(SESSION_CART_KEY, currentSessionCart);
            } else {
                throw new IllegalArgumentException("Item not found in session cart to update.");
            }
        }
    }

    public void removeItemFromCart(Long productId, HttpSession session) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken));

        if (isAuthenticated) {
            TblUser userId = getCurrentUserId();
            TblUser user = userRepository.findById(userId.getId())
                    .orElseThrow(() -> new IllegalArgumentException("User not found for authenticated ID: " + userId));
            TblProducts product = productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

            TblCartItem existingItem = cartRepository.findByUserAndProduct(user, product)
                    .orElseThrow(() -> new IllegalArgumentException("Item not found in cart to remove."));
            cartRepository.delete(existingItem);
        } else {
            List<CartItemDto> currentSessionCart = getSessionCartItems(session);

            boolean removed = false;
            Iterator<CartItemDto> iterator = currentSessionCart.iterator();
            while (iterator.hasNext()) {
                CartItemDto item = iterator.next();
                if (item.getProductId() != null && item.getProductId().equals(productId)) {
                    iterator.remove();
                    removed = true;
                    break;
                }
            }

            if (!removed) {
                throw new IllegalArgumentException("Item not found in session cart to remove.");
            }

            session.setAttribute(SESSION_CART_KEY, currentSessionCart);
        }
    }


    public void clearCart(HttpSession session) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated() && !(authentication instanceof AnonymousAuthenticationToken));
        if (isAuthenticated) {
            TblUser userId = getCurrentUserId();
            if (userId != null) {
                cartRepository.deleteByUserId(userId.getId());
            }
        } else {
            session.removeAttribute("sessionCart");
        }
    }



    public void mergeSessionCartToUserCart(List<CartItemDto> sessionItems ,HttpSession session, TblUser userId) {
        if (sessionItems == null || sessionItems.isEmpty()){
            return;
        }
        for (CartItemDto sessionItem : sessionItems) {
            TblProducts product = productRepository.findById(sessionItem.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found for session cart item: " + sessionItem.getProductId()));

            TblCartItem existingDbItem = cartRepository.findByUserAndProduct(userId, product).orElse(null);
            Double itemPrice = sessionItem.getPrice() != null ? sessionItem.getPrice() : 0.0;
            if (existingDbItem != null) {
                int newQty = existingDbItem.getQuantity() + sessionItem.getQuantity();
                newQty = Math.min(newQty, product.getQuantity());
                existingDbItem.setQuantity(newQty);
                existingDbItem.setPrice(itemPrice);
                cartRepository.save(existingDbItem);
            } else {
                TblCartItem newDbItem = new TblCartItem();
                newDbItem.setUser(userId);
                newDbItem.setProduct(product);
                newDbItem.setQuantity(sessionItem.getQuantity());
                newDbItem.setProductName(sessionItem.getProductName());
                newDbItem.setProductImage(sessionItem.getProductImage());
                newDbItem.setPrice(itemPrice);
                cartRepository.save(newDbItem);
            }
        }
        session.removeAttribute(SESSION_CART_KEY);
    }

    public int getCartItemCount(List<CartItemDto> cartItems) {
        int total = 0;
        for (CartItemDto item : cartItems) {
            if (item != null) {
                total += item.getQuantity();
            }
        }
        return total;
    }

    public boolean isProductInCart(List<CartItemDto> cartItems, Long productId) {
        if (productId == null) {
            return false;
        }
        for (CartItemDto item : cartItems) {
            if (item != null && item.getProductId() != null && item.getProductId().equals(productId)) {
                return true;
            }
        }
        return false;
    }


    public double calculateCartTotal(List<CartItemDto> cartItems) {
        double total = 0.0;
        for (CartItemDto item : cartItems) {
            Double price = item.getPrice();
            Integer quantity = item.getQuantity();

            if (price == null || quantity == null) {
                System.err.println("WARNING: CartItemDto with null price or quantity found during total calculation. " +
                        "Item ProductId: " + item.getProductId() +
                        ", Price: " + price + ", Quantity: " + quantity);
                continue;
            }

            total += price * quantity;
        }

        return total;
    }



    private CartItemDto convertToDto(TblCartItem cartItem) {
        CartItemDto dto = new CartItemDto();
        dto.setProductId(cartItem.getProduct() != null ? cartItem.getProduct().getId() : null);
        dto.setProductName(cartItem.getProductName());
        dto.setProductImage(cartItem.getProductImage());
        Double itemPrice = cartItem.getPrice();
        if (itemPrice == null) {
            System.err.println("WARNING: Price is null for TblCartItem ID: " + cartItem.getId() + ". Defaulting to 0.0.");
            itemPrice = 0.0;
        }
        dto.setPrice(itemPrice);
        Integer quantity = cartItem.getQuantity();
        if (quantity == null) {
            System.err.println("WARNING: Quantity is null for TblCartItem ID: " + cartItem.getId() + ". Defaulting to 0 for subtotal calculation.");
            quantity = 0;
        }
        dto.setQuantity(cartItem.getQuantity());
        dto.setSubtotal(BigDecimal.valueOf(itemPrice * quantity));

        if (cartItem.getProduct() != null) {
            dto.setAvailableQuantity(cartItem.getProduct().getQuantity());
        } else {
            dto.setAvailableQuantity(0);
        }
        return dto;
    }


    public List<CartItemDto> getCartItemsForCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticated = (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken));

        if (isAuthenticated) {
            TblUser userId = getCurrentUserId();
            if (userId == null) {
                return Collections.emptyList();
            }

            List<TblCartItem> dbItems = cartRepository.findByUserId(userId.getId());
            List<CartItemDto> dtoList = new ArrayList<>();
            for (TblCartItem dbItem : dbItems) {
                dtoList.add(convertToDto(dbItem));
            }
            return dtoList;

        } else {
            System.err.println("Warning: Attempted to get cart for current user, but user is not authenticated.");
            return Collections.emptyList();
        }
    }


    @Transactional
    public List<TblCartItem> getCartItemsForUser(TblUser user) {
        if (user == null || user.getId() == null) {
            logger.warn("getCartItemsForUser called with null user or user ID. Returning empty list.");
            return Collections.emptyList();
        }

        logger.debug("Attempting to retrieve cart items for user ID: {}", user.getId());

        List<TblCartItem> items = cartRepository.findByUser(user);

        items.forEach(item -> logger.debug(
                "TblCartItem ID: {}, ProductID: {}, Quantity: {}",
                item.getId(),
                (item.getProduct() != null ? item.getProduct().getId() : "NULL_PRODUCT"),
                item.getQuantity()
        ));

        return items;
    }



    public BigDecimal getCartTotalForUser(TblUser user) {
        if (user == null || user.getId() == null) {
            logger.warn("getCartTotalForUser called with null user or user ID. Returning ZERO.");
            return BigDecimal.ZERO;
        }

        List<TblCartItem> items = cartRepository.findByUser(user);

        if (items == null || items.isEmpty()) {
            logger.debug("No TblCartItem found for user ID: {}", user.getId());
            return BigDecimal.ZERO;
        }

        BigDecimal total = BigDecimal.ZERO;

        for (TblCartItem item : items) {
            Double priceVal = item.getPrice();
            Integer quantityVal = item.getQuantity();

            if (priceVal == null || quantityVal == null) {
                logger.warn("Null price/quantity for TblCartItem ID: {} → defaulting to 0", item.getId());
                continue;
            }

            BigDecimal price = BigDecimal.valueOf(priceVal);
            BigDecimal quantity = BigDecimal.valueOf(quantityVal);

            total = total.add(price.multiply(quantity));
        }

        logger.debug("Cart total for user ID {} = {}", user.getId(), total);

        return total;
    }

    public List<CartItemDto> getCartItemsDtoForUser(TblUser user) {
        List<TblCartItem> dbItems = getCartItemsForUser(user);
        List<CartItemDto> dtoList = new ArrayList<>();
        for (TblCartItem dbItem : dbItems) {
            dtoList.add(convertToDto(dbItem));
        }
        return dtoList;
    }
}