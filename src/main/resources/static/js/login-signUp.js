// script.js (Frontend JavaScript)

document.addEventListener('DOMContentLoaded', () => {

    // --- State Variables ---
    let loginOtpSent = false;
    let currentLoginMobile = '';
    let signupOtpSent = false;
    let currentSignupMobile = '';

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
    const signupFullNameInput = document.getElementById('signupFullName');
    const signupEmailInput = document.getElementById('signupEmail');
    const signupAddressInput = document.getElementById('signupAddress');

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
        if (signupFullNameInput) signupFullNameInput.value = '';
        if (signupEmailInput) signupEmailInput.value = '';
        if (signupAddressInput) signupAddressInput.value = '';

        if (signupOtpInput) signupOtpInput.value = '';
        if (signupOtpField) signupOtpField.style.display = 'none';
        if (signupResendOtpButton) signupResendOtpButton.style.display = 'none';
        if (signupSubmitButton) signupSubmitButton.value = 'Sign up';

        if (signupIdentifierInput) signupIdentifierInput.readOnly = false;
        if (signupUsernameInput) signupUsernameInput.readOnly = false;
        if (signupFullNameInput) signupFullNameInput.readOnly = false;
        if (signupEmailInput) signupEmailInput.readOnly = false;
        if (signupAddressInput) signupAddressInput.readOnly = false;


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
                    welcomeUsernameSpan.textContent = user.username || user.mobile || 'Guest';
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
        if (loginForm && !loginForm.dataset.listenerAdded) {
        loginForm.dataset.listenerAdded = 'true';

            loginForm.addEventListener('submit', async (event) => {
                event.preventDefault();
                window.clearMessages();

                const mobile = loginIdentifierInput.value.trim();
                if (!mobile) return window.displayMessage('Please enter your mobile number.', 'warning');

                if (!loginOtpSent) {
                    currentLoginMobile = mobile;
                    try {
                        window.displayMessage('Sending OTP...', 'info');
                        const response = await fetch(`/api/auth/login/send-otp`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                                    mobile
                            })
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
                                        mobile: currentLoginMobile,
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
                       body: JSON.stringify({ mobile: currentLoginMobile, type: 'login' })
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

    // --- Signup Logic ---
    if (signupForm  && !signupForm.dataset.listenerAdded) {
     signupForm.dataset.listenerAdded = 'true';

        signupForm.addEventListener('submit', async (event) => {

            event.preventDefault();
            window.clearMessages();

            const mobile = signupIdentifierInput.value.trim();

            if (!mobile) return window.displayMessage('Please enter your mobile number.', 'warning');
            if (!signupUsernameInput.value.trim()) return window.displayMessage('Username required.', 'warning');
            if (!signupFullNameInput.value.trim()) return window.displayMessage('Full name required.', 'warning');
            if (!signupEmailInput.value.trim()) return window.displayMessage('Email required.', 'warning');

            if (!signupOtpSent) {
                currentSignupMobile = mobile;
                signupSubmitButton.disabled = true;
                try {
                    window.displayMessage('Sending OTP...', 'info');
                    const response = await fetch(`/api/auth/signup/send-otp`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            mobile,
                            username: signupUsernameInput.value.trim(),
                            fullName: signupFullNameInput.value.trim(),
                            email: signupEmailInput.value.trim(),
                            address: signupAddressInput.value.trim()

                        })
                    });

                    const data = await response.json();

                    if (response.ok) {
                        window.displayMessage(data.message || 'OTP sent.', 'success');
                        signupOtpSent = true;
                        signupOtpField.style.display = 'block';
                        signupResendOtpButton.style.display = 'inline-block';
                        signupSubmitButton.value = 'Verify OTP & Sign Up';
                        signupIdentifierInput.readOnly = true;
                        signupUsernameInput.readOnly = true;
                        signupFullNameInput.readOnly = true;
                        signupEmailInput.readOnly = true;
                        signupAddressInput.readOnly = true;

                    } else {
                    console.log("Validation error response:", data);
                    if (typeof data === 'object' && !Array.isArray(data)) {
                        Object.keys(data).forEach(field => {
                            const errorElement = document.getElementById(`${field}-error`);
                            if (errorElement) {
                                errorElement.innerText = data[field];
                                errorElement.style.display = "block";
                            }
                        });
                    }
                        window.displayMessage(data.message || 'Failed to send OTP.', 'danger');
                    }
                } catch (err) {
                    console.error('Error sending signup OTP:', err);
                    window.displayMessage('An error occurred. Please try again.', 'danger');
                }finally{
                 signupSubmitButton.disabled = false;
                 }
            } else {
                const otp = signupOtpInput.value.trim();
                if (!otp) return window.displayMessage('Please enter the OTP.', 'warning');

                try {
                    window.displayMessage('Verifying OTP...', 'info');
                    const response = await fetch(`/api/auth/signup/verify-otp`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' , },
                        body: JSON.stringify({
                            mobile: currentSignupMobile,
                            otp: otp
                        })
                    });

                    const data = await response.json();

                    if (response.ok) {
                        window.displayMessage(data.message || 'Registration successful! Please login.', 'success');


                        // Redirect to login form
                        setTimeout(() => {
                            showLoginForm();
                        }, 150);
                    } else {
                        window.displayMessage(data.message || 'OTP verification failed.', 'danger');
                    }
                } catch (err) {
                    console.error('Error verifying signup OTP:', err);
                    window.displayMessage('Verification failed. Try again.', 'danger');
                }
            }
        });
    }

    if (signupResendOtpButton) {
        signupResendOtpButton.addEventListener('click', async () => {
            window.clearMessages();
            if (!currentSignupMobile) return window.displayMessage('Enter mobile first.', 'warning');


            try {
                window.displayMessage('Resending OTP...', 'info');
                const response = await fetch(`/api/auth/resend-otp`, { // Assuming you have a resend-otp endpoint
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        mobile: currentSignupMobile,
                        type: 'signup' // Indicate it's for signup
                    })
                });
                const data = await response.json();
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
