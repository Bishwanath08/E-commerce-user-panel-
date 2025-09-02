// Ensure all code runs after the DOM is fully loaded
document.addEventListener("DOMContentLoaded", function () {

    // 1. Define showPopup function FIRST, so it's globally accessible within this DOMContentLoaded scope
    function showPopup(message, type) {
        let popup = document.createElement("div");
        popup.className = "custom-popup"; // Base class

        // Add type-specific class
        if (type === 'success') {
            popup.classList.add("custom-popup--success");
        } else if (type === 'error') {
            popup.classList.add("custom-popup--error");
        } else {
            popup.classList.add("custom-popup--info"); // Optional: add a default info style
        }

        popup.innerHTML = `
            <div class="custom-popup-content">
                <p>${message}</p>
                <button id="closePopupBtn">OK</button>
            </div>
        `;
        document.body.appendChild(popup);

        document.getElementById("closePopupBtn").addEventListener("click", function () {
            popup.remove();
        });

        // Optional: Auto-close after a few seconds for success messages
        if (type === 'success') {
            setTimeout(() => {
                popup.remove();
            }, 3000); // Popup disappears after 3 seconds
        }
    }

    // 2. Define your DOM elements and event listeners
    const checkoutForm = document.getElementById("checkout-form");
    const placeOrderBtn = document.getElementById("placeOrderBtn"); // Changed from place-order-btn based on your code

    if (placeOrderBtn) {
        placeOrderBtn.addEventListener("click", handlePlaceOrder);
    }

    // 3. Define your other functions that use showPopup
    async function handlePlaceOrder(event) {
        event.preventDefault();

        if (!checkoutForm) {
            console.error("Checkout form not found!");
            showPopup("An internal error occurred: Checkout form not found.", "error");
            return;
        }

        if (!checkoutForm.checkValidity()) {
            checkoutForm.classList.add("was-validated");
            showPopup("Please fill in all required fields correctly.", "error");
            return;
        }

        const orderRequest = {
            firstName: document.getElementById("firstName").value,
            lastName: document.getElementById("lastName").value,
            addressLine1: document.getElementById("addressLine1").value,
            addressLine2: document.getElementById("addressLine2").value,
            city: document.getElementById("city").value,
            state: document.getElementById("state").value,
            zipCode: document.getElementById("zipCode").value,
            mobileNumber: document.getElementById("mobileNumber").value,
            email: document.getElementById("email").value,
            paymentMethod: document.querySelector("input[name='paymentMethod']:checked")?.value,
            orderTotal: parseFloat(document.getElementById("order-total").innerText) || 0
        };

        const token = localStorage.getItem("authToken");

        try {
            const response = await fetch(`/orders/place`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": "Bearer " + token
                },
                body: JSON.stringify(orderRequest)
            });

            console.log("🔍 Response status:", response.status);

            if (!response.ok) {
                const errorText = await response.text();
                let errorMessage = `Server responded with ${response.status}: ${errorText}`;

                try {
                    const errorJson = JSON.parse(errorText);
                    if (errorJson.message) {
                        errorMessage = errorJson.message;
                    }
                } catch (e) {
                    // Not a JSON error, use raw text
                }
                throw new Error(errorMessage);
            }

            const data = await response.json();

            showPopup(`Order placed successfully!
                Order ID: ${data.displayOrderNumber}
                Order Date: ${data.orderDate}`, "success");
             setTimeout(() => {
                            window.location.href = "/"; // Redirect to the home page
             }, 2000);

        } catch (error) {
            console.error("❌ Error placing order:", error);
            showPopup(error.message || "An unexpected error occurred while placing your order.", "error");
        } finally {
            // Any cleanup or loading indicator hiding
        }
    }

    async function fetchCheckoutData() {
        const token = localStorage.getItem("authToken");
        console.log("Token before fetch:", token ? "present" : "missing");

        const loadingSpinner = document.getElementById("loading-spinner");
        const checkoutContent = document.getElementById("checkout-content");

        if (loadingSpinner) loadingSpinner.style.display = "block";
        if (checkoutContent) checkoutContent.style.display = "none";

        if (!token) {
            showPopup("You must log in to access checkout.", "error");
            if (loadingSpinner) loadingSpinner.style.display = "none";
            setTimeout(() => {
                window.location.href = "/api/auth/login-signup-page";
            }, 1500);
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

            const responseText = await response.text();
            let responseData = {};

            const contentType = response.headers.get("Content-Type");
            if (contentType && contentType.includes("application/json")) {
                try {
                    responseData = JSON.parse(responseText);
                } catch (jsonParseError) {
                    console.error("Failed to parse JSON response for checkout data:", jsonParseError, "Raw response:", responseText);
                    showPopup("Invalid JSON response from server for checkout data.", "error");
                    return;
                }
            } else {
                console.error("Unexpected non-JSON response for checkout data:", response.status, responseText);
                showPopup(`Unexpected server response type: ${response.status}. Please try again.`, "error");
                if (response.status === 401 || response.status === 403) {
                    setTimeout(() => {
                        window.location.href = "/api/auth/login-signup-page";
                    }, 1500);
                }
                return;
            }

            if (!response.ok) {
                const errorMessage = responseData.message || `Failed to fetch checkout details: ${response.statusText}`;
                console.error("Server returned error for checkout data:", response.status, responseData);
                showPopup(errorMessage, "error");
                if (response.status === 401) {
                    setTimeout(() => {
                        window.location.href = "/api/auth/login-signup-page";
                    }, 1500);
                }
                return;
            }

            console.log("Checkout data received:", responseData);
            renderCheckoutSummary(responseData);

        } catch (fetchError) {
            console.error("Network error during fetchCheckoutData:", fetchError);
            showPopup("Network error. Please check your connection and try again.", "error");
        } finally {
            if (loadingSpinner) loadingSpinner.style.display = "none";
        }
    }

    function renderCheckoutSummary(checkoutData) {
        if (!checkoutData) {
            console.error("renderCheckoutSummary received no data.");
            showPopup("Could not render checkout summary due to missing data.", "error");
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
            cartItemsContainer.innerHTML = '';

            if (Array.isArray(checkoutData.cartItems) && checkoutData.cartItems.length > 0) {
                checkoutData.cartItems.forEach(item => {
                    const li = document.createElement("li");
                    li.className = "list-group-item d-flex justify-content-between align-items-center";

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
                const emptyMessage = document.createElement("li");
                emptyMessage.className = "list-group-item text-center text-muted";
                emptyMessage.textContent = "Your cart is empty.";
                cartItemsContainer.appendChild(emptyMessage);
                const placeOrderBtn = document.getElementById("place-order-btn");
                if (placeOrderBtn) placeOrderBtn.disabled = true;
            }
        }

        const checkoutContent = document.getElementById("checkout-content");
        if (checkoutContent) checkoutContent.style.display = "block";
    }

    async function addToCart(productId, quantity = 1) {
        const token = localStorage.getItem("authToken");
        const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

        if (!csrfToken || !csrfHeader) {
            console.error("CSRF token or header not found.");
            showPopup("Security error: CSRF token missing. Please refresh the page.", "error");
            return;
        }

        try {
            const response = await fetch('/products/add-to-cart-ajax', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    ...(token && { 'Authorization': `Bearer ${token}` }),
                    [csrfHeader]: csrfToken
                },
                body: JSON.stringify({
                    productId: productId,
                    quantity: quantity
                })
            });

            const responseText = await response.text();
            let result = {};

            if (responseText) {
                try {
                    result = JSON.parse(responseText);
                } catch (jsonParseError) {
                    console.error("Failed to parse JSON response for add to cart:", jsonParseError, "Raw response:", responseText);
                    showPopup("Unexpected server response for add to cart.", "error");
                    return;
                }
            }

            if (response.ok) {
                showPopup(result.message || "Item added to cart!", "success");
            } else {
                showPopup(result.message || "Failed to add item to cart. Unknown error.", "error");
            }

        } catch (err) {
            console.error("Network error adding to cart:", err);
            showPopup("Network error. Please check your connection and try again.", "error");
        }
    }

    // 4. Trigger initial data fetch if checkout form exists
    const initialCheckoutForm = document.getElementById("checkout-form");
    if (initialCheckoutForm) {
        fetchCheckoutData();
    }
}); // End of DOMContentLoaded
