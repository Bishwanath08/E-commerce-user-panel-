package org.userPanal.e_Commerce_user_panal.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.userPanal.e_Commerce_user_panal.dto.PlaceOrderRequest;
import org.userPanal.e_Commerce_user_panal.jwt.JwtTokenUtil;
import org.userPanal.e_Commerce_user_panal.model.TblOrder;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.security.MyUserDetails;
import org.userPanal.e_Commerce_user_panal.service.OrderService;
import org.userPanal.e_Commerce_user_panal.service.UserService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

    @Controller
    @RequestMapping("/orders")
    public class OrderController {

        @Autowired
        private OrderService orderService;

        @Autowired
        private UserService userService;

        @Autowired
        private JwtTokenUtil jwtTokenUtil;

        @PostMapping("/place")
        public ResponseEntity<Map<String, Object>> placeOrder(@Valid
                @RequestHeader(value = "Authorization", required = false) String authHeader,
                @RequestBody PlaceOrderRequest placeOrderRequest, HttpSession session) {

            Map<String, Object> response = new HashMap<>();

            try {
                if (authHeader == null || !authHeader.startsWith("Bearer")) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("message", "Authorization header missing or invalid"));
                }

                String jwt = authHeader.substring(7);
                String mobile = jwtTokenUtil.extractMobile(jwt);

                UserDetails userDetails = userService.loadUserByUsername(mobile);

                if (!jwtTokenUtil.isTokenValid(jwt, userDetails)) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("message", "Invalid or expired token."));
                }

                TblOrder newOrder = orderService.placeOrder(mobile, placeOrderRequest, session);

                response.put("message", "Order placed successfully!");
                response.put("displayOrderNumber", newOrder.getDisplayOrderNumber());
                response.put("orderStatus", newOrder.getOrderStatus());
                response.put("orderTotal", newOrder.getOrderTotal());
                response.put("orderDate", newOrder.getOrderDate());

                return ResponseEntity.ok(response);

            } catch (IllegalArgumentException e) {
                response.put("message", e.getMessage());
                return ResponseEntity.badRequest().body(response);
            } catch (Exception e) {
                response.put("message", "Failed to place order: " + e.getMessage());
                e.printStackTrace();
                return ResponseEntity.internalServerError().body(response);
            }
        }


//
//        @GetMapping("/my-order")
//    public ResponseEntity<Map<String, Object>> getMyOrder(
//            @AuthenticationPrincipal UserDetails currentUserDetails){
//        Map<String, Object> response = new HashMap<>();
//        try {
//            String mobileNumber = currentUserDetails.getUsername();
//
//            List<TblOrder> orders = orderService.getOrdersForUser(mobileNumber);
//
//            List<Map<String, Object>> orderDtos = orders.stream().map(order ->{
//                Map<String, Object> dto = new HashMap<>();
//                dto.put("orderId", order.getOrderId());
//                dto.put("orderStatus", order.getOrderStatus());
//                dto.put("orderTotal", order.getOrderTotal());
//                dto.put("orderDate", order.getOrderDate());
//                dto.put("shippingAddress", order.getAddressLine1() + ", " + order.getCity() +
//                        ", " + order.getState() + " - " + order.getZipCode());
//                dto.put("paymentMethod", order.getPaymentMethod());
//
//                return  dto;
//            }).collect(Collectors.toList());
//            response.put("message", "Order retrieved successfully.");
//            response.put("orders", orderDtos);
//            return ResponseEntity.ok(response);
//        } catch (IllegalArgumentException e) {
//           response.put("message", e.getMessage());
//           return ResponseEntity.badRequest().body(response);
//        } catch (Exception e) {
//            response.put("message", "Failed to retrieve order: " + e.getMessage());
//            e.printStackTrace();
//            return ResponseEntity.internalServerError().body(response);
//        }
//    }
//
//    @GetMapping("/{orderId}")
//    public ResponseEntity<Map<String, Object>> getOrderById(
//            @AuthenticationPrincipal UserDetails currentUserDetails,
//            @PathVariable Long orderId) {
//        Map<String, Object> response = new HashMap<>();
//
//        try {
//            String mobileNumber = currentUserDetails.getUsername();
//
//            TblUser user = userService.findUserByMobile(mobileNumber);
//
//            TblOrder order = orderService.getOderById(orderId).orElseThrow(()-> new IllegalArgumentException(
//            "order not found with ID: " + orderId));
//
//            if (!order.getUser().getId().equals(user.getId())) {
//                response.put("message", "Unauthorized access to order");
//
//                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
//            }
//                Map<String, Object> orderDto = new HashMap<>();
//                orderDto.put("orderId", order.getOrderId());
//                orderDto.put("orderStatus", order.getOrderStatus());
//                orderDto.put("orderTotal", order.getOrderTotal());
//                orderDto.put("orderDate", order.getOrderDate());
//                orderDto.put("firstName", order.getFirstName());
//                orderDto.put("lastName", order.getLastName());
//                orderDto.put("addressLine1", order.getAddressLine1());
//                orderDto.put("addressLine2", order.getAddressLine2());
//                orderDto.put("city", order.getCity());
//                orderDto.put("state", order.getState());
//                orderDto.put("zipCode", order.getZipCode());
//                orderDto.put("mobileNumber", order.getMobileNumber());
//                orderDto.put("email", order.getEmail());
//                orderDto.put("paymentMethod", order.getPaymentMethod());
//
//                response.put("message", "Order retrieved  successfully.");
//                response.put("order", orderDto);
//                return ResponseEntity.ok(response);
//
//        }catch (IllegalArgumentException e){
//            response.put("message", e.getMessage());
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
//        }catch (Exception e){
//            response.put("message", "Failed to retrieve order: " + e.getMessage());
//            e.printStackTrace();
//            return  ResponseEntity.internalServerError().body(response);
//        }
//    }
}
