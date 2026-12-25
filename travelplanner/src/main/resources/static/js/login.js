// Handle login form submission and save auth data to localStorage
document.addEventListener("DOMContentLoaded", () => {
    const loginForm = document.querySelector(".login form");
    if (!loginForm) return;

    loginForm.addEventListener("submit", async (e) => {
        e.preventDefault();

        const usernameInput = loginForm.querySelector('input[name="username"]');
        const passwordInput = loginForm.querySelector('input[name="password"]');
        const submitBtn = loginForm.querySelector(".login-btn");

        const username = usernameInput.value.trim();
        const password = passwordInput.value;

        if (!username || !password) {
            showLoginError(loginForm, "Please enter both username and password.");
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Logging in...";

        try {
            const response = await fetch("/api/v1/auth/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    username: username,
                    password: password
                })
            });

            if (!response.ok) {
                throw new Error("Invalid username or password");
            }

            const data = await response.json();

            // Backend sometimes returns the token under a different key
            const token = data.accessToken || data.token || data.jwt;
            if (!token) {
                throw new Error("Token missing in login response");
            }

            localStorage.setItem("jwt_token", token);
            localStorage.setItem("username", username);

            const userId = data.userId || data.id;
            if (userId) {
                localStorage.setItem("user_id", String(userId));
            }

            if (data.email) {
                localStorage.setItem("email", data.email);
            }

            // First login goes to the landing page, later ones straight to trips
            const hasSeenMain = localStorage.getItem("has_visited_main") === "true";
            if (!hasSeenMain) {
                localStorage.setItem("has_visited_main", "true");
                window.location.href = "/";
            } else {
                window.location.href = "/mytrips";
            }
        } catch (error) {
            console.error("Login error:", error);
            showLoginError(loginForm, "Invalid username or password. Please try again.");
            submitBtn.disabled = false;
            submitBtn.textContent = "Log in";
        }
    });
});

// Reuse an existing error paragraph or insert one right above the submit button
function showLoginError(form, message) {
    let errorBox = form.querySelector(".login-error-msg");
    if (!errorBox) {
        errorBox = document.createElement("p");
        errorBox.className = "login-error-msg";
        errorBox.style.color = "#dc2626";
        errorBox.style.fontSize = "0.85rem";
        errorBox.style.marginBottom = "1rem";
        errorBox.style.textAlign = "center";
        form.insertBefore(errorBox, form.querySelector(".login-btn"));
    }
    errorBox.textContent = message;
}