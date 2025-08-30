// ====================================================================
// DOMContentLoaded Listener - Main execution block for page load
// ====================================================================
document.addEventListener('DOMContentLoaded', () => {

    // --- State Variables ---
    let loginOtpSent = false;
    let currentLoginMobile = '';
    let signupOtpSent = false;

    // --- DOM Elements ---
    const loginForm = document.getElementById('login-form');
    const signupForm = document.getElementById('signup-form');

    const loginIdentifierInput = document.getElementById('loginIdentifier');
    const loginOtpField = document.getElementById('loginOtpField');
    const loginOtpInput = document.getElementById('loginOtp');
    const loginSubmitButton = document.getElementById('loginSubmit');
    const loginResendOtpButton = document.getElementById('loginResendOtp');

    const signupIdentifierInput = document.getElementById('signupIdentifier');
    const signupUsernameInput = document.getElementById('signupUsername');
    const signupNameInput = document.getElementById('signupName');
    const signupEmailInput = document.getElementById('signupEmail');
    const signupAddressInput = document.getElementById('signupAddress');
    const signupCityInput = document.getElementById('signupCity');
    const signupZipCodeInput = document.getElementById('signupZipCode');

    const signupOtpField = document.getElementById('signupOtpField');
    const signupOtpInput = document.getElementById('signupOtp');
    const signupSubmitButton = document.getElementById('signupSubmit');
    const signupResendOtpButton = document.getElementById('signupResendOtp');

    // --- Auth UI (header fragment) ---
    const authButtonsDiv = document.getElementById('auth-buttons');
    const userInfoDiv = document.getElementById('user-info');
    const welcomeUsernameSpan = document.getElementById('welcome-username');
    const logoutButton = document.getElementById('logout-button');

    const dynamicContentArea = document.getElementById('dynamic-content-area');

    // --- Toggle between Login/Signup Forms ---
    const signupButtonInternal = document.getElementById('signup-button');
    const loginButtonInternal = document.getElementById('login-button');
    const userOptionsForms = document.getElementById('user_options-forms');

    function showLoginForm() {
        if (userOptionsForms) {
            userOptionsForms.classList.remove('bounceLeft');
            userOptionsForms.classList.add('bounceRight');
        }
        window.clearMessages();
        resetLoginForm();
        resetSignupForm();
    }

    function showSignupForm() {
        if (userOptionsForms) {
            userOptionsForms.classList.remove('bounceRight');
            userOptionsForms.classList.add('bounceLeft');
        }
        window.clearMessages();
        resetLoginForm();
        resetSignupForm();
    }

    if (signupButtonInternal) signupButtonInternal.addEventListener('click', showSignupForm);
    if (loginButtonInternal) loginButtonInternal.addEventListener('click', showLoginForm);

    // --- Initial form display based on URL ---
    const urlParams = new URLSearchParams(window.location.search);
    const formParam = urlParams.get('form');
    if (formParam === 'signup') showSignupForm(); else showLoginForm();

    // --- Reset helpers ---
    function resetLoginForm() {
        if (loginIdentifierInput) loginIdentifierInput.value = '';
        if (loginOtpInput) loginOtpInput.value = '';
        if (loginOtpField) loginOtpField.style.display = 'none';
        if (loginResendOtpButton) loginResendOtpButton.style.display = 'none';
        if (loginSubmitButton) loginSubmitButton.value = 'Send OTP';
        if (loginIdentifierInput) loginIdentifierInput.readOnly = false;
        loginOtpSent = false;
    }

    function resetSignupForm() {
        if (signupIdentifierInput) signupIdentifierInput.value = '';
        if (signupUsernameInput) signupUsernameInput.value = '';
        if (signupNameInput) signupNameInput.value = '';
        if (signupEmailInput) signupEmailInput.value = '';
        if (signupAddressInput) signupAddressInput.value = '';
        if (signupCityInput) signupCityInput.value = '';
        if (signupZipCodeInput) signupZipCodeInput.value = '';

        if (signupOtpInput) signupOtpInput.value = '';
        if (signupOtpField) signupOtpField.style.display = 'none';
        if (signupResendOtpButton) signupResendOtpButton.style.display = 'none';
        if (signupSubmitButton) signupSubmitButton.value = 'Sign up';

        if (signupIdentifierInput) signupIdentifierInput.readOnly = false;
        if (signupUsernameInput) signupUsernameInput.readOnly = false;
        if (signupNameInput) signupNameInput.readOnly = false;
        if (signupEmailInput) signupEmailInput.readOnly = false;
        if (signupAddressInput) signupAddressInput.readOnly = false;
        if (signupCityInput) signupCityInput.readOnly = false;
        if (signupZipCodeInput) signupZipCodeInput.readOnly = false;

        signupOtpSent = false;
    }

    // --- Redirect to Checkout ---
    async function redirectToTarget(apiRedirectUrl) {
        const targetUrl = apiRedirectUrl || '/cart/checkout-page';

        // Hide login form and show content (if needed)
        if (userOptionsForms) userOptionsForms.style.display = 'none';
        if (dynamicContentArea) dynamicContentArea.style.display = 'block';

        const authToken = localStorage.getItem('authToken');
        if (!authToken) {
            window.displayMessage('Authentication token missing. Please log in again.', 'danger');
            setTimeout(() => window.location.href = '/auth-model', 1500);
            return;
        }

        // Just redirect — do NOT call fetchAndRenderCheckoutPage here
//        window.location.href = targetUrl;
    }

    // --- Update Header UI ---
    function updateAuthUI() {
        const authToken = localStorage.getItem('authToken');
        const currentUser = localStorage.getItem('currentUser');

        if (authToken) {
            if (authButtonsDiv) authButtonsDiv.style.display = '';
            if (userInfoDiv) userInfoDiv.style.display = 'block';

            if (currentUser) {
                try {
                    const user = JSON.parse(currentUser);
                    welcomeUsernameSpan.textContent = user.username || user.mobileNumber || 'Guest';
                } catch {
                    welcomeUsernameSpan.textContent = 'User';
                }
            }
        } else {
            if (authButtonsDiv) authButtonsDiv.style.display = 'block';
            if (userInfoDiv) userInfoDiv.style.display = 'none';
        }
    }

    if (logoutButton) {
        logoutButton.addEventListener('click', () => {
            localStorage.clear();
            updateAuthUI();
            window.location.href = '/';
        });
    }

    // --- Login Logic ---
    if (loginForm) {
        loginForm.addEventListener('submit', async (event) => {
            event.preventDefault();
            window.clearMessages();

            const mobileNumber = loginIdentifierInput.value.trim();
            if (!mobileNumber) return window.displayMessage('Please enter your mobile number.', 'warning');

            if (!loginOtpSent) {
                currentLoginMobile = mobileNumber;
                try {
                    window.displayMessage('Sending OTP...', 'info');
                    const response = await fetch(`/api/auth/login/send-otp`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ mobileNumber })
                    });

                  let data = {};
                      try {
                          const text = await response.text();
                          data = text ? JSON.parse(text) : {};
                      } catch (jsonErr) {
                          console.error('Failed to parse JSON:', jsonErr);
                          window.displayMessage('Unexpected response from server.', 'danger');
                          return;
                      }


                    if (response.ok) {
                        window.displayMessage(data.message || 'OTP sent.', 'success');
                        loginOtpSent = true;
                        loginOtpField.style.display = 'block';
                        loginResendOtpButton.style.display = 'inline-block';
                        loginSubmitButton.value = 'Verify OTP & Login';
                        loginIdentifierInput.readOnly = true;
                    } else {
                        window.displayMessage(data.message || 'Failed to send OTP.', 'danger');
                    }
                } catch (err) {
                    console.error('Error sending login OTP:', err);
                    window.displayMessage('An error occurred. Please try again.', 'danger');
                }
            } else {
                const otp = loginOtpInput.value.trim();
                if (!otp) return window.displayMessage('Please enter the OTP.', 'warning');

                try {
                    window.displayMessage('Verifying OTP...', 'info');

                     if (!currentLoginMobile || !otp) {
                            return window.displayMessage('Mobile number or OTP missing.', 'warning');
                        }

                    const response = await fetch(`/api/auth/login/verify-otp`, {
                        method: 'POST',
                         headers: {
                                    'Content-Type': 'application/json',

                                },
                                body: JSON.stringify({
                                    mobileNumber: currentLoginMobile,
                                    otp: otp
                                })
                    });

                        // Parse JSON safely
                        let data = {};
                            try {
                                const text = await response.text();
                                data = text ? JSON.parse(text) : {};
                            } catch (jsonErr) {
                                console.error('Failed to parse JSON:', jsonErr);
                                window.displayMessage('Unexpected response from server.', 'danger');
                                return;
                            }


                   if (response.ok && data.authToken) {
                       // Save token in localStorage
                       localStorage.setItem("authToken", data.authToken);

                       if (data.user) localStorage.setItem("currentUser", JSON.stringify(data.user));

                     window.displayMessage(data.message || 'Login successful!', 'success');

                         updateAuthUI();

                      setTimeout(() => {
                              window.location.href = "/cart/checkout-page";
                          }, 150);
                   } else {
                    console.error("Login successful but no token received.");
                       window.displayMessage(data.message || 'OTP verification failed.', 'danger');
                   }

                } catch (err) {
                    console.error('Error verifying OTP:', err);
                    window.displayMessage('Verification failed. Try again.', 'danger');
                }
            }
        });
    }

    if (loginResendOtpButton) {
        loginResendOtpButton.addEventListener('click', async () => {
            window.clearMessages();
            if (!currentLoginMobile) return window.displayMessage('Enter mobile first.', 'warning');

            try {
                window.displayMessage('Resending OTP...', 'info');
                const response = await fetch(`/api/auth/resend-otp`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ mobileNumber: currentLoginMobile, type: 'login' })
                });
                let data = {};
                    try {
                        const text = await response.text();
                        data = text ? JSON.parse(text) : {};
                    } catch (jsonErr) {
                        console.error('Failed to parse JSON:', jsonErr);
                        window.displayMessage('Unexpected response from server.', 'danger');
                        return;
                    }


                if (response.ok) window.displayMessage(data.message || 'OTP resent!', 'success');
                else window.displayMessage(data.message || 'Failed to resend OTP.', 'danger');
            } catch (err) {
                console.error('Error resending OTP:', err);
                window.displayMessage('An error occurred.', 'danger');
            }
        });
    }

    // --- Initial setup ---
    resetLoginForm();
    resetSignupForm();
    updateAuthUI();

    // --- Direct checkout access ---
    if (window.location.pathname === '/cart/checkout-page') {
        redirectToTarget('/cart/checkout-page');
    }
});
