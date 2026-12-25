// Wire up registration and verification-resend flows on the signup page
document.addEventListener("DOMContentLoaded", () => {
    const signupForm = document.querySelector(".login form");
    if (!signupForm) return;

    const USERNAME_REGEX = /^[\p{L}\p{N} .,!?_\-'@]+$/u;
    let lastRegisteredEmail = "";

    const resendBox = document.getElementById("resendVerificationBox");
    const resendBtn = document.getElementById("resendVerificationBtn");

    // Let users re-trigger the verification email if it didn't land the first time
    if (resendBtn) {
        resendBtn.addEventListener("click", async () => {
            const emailInput = signupForm.querySelector('input[name="email"]');
            const email = (emailInput?.value || lastRegisteredEmail || "").trim();

            if (!email) {
                showFormMessage(signupForm, "Enter your email address first.", true);
                return;
            }

            resendBtn.disabled = true;
            const originalText = resendBtn.textContent;
            resendBtn.textContent = "Sending...";

            try {
                const res = await fetch("/api/v1/auth/resend-verification", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ email })
                });

                if (!res.ok) {
                    const errText = await res.text();
                    throw new Error(errText || "Could not resend verification email.");
                }

                showFormMessage(signupForm, "Verification email sent again. Check your inbox and spam.", false);
            } catch (err) {
                showFormMessage(signupForm, err.message || "Could not resend verification email.", true);
            } finally {
                resendBtn.disabled = false;
                resendBtn.textContent = originalText;
            }
        });
    }

    // Validate fields client-side, then register and surface backend error details
    signupForm.addEventListener("submit", async (e) => {
        e.preventDefault();

        const username = signupForm.querySelector('input[name="username"]').value.trim();
        const email = signupForm.querySelector('input[name="email"]').value.trim();
        const password = signupForm.querySelector('input[name="password"]').value;
        const submitBtn = signupForm.querySelector(".login-btn");

        if (!username || !email || !password) {
            showFormMessage(signupForm, "Please fill in username, email, and password.", true);
            return;
        }

        if (username.length < 3 || username.length > 40) {
            showFormMessage(signupForm, "Username must be between 3 and 40 characters.", true);
            return;
        }

        if (!USERNAME_REGEX.test(username)) {
            showFormMessage(
                signupForm,
                "Username can only contain letters, numbers, spaces, and basic symbols (.,!?_-'@).",
                true
            );
            return;
        }

        if (password.length < 6) {
            showFormMessage(signupForm, "Password must be at least 6 characters long.", true);
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Creating account...";

        try {
            const response = await fetch("/api/v1/auth/register", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    username: username,
                    email: email,
                    password: password
                })
            });

            if (!response.ok) {
                const errText = await response.text();
                let message = "Registration failed (username or email may already exist).";

                if (response.status === 409) {
                    message = "Username or email is already taken.";
                }

                // Prefer a real backend message over generic Problem Details text
                try {
                    const parsed = JSON.parse(errText);
                    const backendMsg = parsed.detail || parsed.message;
                    if (backendMsg && backendMsg !== "Conflict") {
                        message = backendMsg;
                    }
                } catch {
                    if (errText && errText.trim() && errText.trim().toLowerCase() !== "conflict") {
                        message = errText.trim();
                    }
                }

                throw new Error(message);
            }

            lastRegisteredEmail = email;
            showFormMessage(
                signupForm,
                "Account created! Check your email (and spam folder) to verify your account before logging in.",
                false
            );
            if (resendBox) {
                resendBox.classList.remove("hidden");
            }
            submitBtn.textContent = "Email Sent";
        } catch (error) {
            console.error("Registration error:", error);
            showFormMessage(signupForm, error.message || "Could not create account.", true);
            submitBtn.disabled = false;
            submitBtn.textContent = "Register";
        }
    });
});

// Insert or reuse a single feedback line right above the submit button
function showFormMessage(form, message, isError) {
    let msgBox = form.querySelector(".auth-feedback-msg");
    if (!msgBox) {
        msgBox = document.createElement("p");
        msgBox.className = "auth-feedback-msg";
        msgBox.style.fontSize = "0.85rem";
        msgBox.style.marginBottom = "1rem";
        msgBox.style.textAlign = "center";
        form.insertBefore(msgBox, form.querySelector(".login-btn"));
    }
    msgBox.style.color = isError ? "#dc2626" : "#15803d";
    msgBox.textContent = message;
}