package org.userPanal.e_Commerce_user_panal.service;

import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.Enum.OrderStatus;
import org.userPanal.e_Commerce_user_panal.dto.CartItemDto;
import org.userPanal.e_Commerce_user_panal.dto.PlaceOrderRequest;
import org.userPanal.e_Commerce_user_panal.model.*;
import org.userPanal.e_Commerce_user_panal.repository.OrderRepository;
import org.userPanal.e_Commerce_user_panal.repository.ProductRepository;
import org.userPanal.e_Commerce_user_panal.repository.UserRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartService cartService;


    private  static final SecureRandom secureRandom = new SecureRandom();

    private  String generateRandom16DigitNumber(){
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append(secureRandom.nextInt(10));
        }
        return sb.toString();
    }

    @Transactional
    public TblOrder placeOrder(String userMobile, PlaceOrderRequest request) {
        TblUser user = userRepository.findByMobile(userMobile)
                .orElseThrow(() -> new IllegalArgumentException("User not found with mobile: " + userMobile));

        List<TblCartItem> cartItems = cartService.getCartItemsForUser(user);

        if (cartItems.isEmpty()) {
            throw new IllegalArgumentException("Cannot place an order with an empty cart or zero total.");
        }

        TblOrder newOrder = new TblOrder();
        newOrder.setUser(user);
        newOrder.setOrderDate(LocalDateTime.now());
        newOrder.setOrderStatus(OrderStatus.PENDING);
        newOrder.setDisplayOrderNumber(generateRandom16DigitNumber());


        newOrder.setFirstName(request.getFirstName());
        newOrder.setLastName(request.getLastName());
        newOrder.setAddressLine1(request.getAddressLine1());
        newOrder.setAddressLine2(request.getAddressLine2());
        newOrder.setCity(request.getCity());
        newOrder.setState(request.getState());
        newOrder.setZipCode(request.getZipCode());
        newOrder.setMobileNumber(request.getMobileNumber());
        newOrder.setEmail(request.getEmail());
        newOrder.setPaymentMethod(request.getPaymentMethod());

        BigDecimal calculatedOrderTotal = BigDecimal.ZERO;

        for (TblCartItem cartItem : cartItems) {
            TblProducts productId = cartItem.getProduct();


            if (productId == null) {
                throw new IllegalArgumentException("Cart item DTO has a null product ID. Cannot place order.");
            }

            TblProducts product = productRepository.findById(productId).orElseThrow(()-> new IllegalArgumentException("product not found for ID: " + productId +  " in cart."));
            int orderedQuantity = cartItem.getQuantity();


            if (product.getStock() == null || product.getStock() < orderedQuantity) {
                throw new IllegalArgumentException("Insufficient stock for product: " + product.getProductName() +
                        ". Available: " + product.getStock() + ", Ordered: " + orderedQuantity);
            }
            product.setStock(product.getStock() - orderedQuantity);
            productRepository.save(product);

            TblOrderItem orderItem = new TblOrderItem();
            orderItem.setProduct(product);
            orderItem.setQuantity(orderedQuantity);
            orderItem.setPrice(BigDecimal.valueOf(product.getPrice()));

            newOrder.addOrderItem(orderItem);

            calculatedOrderTotal = calculatedOrderTotal.add(BigDecimal.valueOf(product.getPrice()))
                    .multiply(BigDecimal.valueOf(orderedQuantity)
            );
        }

        newOrder.setOrderTotal(calculatedOrderTotal);

        TblOrder savedOrder = orderRepository.save(newOrder);

        cartService.clearCart((HttpSession) user);

        return savedOrder;
    }

    public List<TblOrder> getOrdersForUser(String userMobile) {
        TblUser user = userRepository.findByMobile(userMobile)
                .orElseThrow(() -> new IllegalArgumentException("User not found with mobile: " + userMobile));
        return orderRepository.findByUser(user);
    }

    public Optional<TblOrder> getOderById(Long orderId){
        return orderRepository.findById(orderId);
    }
}
