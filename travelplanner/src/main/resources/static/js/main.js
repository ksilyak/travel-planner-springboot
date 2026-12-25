// Wire up main nav/CTA routes and redirect guests to login
document.addEventListener("DOMContentLoaded", () => {
    const token = localStorage.getItem("jwt_token") || localStorage.getItem("token");

    const profileBtn = document.querySelector('a[title="Profile"]');
    const tripsBtn = document.querySelector('a[title="My Trips"]');
    const planTripBtn = document.querySelector(".oval-btn");

    // Keep hrefs aligned with PageController routes
    if (profileBtn) profileBtn.href = "/profile";
    if (tripsBtn) tripsBtn.href = "/mytrips";
    if (planTripBtn) planTripBtn.href = "/newtrip";

    // Block navigation to private pages if there's no token stored
    [profileBtn, tripsBtn, planTripBtn].forEach((link) => {
        if (!link) return;
        link.addEventListener("click", (e) => {
            if (!token) {
                e.preventDefault();
                window.location.href = "/login";
            }
        });
    });

    // Swap CTA label for logged-out visitors
    if (planTripBtn && !token) {
        planTripBtn.textContent = "Log in to plan your trip";
    }
});