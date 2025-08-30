// Ensure all DOM-related operations wait until the document is fully loaded
document.addEventListener('DOMContentLoaded', function() {

    // --- DOM Element References ---
    const cartModalElement = document.getElementById('cartModal');

    if (!cartModalElement) {
        console.warn("[modal_cart.js] Cart modal element (#cartModal) not found. Modal cart functionality will not work.");
        return;
    }

    const cartModal = new bootstrap.Modal(cartModalElement);
    const cartModalBody = document.getElementById('cartModalBody');
    if (!cartModalBody) {
        console.error("[modal_cart.js] Cart modal body (#cartModalBody) not found. Cannot load cart content.");
    }

    const viewCartModalButton = document.getElementById('viewCartModalButton');

    // --- CSRF Token Variables ---
    let csrfToken = null;
    let csrfHeaderName = null;

//    try {
//        const csrfMeta = document.querySelector('meta[name="_csrf"]');
//        const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
//
//        if (csrfMeta && csrfHeaderMeta) {
//            csrfToken = csrfMeta.content;
//            csrfHeaderName = csrfHeaderMeta.content;
//        } else {
//            console.warn("[modal_cart.js] CSRF meta tags not found. AJAX POST requests might fail if CSRF is enabled in Spring Security.");
//            console.warn("Current page URL where CSRF meta tags are missing:", window.location.href);
//        }
//    } catch (e) {
//        console.error("[modal_cart.js] Error retrieving CSRF meta tags:", e);
//    }

    // --- Event Listener for View Cart Button ---
    if (viewCartModalButton) {
        viewCartModalButton.addEventListener('click', function(event) {
            event.preventDefault();
            window.loadCartContentIntoModal();
        });
    }

    // --- Global Function: loadCartContentIntoModal ---
    window.loadCartContentIntoModal = async function() {
        if (cartModalBody) {
            cartModalBody.innerHTML = `
                <div class="text-center py-5">
                    <div class="spinner-border text-primary" role="status">
                        <span class="visually-hidden">Loading...</span>
                    </div>
                    <p class="mt-2">Loading your cart...</p>
                </div>
            `;
        }

        const authToken = localStorage.getItem('authToken');

        const fetchOptions = {
            method: 'GET',
            headers: {
                'Content-Type': 'text/html'
            }
        };

        if (authToken) {
            fetchOptions.headers['Authorization'] = `Bearer ${authToken}`;
        }

        try {
            const response = await fetch('/cart/cart-content', fetchOptions);

            // --- IMPROVED ERROR HANDLING FOR 401/403 ---
            if (!response.ok) {
                if (response.status === 401) {
                    // Unauthorized: session expired or not logged in
                    window.displayMessage('Your session has expired. Please log in again.', 'danger');
                    cartModal.hide(); // Hide the cart modal
                    // Consider redirecting only if not already on login page
                    setTimeout(() => {
                        if (!window.location.pathname.includes('/auth-model')) {
                            window.location.href = '/auth-model';
                        }
                    }, 1500);
                    throw new Error("Unauthorized: Session expired."); // Stop further processing
                } else if (response.status === 403) {
                    // Forbidden: access denied
                    window.displayMessage('Access denied. You do not have permission to view the cart.', 'danger');
                    cartModal.hide(); // Hide the cart modal
                    throw new Error("Forbidden: Access denied."); // Stop further processing
                }
                // For other non-OK statuses, throw a generic error
                const errorText = await response.text();
                throw new Error(`Failed to load cart content (Status: ${response.status}): ${errorText}`);
            }

            const html = await response.text();
            if (cartModalBody) {
                cartModalBody.innerHTML = html;
                attachModalFormHandlers();
            }

            cartModal.show();

        } catch (error) {
            console.error('[modal_cart.js] Error loading cart content:', error);
            if (cartModalBody) {
                let errorMessageForUser = `Failed to load cart: ${error.message}`;
                // This part will only catch errors that weren't caught by the specific 401/403 checks above,
                // or network errors like "Failed to fetch".
                if (error.message.includes('Failed to fetch') || error.message.includes('Network response was not ok')) {
                    errorMessageForUser = "Could not connect to the server. Please check your internet connection.";
                }
                // If a specific message was already displayed by the 401/403 block, avoid overwriting.
                // You might refine window.displayMessage to handle this.
                if (!errorMessageForUser.includes("Unauthorized") && !errorMessageForUser.includes("Forbidden") && !errorMessageForUser.includes("session expired")) {
                     cartModalBody.innerHTML = `<div class="alert alert-danger">${errorMessageForUser}</div>`;
                }
            }
            cartModal.show();
        }
    };

    // --- Helper Function: attachModalFormHandlers ---
    function attachModalFormHandlers() {
        // --- Handle Checkout Button ---
        const modalCheckoutButton = cartModalBody.querySelector('#modalCheckoutButton');
        if (modalCheckoutButton) {
            modalCheckoutButton.addEventListener('click', async function(event) {
                event.preventDefault();

                const authToken = localStorage.getItem('authToken');

                if (!authToken) {
                    window.displayMessage('You must be logged in to proceed to checkout.', 'danger');
                    setTimeout(() => window.location.href = '/auth-model', 1500);
                    cartModal.hide();
                    return;
                }

                if (typeof window.fetchAndRenderCheckoutPage === 'function') {
                    cartModal.hide();
                    await window.fetchAndRenderCheckoutPage();
                } else {
                    console.warn("[modal_cart.js] fetchAndRenderCheckoutPage is not defined. Falling back to direct redirect.");

                    try {
                        const response = await fetch('/cart/checkout', {
                            method: 'GET',
                            headers: { 'Authorization': `Bearer ${authToken}` }
                        });

                        if (!response.ok) {
                            throw new Error("Checkout request failed: " + response.status);
                        }

                        const checkoutData = await response.json();
                        localStorage.setItem("checkoutData", JSON.stringify(checkoutData));

                        window.location.href = '/cart/checkout-page';
                    } catch (err) {
                        console.error("[modal_cart.js] Checkout fetch error:", err);
                        window.displayMessage("Failed to start checkout. Please log in again.", "danger");
                        setTimeout(() => window.location.href = '/auth-model', 1500);
                    }
                }
            });
        }

        // --- Update Quantity Forms ---
        const updateForms = cartModalBody.querySelectorAll('.update-quantity-form');
        updateForms.forEach(form => {
            form.addEventListener('submit', async function(event) {
                event.preventDefault();
                const formData = new FormData(form);

                // Add CSRF token to form data before converting to URLSearchParams
                if (csrfToken && csrfHeaderName) {
                    formData.append(csrfHeaderName, csrfToken);
                }

                const authToken = localStorage.getItem('authToken');
                const headers = {};
                if (authToken) {
                    headers['Authorization'] = `Bearer ${authToken}`;
                }
                // No 'Content-Type' header needed here; fetch will set it correctly for URLSearchParams

                // --- KEY CHANGE: Convert FormData to URLSearchParams ---
                const requestBody = new URLSearchParams(formData);

                try {
                    const response = await fetch(form.action, {
                        method: 'POST',
                        headers: headers,
                        body: requestBody // Use URLSearchParams here
                    });

                    let responseData;
                    try {
                        responseData = await response.json();
                    } catch (jsonError) {
                        responseData = { message: await response.text() || `HTTP status ${response.status}` };
                    }

                    if (!response.ok) {
                        if (response.status === 401) {
                            window.displayMessage('Session expired. Please log in again.', 'danger');
                            setTimeout(() => window.location.href = '/auth-model', 1500);
                        } else if (response.status === 403) {
                            window.displayMessage('Access denied. You do not have permission.', 'danger');
                        }
                        throw new Error(responseData.message || `Update failed: HTTP status ${response.status}`);
                    }

                    window.displayMessage(responseData.message || 'Cart updated successfully!', 'success');
                    window.loadCartContentIntoModal();

                } catch (error) {
                    console.error('[modal_cart.js] Error updating cart:', error);
                    window.displayMessage(`Error updating cart: ${error.message}`, 'danger');
                }
            });
        });

        // --- Remove Item Forms ---
        const removeForms = cartModalBody.querySelectorAll('.remove-item-form');
        removeForms.forEach(form => {
            form.addEventListener('submit', async function(event) {
                event.preventDefault();
                const formData = new FormData(form);

                // Add CSRF token to form data before converting to URLSearchParams
                if (csrfToken && csrfHeaderName) {
                    formData.append(csrfHeaderName, csrfToken);
                }

                const authToken = localStorage.getItem('authToken');
                const headers = {};
                if (authToken) {
                    headers['Authorization'] = `Bearer ${authToken}`;
                }
                // No 'Content-Type' header needed here; fetch will set it correctly for URLSearchParams

                // --- KEY CHANGE: Convert FormData to URLSearchParams ---
                const requestBody = new URLSearchParams(formData);

                try {
                    const response = await fetch(form.action, {
                        method: 'POST',
                        headers: headers,
                        body: requestBody // Use URLSearchParams here
                    });

                    let responseData;
                    try {
                        responseData = await response.json();
                    } catch (jsonError) {
                        responseData = { message: await response.text() || `HTTP status ${response.status}` };
                    }

                    if (!response.ok) {
                        if (response.status === 401) {
                            window.displayMessage('Session expired. Please log in again.', 'danger');
                            setTimeout(() => window.location.href = '/auth-model', 1500);
                        } else if (response.status === 403) {
                            window.displayMessage('Access denied. You do not have permission.', 'danger');
                        }
                        throw new Error(responseData.message || `Removal failed: HTTP status ${response.status}`);
                    }

                    window.displayMessage(responseData.message || 'Item removed successfully!', 'success');
                    window.loadCartContentIntoModal();

                } catch (error) {
                    console.error('[modal_cart.js] Error removing item:', error);
                    window.displayMessage(`Error removing item: ${error.message}`, 'danger');
                }
            });
        });
    }
});
