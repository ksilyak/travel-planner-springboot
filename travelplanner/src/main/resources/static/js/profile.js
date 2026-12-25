const token = localStorage.getItem("jwt_token") || localStorage.getItem("token");
const rawUserId = localStorage.getItem("user_id");

if (!token || !rawUserId) {
    window.location.href = "/login";
}

const API_BASE_URL = "";
const CURRENT_USER_ID = Number(rawUserId);

function clearAuthSession() {
    const keysToRemove = [
        "jwt_token",
        "token",
        "user_id",
        "email",
        "username"
    ];
    if (CURRENT_USER_ID) {
        keysToRemove.push(`bio_${CURRENT_USER_ID}`, `avatar_${CURRENT_USER_ID}`);
    }
    keysToRemove.forEach(k => localStorage.removeItem(k));
    sessionStorage.clear();
}

function logoutUser() {
    clearAuthSession();
    window.location.href = "/login";
}

async function authFetch(url, options = {}) {
    const currentToken = localStorage.getItem("jwt_token") || localStorage.getItem("token");
    if (!currentToken) {
        logoutUser();
        return null;
    }

    const headers = {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${currentToken}`,
        ...(options.headers || {})
    };

    const response = await fetch(url, { ...options, headers });

    if (response.status === 401 || response.status === 403) {
        logoutUser();
        return null;
    }

    return response;
}

document.addEventListener("DOMContentLoaded", () => {
    if (!token || !CURRENT_USER_ID) return;
    handleEmailChangeRedirectBanner();
    loadUserProfile();
    loadTripStats();
    loadLocalPreferences();
    setupProfileEvents();
});

function setProfileError(message = "") {
    const errorEl = document.getElementById("profileErrorMsg");
    if (!errorEl) return;
    errorEl.textContent = message;
    errorEl.classList.toggle("hidden", !message);
}

function handleEmailChangeRedirectBanner() {
    const params = new URLSearchParams(window.location.search);
    const status = params.get("emailChanged");
    const message = params.get("message");
    if (!status) return;

    if (status === "success") {
        showSavedToast("Email address updated.");
    } else if (status === "error") {
        setProfileError(message || "Could not confirm email change.");
    }

    params.delete("emailChanged");
    params.delete("message");
    const nextQuery = params.toString();
    const nextUrl = `${window.location.pathname}${nextQuery ? `?${nextQuery}` : ""}`;
    window.history.replaceState({}, "", nextUrl);
}

function setProfileEditMode(isEditing) {
    const usernameInput = document.getElementById("usernameInput");
    const emailInput = document.getElementById("emailInput");
    const bioInput = document.getElementById("bioInput");
    const editBtn = document.getElementById("editProfileBtn");
    const saveBtn = document.getElementById("saveProfileBtn");
    const cancelBtn = document.getElementById("cancelProfileBtn");

    if (usernameInput) usernameInput.disabled = !isEditing;
    if (emailInput) emailInput.disabled = !isEditing;
    if (bioInput) bioInput.disabled = !isEditing;

    if (editBtn) editBtn.classList.toggle("hidden", isEditing);
    if (saveBtn) saveBtn.classList.toggle("hidden", !isEditing);
    if (cancelBtn) cancelBtn.classList.toggle("hidden", !isEditing);

    if (isEditing && usernameInput) {
        usernameInput.focus();
    }
}

function renderProfileDisplay({ username, email, bio, pendingEmail = "" }) {
    const displayUsername = document.getElementById("displayUsername");
    const displayEmail = document.getElementById("displayEmail");
    const displayBio = document.getElementById("displayBio");
    const usernameInput = document.getElementById("usernameInput");
    const emailInput = document.getElementById("emailInput");
    const bioInput = document.getElementById("bioInput");

    if (displayUsername) displayUsername.textContent = username || "Explorer";
    if (displayEmail) {
        displayEmail.textContent = pendingEmail
            ? `${email || ""} (pending: ${pendingEmail})`
            : (email || "");
    }
    if (displayBio) {
        displayBio.textContent = bio || "";
        displayBio.classList.toggle("hidden", !bio);
    }

    if (usernameInput) usernameInput.value = username || "";
    if (emailInput) emailInput.value = email || "";
    if (bioInput) bioInput.value = bio || "";
}

async function loadUserProfile() {
    const savedBio = localStorage.getItem(`bio_${CURRENT_USER_ID}`) || "";

    try {
        const res = await authFetch(`${API_BASE_URL}/users/${CURRENT_USER_ID}`);
        if (!res) return;
        if (!res.ok) throw new Error(`Could not fetch user (status ${res.status})`);

        const user = await res.json();
        const username = user.username || "";
        const email = user.email || "";
        const pendingEmail = user.pendingEmail || "";
        const bio = user.bio || user.travelBio || savedBio;

        renderProfileDisplay({ username, email, bio, pendingEmail });

        if (username) localStorage.setItem("username", username);
        if (email) localStorage.setItem("email", email);
        if (bio) localStorage.setItem(`bio_${CURRENT_USER_ID}`, bio);

        if (user.profilePicture) {
            document.getElementById("avatarPreview").src = user.profilePicture;
            localStorage.setItem(`avatar_${CURRENT_USER_ID}`, user.profilePicture);
        }

        if (user.preferredCurrency) {
            document.getElementById("prefCurrency").value = user.preferredCurrency;
            localStorage.setItem("pref_currency", user.preferredCurrency);
        }
    } catch (err) {
        console.error("loadUserProfile error:", err);
        const cachedUsername = localStorage.getItem("username") || "Explorer";
        const cachedEmail = localStorage.getItem("email") || "";
        renderProfileDisplay({ username: cachedUsername, email: cachedEmail, bio: savedBio });
    }
}

async function loadTripStats() {
    try {
        const res = await authFetch(`${API_BASE_URL}/trips`);
        if (!res || !res.ok) return;

        const allTrips = await res.json();
        const trips = Array.isArray(allTrips)
            ? allTrips.filter(t => {
                const ownerId =
                    t.userId ??
                    t.user_id ??
                    t.ownerId ??
                    t.owner_id ??
                    t.user?.id;
                return ownerId !== undefined && Number(ownerId) === CURRENT_USER_ID;
            })
            : [];

        const today = new Date().toISOString().split("T")[0];

        const upcoming = trips.filter(t => (t.end_date || t.endDate) >= today).length;
        const completed = trips.length - upcoming;

        document.getElementById("statTotalTrips").textContent = trips.length;
        document.getElementById("statUpcomingTrips").textContent = upcoming;
        document.getElementById("statCompletedTrips").textContent = completed;
    } catch (err) {
        console.error("Failed to load trip stats:", err);
    }
}

function loadLocalPreferences() {
    const savedAvatar = localStorage.getItem(`avatar_${CURRENT_USER_ID}`);
    if (savedAvatar) {
        document.getElementById("avatarPreview").src = savedAvatar;
    }

    const savedBio = localStorage.getItem(`bio_${CURRENT_USER_ID}`) || "";
    const bioInput = document.getElementById("bioInput");
    const displayBio = document.getElementById("displayBio");
    if (bioInput) bioInput.value = savedBio;
    if (displayBio) {
        displayBio.textContent = savedBio;
        displayBio.classList.toggle("hidden", !savedBio);
    }

    document.getElementById("prefCurrency").value = localStorage.getItem("pref_currency") || "EUR";
    document.getElementById("prefReminders").checked = localStorage.getItem("pref_reminders") !== "false";
    document.getElementById("prefSharing").checked = localStorage.getItem("pref_sharing") === "true";
}

function showSavedToast(customMessage = "") {
    const toast = document.getElementById("saveStatus");
    if (!toast) return;
    if (customMessage) {
        toast.textContent = customMessage;
    }
    toast.classList.remove("hidden");
    setTimeout(() => toast.classList.add("hidden"), 2500);
}

async function updateUserOnBackend(partialData = {}) {
    const bioInput = document.getElementById("bioInput");
    const payload = {
        id: CURRENT_USER_ID,
        username: document.getElementById("usernameInput").value.trim(),
        email: localStorage.getItem("email") || document.getElementById("emailInput").value.trim(),
        bio: bioInput ? bioInput.value.trim() : "",
        profilePicture: localStorage.getItem(`avatar_${CURRENT_USER_ID}`) || null,
        preferredCurrency: document.getElementById("prefCurrency").value,
        ...partialData
    };

    const res = await authFetch(`${API_BASE_URL}/users/${CURRENT_USER_ID}`, {
        method: "PUT",
        body: JSON.stringify(payload)
    });

    if (!res) return null;
    if (!res.ok) {
        const errorText = await res.text().catch(() => "");
        throw new Error(`Update failed (${res.status}): ${errorText}`);
    }

    return await res.json().catch(() => ({}));
}

async function requestEmailChangeOnBackend(newEmail) {
    const res = await authFetch(`${API_BASE_URL}/users/${CURRENT_USER_ID}/email-change`, {
        method: "POST",
        body: JSON.stringify({ newEmail })
    });

    if (!res) return null;
    if (!res.ok) {
        const errorText = await res.text().catch(() => "");
        throw new Error(`Email change failed (${res.status}): ${errorText}`);
    }

    return true;
}

function setupProfileEvents() {
    setProfileEditMode(false);

    document.querySelectorAll("[data-logout]").forEach(btn => {
        btn.addEventListener("click", logoutUser);
    });

    const editBtn = document.getElementById("editProfileBtn");
    if (editBtn) {
        editBtn.addEventListener("click", () => {
            setProfileError("");
            setProfileEditMode(true);
        });
    }

    const cancelBtn = document.getElementById("cancelProfileBtn");
    if (cancelBtn) {
        cancelBtn.addEventListener("click", () => {
            const currentUsername = localStorage.getItem("username") || "";
            const currentEmail = localStorage.getItem("email") || "";
            const currentBio = localStorage.getItem(`bio_${CURRENT_USER_ID}`) || "";
            renderProfileDisplay({
                username: currentUsername,
                email: currentEmail,
                bio: currentBio
            });
            setProfileError("");
            setProfileEditMode(false);
        });
    }

    const avatarInput = document.getElementById("avatarInput");
    if (avatarInput) {
        avatarInput.addEventListener("change", (e) => {
            const file = e.target.files[0];
            if (!file) return;

            if (file.size > 1024 * 1024) {
                setProfileError("Please choose an image smaller than 1 MB so it saves reliably.");
                avatarInput.value = "";
                return;
            }

            const reader = new FileReader();
            reader.onload = async () => {
                try {
                    setProfileError("");
                    const base64Image = reader.result;
                    const updated = await updateUserOnBackend({ profilePicture: base64Image });
                    const finalAvatar = updated?.profilePicture || base64Image;

                    document.getElementById("avatarPreview").src = finalAvatar;
                    localStorage.setItem(`avatar_${CURRENT_USER_ID}`, finalAvatar);
                    showSavedToast("Saved");
                } catch (err) {
                    console.error("Avatar update failed:", err);
                    setProfileError("Could not save profile picture.");
                }
            };
            reader.readAsDataURL(file);
        });
    }

    const profileForm = document.getElementById("profileForm");
    if (profileForm) {
        const USERNAME_REGEX = /^[\p{L}\p{N} .,!?_\-'@]+$/u;

        profileForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            setProfileError("");

            const username = document.getElementById("usernameInput").value.trim();
            const requestedEmail = document.getElementById("emailInput").value.trim();
            const currentEmail = (localStorage.getItem("email") || "").trim();
            const bio = document.getElementById("bioInput").value.trim();
            const emailChanged = requestedEmail && requestedEmail.toLowerCase() !== currentEmail.toLowerCase();

            if (username.length < 3 || username.length > 40) {
                setProfileError(`Username must be between 3 and 40 characters (current length: ${username.length}).`);
                return;
            }

            if (!USERNAME_REGEX.test(username)) {
                setProfileError(`Username can only contain letters, numbers, spaces, and basic symbols (.,!?_-'@) (length: ${username.length}).`);
                return;
            }

            try {
                const updated = await updateUserOnBackend({
                    username,
                    email: currentEmail,
                    bio
                });
                const finalUsername = updated?.username || username;
                const finalEmail = updated?.email || currentEmail;
                const finalBio = updated?.bio !== undefined ? updated.bio : bio;
                let pendingEmail = updated?.pendingEmail || "";

                if (finalUsername) localStorage.setItem("username", finalUsername);
                if (finalEmail) localStorage.setItem("email", finalEmail);
                localStorage.setItem(`bio_${CURRENT_USER_ID}`, finalBio);

                if (emailChanged) {
                    await requestEmailChangeOnBackend(requestedEmail);
                    pendingEmail = requestedEmail;
                    showSavedToast("Verification link sent to the new email.");
                } else {
                    showSavedToast("Saved");
                }

                renderProfileDisplay({
                    username: finalUsername,
                    email: finalEmail,
                    bio: finalBio,
                    pendingEmail
                });
                setProfileEditMode(false);
            } catch (err) {
                console.error("Profile update failed:", err);
                const msg = String(err?.message || "");
                if (msg.includes("409")) {
                    setProfileError("Username or email is already taken.");
                } else if (msg.includes("400")) {
                    setProfileError("Invalid email address.");
                } else {
                    setProfileError("Could not save profile changes.");
                }
            }
        });
    }

    const prefCurrency = document.getElementById("prefCurrency");
    if (prefCurrency) {
        prefCurrency.addEventListener("change", async (e) => {
            try {
                setProfileError("");
                localStorage.setItem("pref_currency", e.target.value);
                await updateUserOnBackend({ preferredCurrency: e.target.value });
                showSavedToast("Saved");
            } catch (err) {
                console.error("Currency update failed:", err);
                setProfileError("Could not update currency.");
            }
        });
    }

    const prefReminders = document.getElementById("prefReminders");
    if (prefReminders) {
        prefReminders.addEventListener("change", (e) => {
            localStorage.setItem("pref_reminders", String(e.target.checked));
            showSavedToast("Saved");
        });
    }

    const prefSharing = document.getElementById("prefSharing");
    if (prefSharing) {
        prefSharing.addEventListener("change", (e) => {
            localStorage.setItem("pref_sharing", String(e.target.checked));
            showSavedToast("Saved");
        });
    }

    const passwordForm = document.getElementById("passwordForm");
    if (passwordForm) {
        passwordForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            setProfileError("");

            const newPassword = document.getElementById("newPassword").value;
            const confirmPassword = document.getElementById("confirmPassword").value;

            if (newPassword !== confirmPassword) {
                setProfileError("Passwords do not match.");
                return;
            }

            try {
                await updateUserOnBackend({ password: newPassword });
                passwordForm.reset();
                showSavedToast("Saved");
            } catch (err) {
                console.error("Password update failed:", err);
                setProfileError("Could not update password.");
            }
        });
    }
}