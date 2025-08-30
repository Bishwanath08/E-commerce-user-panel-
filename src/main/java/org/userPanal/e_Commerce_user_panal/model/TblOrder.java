package org.userPanal.e_Commerce_user_panal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.userPanal.e_Commerce_user_panal.Enum.OrderStatus;
import org.userPanal.e_Commerce_user_panal.Enum.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "tbl_order")
public class TblOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String orderId;

    @Column(unique = true, nullable = false)
    private String displayOrderNumber;

    @Enumerated(EnumType.STRING) // Store enum as String in DB
    @Column(nullable = false)
    private OrderStatus orderStatus;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private TblUser user;


    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false)
    private String addressLine1;
    private String addressLine2;


    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "State is required")
    private String state;

    @NotBlank(message = "Zip Code is required")
    @Pattern(regexp = "^[0-9]{6}$", message = "Zip Code must be 6 digits") // Example for Indian Pincode
    private String zipCode;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be 10 digits")
    private String mobileNumber;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal orderTotal;

    @Column(nullable = false, updatable = false)
    private LocalDateTime orderDate;

    public TblOrder(TblUser user, String shippingAddress, @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Please provide valid mobile number.") String mobile,
                    @NotEmpty(message = "Email cannot be empty") @Email(message = "Invalid email format")
                    @Pattern(regexp = "^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$", message = "Invalid email address.")
                    String email, PaymentMethod paymentMethod, BigDecimal orderTotal) {

    }

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<TblOrderItem> orderItems = new HashSet<>();

    public void  addOrderItem(TblOrderItem item) {
        orderItems.add(item);
        item.setOrder(this);
    }

}
