package org.userPanal.e_Commerce_user_panal.dto;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import java.math.BigDecimal;

@Getter
@Setter
public class CartItemDto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long productId;
    private String productName;
    private String productImage;
    private Double price;
    private int quantity;
    private int availableQuantity;
    private BigDecimal subtotal;


    public CartItemDto() {
        // default constructor
    }

    public CartItemDto(TblProducts product, String productName, String productImage,
                       Double price, Integer quantity, Integer availableQuantity) {
        this.productId = (product != null) ? product.getId() : null;
        this.productName = (productName != null) ? productName : "";
        this.productImage = (productImage != null) ? productImage : "";
        this.price = (price != null) ? price : 0.0;
        this.quantity = (quantity != null) ? quantity : 0;
        this.availableQuantity = (availableQuantity != null) ? availableQuantity : 0;
        this.subtotal = BigDecimal.valueOf(this.price * this.quantity);
    }




    public BigDecimal getSubtotal() {
        if (this.price == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal priceBigDecimal = new BigDecimal(String.valueOf(this.price));

        return priceBigDecimal.multiply(BigDecimal.valueOf(this.quantity));
    }

    public void setQuantity(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }
        this.quantity = quantity;
//        this.subtotal = this.price.multiply(BigDecimal.valueOf(quantity));
    }


}

