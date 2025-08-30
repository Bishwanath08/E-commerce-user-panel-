// Global utility for displaying messages (assuming it exists in utils.js)
// window.displayMessage = (message, type) => { /* ... */ };
// window.clearMessages = () => { /* ... */ };

// Initialize checkout page with backend data
async function handlePlaceOrder() {
    // Show loading spinner for place order
    const loadingSpinner = document.getElementById("loading-spinner"); // Assuming same spinner ID
    if (loadingSpinner) loadingSpinner.style.display = "block";

    try {
        const authToken = localStorage.getItem("authToken");
        if (!authToken) {
            alert("You must log in before placing an order.");
            window.location.href = "/api/auth/login-signup-page";
            return;
        }
        const checkoutForm = document.getElementById("checkout-form");
        if (!checkoutForm.checkValidity()) {
            checkoutForm.classList.add('was-validated'); // Show Bootstrap validation feedback
            alert("Please fill in all required fields correctly.");
            return; // Stop if form is invalid
        }
        const orderTotalSpan = document.getElementById("order-total");
        if (!orderTotalSpan) {
            alert("Order total element not found.");
            return;
        }

        const totalText = orderTotalSpan.textContent.replace(/[^\d.]/g, '');
        const orderTotal = parseFloat(totalText);

        const paymentMethod = document.querySelector('input[name="paymentMethod"]:checked')?.value || "COD";
        if (!paymentMethod) {
                    alert("Please select a payment method.");
                    return;
        }
        const firstNameEl = document.getElementById("firstName");
        const lastNameEl = document.getElementById("lastName");
        const emailEl = document.getElementById("email");
        const mobileEl = document.getElementById("mobile");
        const addressEl = document.getElementById("address");
        const cityEl = document.getElementById("city");
        const zipEl = document.getElementById("zip");
        const stateEl = document.getElementById("state");

        // Basic validation for required fields
        if (!firstNameEl.value || !lastNameEl.value || !emailEl.value || !mobileEl.value || !addressEl.value || !cityEl.value || !zipEl.value) {
            alert("Please fill in all required shipping information.");
            return;
        }

        const orderRequest = {
            fullName: `${firstNameEl.value} ${lastNameEl.value}`,
            email: emailEl.value,
            mobile: mobileEl.value,
            address: addressEl.value,
            city: cityEl.value,
            zipCode: zipEl.value,
            state: stateEl.value,
            paymentMethod,
            orderTotal: orderTotal || 0 // Ensure orderTotal is not NaN
        };

        const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute("content");
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute("content");

        if (!csrfToken || !csrfHeader) {
            console.error("CSRF token or header not found.");
            alert("Security error: CSRF token missing. Please refresh the page.");
            return;
        }

        const response = await fetch(`/orders/place`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": `Bearer ${authToken}`,
                [csrfHeader]: csrfToken
            },
            body: JSON.stringify(orderRequest)
        });

        const responseText = await response.text();
        let responseData = {};

        if (responseText) {
            try {
                responseData = JSON.parse(responseText);
            } catch (jsonParseError) {
                console.error("Failed to parse JSON response for place order:", jsonParseError, "Raw response:", responseText);
                // If it's not JSON, assume a generic error or HTML response
                responseData.message = "An unexpected server response was received.";
            }
        }

        if (response.ok) {
            alert("Order placed successfully! Your order ID is: " + (responseData.orderId || "N/A"));
            // Clear client-side cart after successful order
            if (window.clearClientCart) { // Assuming clearClientCart is in utils.js
                window.clearClientCart();
            }
            window.location.href = "/order-success"; // Redirect to a success page
        } else {
            // Server returned an error (e.g., 400, 403, 500)
            const errorMessage = responseData.message || `Order failed: ${response.statusText}`;
            alert(errorMessage);

            // Optional: Handle specific error codes if needed
            if (response.status === 401 || response.status === 403) {
                // If unauthorized or forbidden, redirect to login
                setTimeout(() => window.location.href = "/api/auth/login-signup-page", 1000);
            }
        }
    } catch (error) {
        console.error("Network error or unhandled exception placing order:", error);
        alert("An unexpected error occurred while placing your order. Please try again.");
    } finally {
        if (loadingSpinner) loadingSpinner.style.display = "none"; // Always hide spinner
    }
}


// Fetch checkout data from backend
async function fetchCheckoutData() {
    const token = localStorage.getItem("authToken");
    console.log("Token before fetch:", token ? "present" : "missing"); // Avoid logging actual token

    const loadingSpinner = document.getElementById("loading-spinner");
    const checkoutContent = document.getElementById("checkout-content");

    if (loadingSpinner) loadingSpinner.style.display = "block"; // Show spinner
    if (checkoutContent) checkoutContent.style.display = "none"; // Hide content while loading

    if (!token) {
        alert("You must log in to access checkout.");
        if (loadingSpinner) loadingSpinner.style.display = "none";
        window.location.href = "/api/auth/login-signup-page";
        return;
    }

    try {
        const response = await fetch(`/cart/checkout`, {
            method: "GET",
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            }
        });

        const responseText = await response.text(); // Read response body once
        let responseData = {}; // To store parsed JSON or default empty object

        // Attempt to parse JSON only if Content-Type is JSON
        const contentType = response.headers.get("Content-Type");
        if (contentType && contentType.includes("application/json")) {
            try {
                responseData = JSON.parse(responseText);
            } catch (jsonParseError) {
                console.error("Failed to parse JSON response for checkout data:", jsonParseError, "Raw response:", responseText);
                alert("Invalid JSON response from server for checkout data.");
                return; // Stop execution on JSON parse error
            }
        } else {
            // Handle non-JSON responses (e.g., HTML error pages, plain text errors)
            console.error("Unexpected non-JSON response for checkout data:", response.status, responseText);
            alert(`Unexpected server response type: ${response.status}. Please try again.`);
            // Optionally redirect if it's a 401/403 or specific HTML login page
            if (response.status === 401 || response.status === 403) {
                 window.location.href = "/api/auth/login-signup-page";
            }
            return; // Stop execution
        }

        if (!response.ok) {
            // Handle HTTP errors (4xx, 5xx)
            const errorMessage = responseData.message || `Failed to fetch checkout details: ${response.statusText}`;
            console.error("Server returned error for checkout data:", response.status, responseData);
            alert(errorMessage);
            // Redirect to login if unauthorized
            if (response.status === 401) {
                window.location.href = "/api/auth/login-signup-page";
            }
            return; // Stop execution
        }

        // If we reach here, response.ok is true and responseData is valid JSON
        console.log("Checkout data received:", responseData);
        renderCheckoutSummary(responseData);

    } catch (fetchError) {
        console.error("Network error during fetchCheckoutData:", fetchError);
        alert("Network error. Please check your connection and try again.");
    } finally {
        if (loadingSpinner) loadingSpinner.style.display = "none"; // Always hide spinner
        // if (checkoutContent) checkoutContent.style.display = "block"; // Show content only if successful render
    }
}

function renderCheckoutSummary(checkoutData) {
    if (!checkoutData) {
        console.error("renderCheckoutSummary received no data.");
        alert("Could not render checkout summary due to missing data.");
        return;
    }

    const subtotal = checkoutData.cartTotal ?? 0;
    const tax = checkoutData.taxAmount ?? 0;
    const total = checkoutData.orderTotal ?? 0;

    const cartTotalEl = document.getElementById("cart-total");
    const taxAmountEl = document.getElementById("tax-amount");
    const orderTotalEl = document.getElementById("order-total");

    if (cartTotalEl) cartTotalEl.textContent = subtotal.toFixed(2);
    if (taxAmountEl) taxAmountEl.textContent = tax.toFixed(2);
    if (orderTotalEl) orderTotalEl.textContent = total.toFixed(2);

    const cartItemsContainer = document.getElementById("cart-items-container");
    if (cartItemsContainer) {
        cartItemsContainer.innerHTML = ''; // Clear previous items

        if (Array.isArray(checkoutData.cartItems) && checkoutData.cartItems.length > 0) {
            checkoutData.cartItems.forEach(item => {
                const li = document.createElement("li");
                li.className = "list-group-item d-flex justify-content-between align-items-center"; // Added align-items-center

                const itemName = item.productName || 'Unnamed Product';
                const quantity = item.quantity ?? 1;
                const price = item.price ?? 0;

                li.innerHTML = `
                    <div>
                        ${itemName} <small class="text-muted">(x${quantity})</small>
                    </div>
                    <div>₹ ${(price * quantity).toFixed(2)}</div>
                `;
                cartItemsContainer.appendChild(li);
            });
        } else {
            // Display a message if cart is empty
            const emptyMessage = document.createElement("li");
            emptyMessage.className = "list-group-item text-center text-muted";
            emptyMessage.textContent = "Your cart is empty.";
            cartItemsContainer.appendChild(emptyMessage);
            // Optionally disable place order button
            const placeOrderBtn = document.getElementById("place-order-btn");
            if(placeOrderBtn) placeOrderBtn.disabled = true;
        }
    }

    // ✅ Finally, show the content once rendering is complete and successful
    const checkoutContent = document.getElementById("checkout-content"); // Re-get it or pass it
    if (checkoutContent) checkoutContent.style.display = "block";
}


// DOM Ready
document.addEventListener("DOMContentLoaded", () => {
    const checkoutForm = document.getElementById("checkout-form");
    const placeOrderBtn = document.getElementById("place-order-btn");

    if (placeOrderBtn) {
        placeOrderBtn.addEventListener("click", handlePlaceOrder);
    }

    // Only fetch data if the checkoutForm exists on the page
    if (checkoutForm) {
        fetchCheckoutData();
    }
});


// This function should ideally be in a more general file like product-detail.js or utils.js
// and should also update the client-side cart.
async function addToCart(productId, quantity = 1) {
    const token = localStorage.getItem("authToken");
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    if (!csrfToken || !csrfHeader) {
        console.error("CSRF token or header not found.");
        alert("Security error: CSRF token missing. Please refresh the page.");
        return;
    }

    try {
        const response = await fetch('/products/add-to-cart-ajax', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                ...(token && { 'Authorization': `Bearer ${token}` }),
                [csrfHeader]: csrfToken // Add CSRF header
            },
            body: JSON.stringify({
                productId: productId,
                quantity: quantity
            })
        });

        const responseText = await response.text(); // Read once
        let result = {};

        if (responseText) {
            try {
                result = JSON.parse(responseText);
            } catch (jsonParseError) {
                console.error("Failed to parse JSON response for add to cart:", jsonParseError, "Raw response:", responseText);
                alert("Unexpected server response for add to cart.");
                return;
            }
        }

        if (response.ok) {
            alert(result.message || "Item added to cart!");
            // OPTIONAL: Update client-side cart count or full cart here
            // e.g., if your server returns the updated cart items as part of the result
            // if (result.cartItems) {
            //     window.saveClientCart(result.cartItems);
            // } else {
            //     // If server doesn't return cart items, you might need to re-fetch
            //     // window.fetchAndSyncClientCart(); // Assuming this is defined
            // }
        } else {
            alert(result.message || "Failed to add item to cart. Unknown error.");
        }

    } catch (err) {
        console.error("Network error adding to cart:", err);
        alert("Network error. Please check your connection and try again.");
    }
}
