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
import org.userPanal.e_Commerce_user_panal.repository.ShippingAddressRepository;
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
    private ShippingAddressRepository shippingAddressRepository;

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
    public TblOrder placeOrder(String userMobile, PlaceOrderRequest request, HttpSession session) {
        TblUser user = userRepository.findByMobile(userMobile)
                .orElseThrow(() -> new IllegalArgumentException("User not found with mobile: " + userMobile));

        List<TblCartItem> cartItems = cartService.getCartItemsForUser(user);

        if (cartItems.isEmpty()) {
            throw new IllegalArgumentException("Cannot place an order with an empty cart or zero total.");
        }


        TblShippingAddress shippingAddress = new TblShippingAddress();
        shippingAddress.setFirstName(request.getFirstName());
        shippingAddress.setLastName(request.getLastName());
        shippingAddress.setAddressLine1(request.getAddressLine1());
        shippingAddress.setAddressLine2(request.getAddressLine2());
        shippingAddress.setCity(request.getCity());
        shippingAddress.setState(request.getState());
        shippingAddress.setZipCode(request.getZipCode());
        shippingAddress.setMobileNumber(request.getMobileNumber());
        shippingAddress.setEmail(request.getEmail());
        shippingAddress.setPaymentMethod(request.getPaymentMethod());

        TblShippingAddress savedAddress = shippingAddressRepository.save(shippingAddress);


        TblOrder newOrder = new TblOrder();
        newOrder.setUser(user);
        newOrder.setOrderDate(LocalDateTime.now());
        newOrder.setOrderStatus(OrderStatus.PENDING);
        newOrder.setDisplayOrderNumber(generateRandom16DigitNumber());
        newOrder.setShippingAddress(savedAddress);

        BigDecimal calculatedOrderTotal = BigDecimal.ZERO;

        for (TblCartItem cartItem : cartItems) {
            TblProducts product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found for ID: " + cartItem.getProduct().getId()));

            int orderedQuantity = cartItem.getQuantity();

            if (product.getQuantity() == null || product.getQuantity() < orderedQuantity) {
                throw new IllegalArgumentException("Insufficient Quantity for product: " + product.getProductName() +
                        ". Available: " + product.getQuantity() + ", Ordered: " + orderedQuantity);
            }


            product.setQuantity(product.getQuantity() - orderedQuantity);
            productRepository.save(product);


            TblOrderItem orderItem = new TblOrderItem();
            orderItem.setProduct(product);
            orderItem.setQuantity(orderedQuantity);
            orderItem.setPrice(BigDecimal.valueOf(product.getPrice()));

            newOrder.addOrderItem(orderItem);

            calculatedOrderTotal = calculatedOrderTotal.add(
                    BigDecimal.valueOf(product.getPrice()).multiply(BigDecimal.valueOf(orderedQuantity))
            );
        }

        newOrder.setOrderTotal(calculatedOrderTotal);

        TblOrder savedOrder = orderRepository.save(newOrder);


        cartService.clearCart(session);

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
