(function ($) {
    "use strict";

    // Dropdown on mouse hover
    $(document).ready(function () {
        function toggleNavbarMethod() {
            if ($(window).width() > 992) {
                $('.navbar .dropdown').on('mouseover', function () {
                    $('.dropdown-toggle', this).trigger('click');
                }).on('mouseout', function () {
                    $('.dropdown-toggle', this).trigger('click').blur();
                });
            } else {
                $('.navbar .dropdown').off('mouseover').off('mouseout');
            }
        }
        toggleNavbarMethod();
        $(window).resize(toggleNavbarMethod);
    });


    // Back to top button
    $(window).scroll(function () {
        if ($(this).scrollTop() > 100) {
            $('.back-to-top').fadeIn('slow');
        } else {
            $('.back-to-top').fadeOut('slow');
        }
    });
    $('.back-to-top').click(function () {
        $('html, body').animate({scrollTop: 0}, 1500, 'easeInOutExpo');
        return false;
    });


    // Vendor carousel
    $('.vendor-carousel').owlCarousel({
        loop: true,
        margin: 29,
        nav: false,
        autoplay: true,
        smartSpeed: 1000,
        responsive: {
            0:{
                items:2
            },
            576:{
                items:3
            },
            768:{
                items:4
            },
            992:{
                items:5
            },
            1200:{
                items:6
            }
        }
    });


    // Related carousel
    $('.related-carousel').owlCarousel({
        loop: true,
        margin: 29,
        nav: false,
        autoplay: true,
        smartSpeed: 1000,
        responsive: {
            0:{
                items:1
            },
            576:{
                items:2
            },
            768:{
                items:3
            },
            992:{
                items:4
            }
        }
    });


    // Product Quantity
    $('.quantity button').on('click', function () {
        var button = $(this);
        var oldValue = button.parent().parent().find('input').val();
        if (button.hasClass('btn-plus')) {
            var newVal = parseFloat(oldValue) + 1;
        } else {
            if (oldValue > 0) {
                var newVal = parseFloat(oldValue) - 1;
            } else {
                newVal = 0;
            }
        }
        button.parent().parent().find('input').val(newVal);
    });

  document.addEventListener('DOMContentLoaded', function() {
        // Example: How to load new products when a category is clicked (client-side)
        // You'd need to modify your category links to call this function

        document.querySelectorAll('.navbar-nav.w-100 a[th\\:href^="/products/subcategory/"]').forEach(link => {
            link.addEventListener('click', function(event) {
                event.preventDefault(); // Prevent the default link behavior
                const subcategoryId = this.getAttribute('th:href').split('/').pop(); // Extract ID
                loadProductsBySubcategory(subcategoryId);
            });
        });

        function loadProductsBySubcategory(subcategoryId) {
            const container = document.getElementById('product-list-container');
            // Clear existing content or show a loader
            container.innerHTML = '<div class="text-center my-5">Loading products...</div>';

            fetch(`/products/grid-fragment?subcategoryId=${subcategoryId}`) // Adjust URL as needed
                .then(response => {
                    if (!response.ok) {
                        throw new Error('Network response was not ok');
                    }
                    return response.text(); // Get the HTML as text
                })
                .then(html => {
                    container.innerHTML = html; // Insert the new HTML
                })
                .catch(error => {
                    console.error('Error loading products:', error);
                    container.innerHTML = '<div class="alert alert-danger text-center my-5">Failed to load products. Please try again.</div>';
                });
        }
    });


    document.addEventListener('DOMContentLoaded', function() {
            const quantityInput = document.getElementById('quantity');
            const actionQuantityInput = document.getElementById('actionQuantity');
            const actionForm = document.getElementById('actionForm');
            const buyNowButton = document.getElementById('buyNowButton');

            // Initial sync of quantity
            actionQuantityInput.value = quantityInput.value;

            // Sync quantity whenever the quantity input changes
            quantityInput.addEventListener('input', function() {
                actionQuantityInput.value = this.value;
            });

            // Handle Buy Now button click
            buyNowButton.addEventListener('click', function() {
                // Update the form's action URL for "Buy Now"
                actionForm.action = /*[[@{/checkout/buy-now}]]*/ '/checkout/buy-now';

                // Update the hidden quantity field in case it changed since last input event
                actionQuantityInput.value = quantityInput.value;

                // Submit the form
                actionForm.submit();
            });
        });
    })
