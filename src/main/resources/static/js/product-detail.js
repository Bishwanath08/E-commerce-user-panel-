document.addEventListener('DOMContentLoaded', function () {
    const quantityInput = document.getElementById('quantity');
    const addToCartButton = document.getElementById('addToCartButton');
    const cartItemCountBadge = document.getElementById('cartItemCountBadge');
    const buyNowQuantityInput = document.getElementById('buyNowQuantity');

    // --- Helper: Update Add to Cart Button UI ---
    function updateButtonState(isInCart) {
        if (!addToCartButton) return;

        const iconElement = addToCartButton.querySelector('i');
        const textElement = addToCartButton.querySelector('span');

        if (isInCart) {
            addToCartButton.classList.remove('btn-primary');
            addToCartButton.classList.add('btn-success');
            if (iconElement) {
                iconElement.classList.remove('bi-cart-plus');
                iconElement.classList.add('bi-check-circle');
            }
            if (textElement) {
                textElement.textContent = 'In Cart';
            } else {
                addToCartButton.textContent = 'In Cart';
            }
            quantityInput.disabled = true;
            addToCartButton.dataset.productInCart = 'true';
        } else {
            addToCartButton.classList.remove('btn-success');
            addToCartButton.classList.add('btn-primary');
            if (iconElement) {
                iconElement.classList.remove('bi-check-circle');
                iconElement.classList.add('bi-cart-plus');
            }
            if (textElement) {
                textElement.textContent = 'Add to Cart';
            } else {
                addToCartButton.textContent = 'Add to Cart';
            }
            quantityInput.disabled = false;
            addToCartButton.dataset.productInCart = 'false';
        }
    }

    // --- Init: Set initial button state ---
    if (addToCartButton) {
        updateButtonState(addToCartButton.dataset.productInCart === 'true');
    }

    // --- Event Listener: Add to Cart Button ---
    if (addToCartButton) {
        addToCartButton.addEventListener('click', function () {
            const isInCart = this.dataset.productInCart === 'true';

            // If already in cart, open modal
            if (isInCart) {
                console.log('[product-detail.js] Product already in cart. Trying to open cart modal...');
                if (typeof window.loadCartContentIntoModal === 'function') {
                    window.loadCartContentIntoModal();
                } else {
                    console.warn('[product-detail.js] loadCartContentIntoModal is not defined. Redirecting to /cart.');
                    window.location.href = '/cart'; // Fallback
                }
                return;
            }

            // Add new item to cart
            const productId = this.dataset.productId;
            const quantity = quantityInput.value;
            const parsedQuantity = parseInt(quantity);

            if (parsedQuantity < 1 || parsedQuantity > parseInt(quantityInput.max) || isNaN(parsedQuantity)) {
                alert('Please enter a valid quantity.');
                return;
            }

           const requestBody = {
                          productId: productId,
                          quantity: quantity
                      };

            // Get CSRF token from meta tags
             const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
              const csrfHeaderName = document.querySelector('meta[name="_csrf_header"]')?.content;

              const headers = {
                  'Content-Type': 'application/json'
              };
              if (csrfToken && csrfHeaderName) {
                  headers[csrfHeaderName] = csrfToken;
              } else {
                  console.warn('[product-detail.js] CSRF token not found. POST request might fail.');
              }

             fetch('/products/add-to-cart-ajax', {
                            method: 'POST',
                            headers: headers,
                            body: JSON.stringify(requestBody)
             })
            .then(response => {
                if (!response.ok) {
                    return response.json().then(err => {
                        throw new Error(err.message || `HTTP error! status: ${response.status}`);
                    }).catch(() => {
                        throw new Error(`HTTP error! status: ${response.status}`);
                    });
                }
                return response.json();
            })
                .then(data => {
                    if (data.success) {
                        if (cartItemCountBadge && typeof data.cartItemCount !== 'undefined') {
                            cartItemCountBadge.textContent = data.cartItemCount;
                        }
                        updateButtonState(true);

                        if (typeof window.loadCartContentIntoModal === 'function') {
                            window.loadCartContentIntoModal();
                        } else {
                            alert(data.message || 'Product added to cart successfully!');
                        }
                    } else {
                        alert(data.message || 'Error adding product to cart.');
                    }
                })
                .catch(error => {
                    console.error('[product-detail.js] Error adding to cart:', error);
                    alert('An unexpected error occurred: ' + error.message);
                });
        });
    }

    // --- Sync "Buy Now" quantity with product quantity input ---
    if (quantityInput && buyNowQuantityInput) {
        quantityInput.addEventListener('input', function () {
            buyNowQuantityInput.value = quantityInput.value;
        });
        buyNowQuantityInput.value = quantityInput.value;
    }
});
