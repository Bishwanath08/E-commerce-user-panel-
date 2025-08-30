// src/main/resources/static/js/utils.js

// Function to display messages in the authMessagesDiv (or a general message div)
// Assumes an element with id 'auth-messages' exists in your HTML
function displayMessage(message, type = 'info') {
    const authMessagesDiv = document.getElementById('auth-messages');
    if (authMessagesDiv) {
        authMessagesDiv.innerHTML = `<div class="alert alert-${type}" role="alert">${message}</div>`;
    } else {
        console.warn("authMessagesDiv not found, message not displayed:", message);
    }
}

function clearMessages() {
    const authMessagesDiv = document.getElementById('auth-messages');
    if (authMessagesDiv) {
        authMessagesDiv.innerHTML = '';
    }
}

// You can add other utility functions here that are used across multiple JS files.
function authFetch(url, options = {}) {
    const token = localStorage.getItem('authToken');
    return fetch(url, {
        ...options,
        headers: {
            ...(options.headers || {}),
            'Authorization': `Bearer ${token}`,
            'Content-Type': 'application/json'
        }
    });
 }