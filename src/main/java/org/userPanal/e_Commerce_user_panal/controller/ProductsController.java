package org.userPanal.e_Commerce_user_panal.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.userPanal.e_Commerce_user_panal.dto.AddToCartRequest;
import org.userPanal.e_Commerce_user_panal.dto.CartItemDto;
import org.userPanal.e_Commerce_user_panal.jwt.JwtTokenUtil;
import org.userPanal.e_Commerce_user_panal.model.TblCategory;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import org.userPanal.e_Commerce_user_panal.repository.ProductRepository;
import org.userPanal.e_Commerce_user_panal.service.CartService;
import org.userPanal.e_Commerce_user_panal.service.CategoryService;
import org.userPanal.e_Commerce_user_panal.service.ProductService;
import org.userPanal.e_Commerce_user_panal.service.UserService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/products")
public class ProductsController {

    private static final Logger logger = LoggerFactory.getLogger(ProductsController.class);

    @Autowired
    private ProductService productService;

    @Autowired
    private CartService cartService;
    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @GetMapping("/subcategory/{subCategoryId}")
    public String getProductsBySubCategory(@PathVariable Long subCategoryId, Model model) {
        model.addAttribute("showProductList", true);
        model.addAttribute("showProductDetail", false);
        List<TblProducts> products = productService.getProductsBySubCategory(subCategoryId);
        model.addAttribute("products", products);
        List<TblCategory> categories = categoryService.getAllCategories();
        model.addAttribute("categories", categories);
        return "dashboard";
    }

    @GetMapping("/detail/{productId}")
    public String getProductsById(@PathVariable("productId") Long productId, Model model, RedirectAttributes redirectAttributes, Authentication authentication, HttpSession session) {

        logger.info("Received request for product details  with ID: {}", productId);
        Optional<TblProducts> productOptional = productService.getProductById(productId);
        if (productOptional.isPresent()) {
            TblProducts products = productOptional.get();
            if (products.getIsDeleted() != null && products.getIsDeleted()) {
                logger.warn("Attempted to view delete product with ID: {}", productId);
                redirectAttributes.addFlashAttribute("errorMessage", "Product is no longer available.");
                return "redirect:/products/subcategory/{subCategoryId}";
            }
            model.addAttribute("showProductList", true);
            model.addAttribute("showProductDetail", false);
            List<TblCategory> categories = categoryService.getAllCategories();
            model.addAttribute("categories", categories);
            model.addAttribute("product", products);

            List<CartItemDto> currentUserCartItems = cartService.getCartItemsForDisplay(session);

            boolean isInCartForProduct = cartService.isProductInCart(currentUserCartItems, products.getId());
            model.addAttribute("inCart", isInCartForProduct);
            logger.info("Successfully retrieved and displaying details for product ID: {}", productId);
            return "dashboard";
        } else {
            logger.warn("Product with ID {} not found.", productId);
            redirectAttributes.addFlashAttribute("errorMessage", "Product not found.");
            return "redirect:/products/subcategory/{subCategoryId}";
        }
    }


    @GetMapping("/images/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> serverProductImage(@PathVariable String filename) {
        Resource file = productService.loadImageAsResource(filename);

        if (file == null) {
            return ResponseEntity.notFound().build();
        }

        String contentType = "application/octet-stream";
        try {
            contentType = file.getURL().openConnection().guessContentTypeFromName(file.getFilename());
        } catch (Exception e) {

        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType)).header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFilename() + "\"").body(file);
    }

    @PostMapping("/add-to-cart-ajax")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addProductToCartAjax(@RequestBody AddToCartRequest request,
                                                                    HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        if (request.getProductId() == null || request.getQuantity() < 1) {
            response.put("success", false);
            response.put("message", "Invalid product ID or quantity.");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        try {
            cartService.addItemToCart(request.getProductId(), request.getQuantity(), session);

            List<CartItemDto> currentCartItems = cartService.getCartItemsForDisplay(session);
            int newCartItemCount = cartService.getCartItemCount(currentCartItems);

            response.put("cartItemCount", newCartItemCount);
            response.put("success", true);
            response.put("message", "Product added to cart!");

                return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "An unexpected error occurred while adding to cart.");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

}



