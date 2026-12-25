// Route guard is handled inside authFetch so expired tokens also redirect cleanly
//const token = localStorage.getItem("jwt_token");
//if (!token) {
  //  window.location.href = "/login";
//}

const API_BASE_URL = "";

let allTrips = [];
let currentFilter = "all";
let selectedCoverTripId = null;

// Fallback stock covers when a trip has no custom photo
const DEFAULT_COVERS = [
    "https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=800&q=80",
    "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=800&q=80",
    "https://images.unsplash.com/photo-1543429258-c5ca3e0c2e93?auto=format&fit=crop&w=800&q=80",
    "https://images.unsplash.com/photo-1585208798174-6cedd86e019a?auto=format&fit=crop&w=800&q=80",
    "https://images.unsplash.com/photo-1501785888041-af3ef285b470?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://plus.unsplash.com/premium_photo-1673697239981-389164b7b87f?q=80&w=1144&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1469854523086-cc02fe5d8800?q=80&w=1121&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1506012787146-f92b2d7d6d96?q=80&w=1169&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://plus.unsplash.com/premium_photo-1677002240252-af3f88114efc?q=80&w=1125&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1612278675615-7b093b07772d?q=80&w=1169&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1517760444937-f6397edcbbcd?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1505832018823-50331d70d237?q=80&w=1208&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1707344088547-3cf7cea5ca49?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1498307833015-e7b400441eb8?q=80&w=1228&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1789758489945-cc32844a0382?q=80&w=1400&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDE%3D",
    "https://images.unsplash.com/photo-1499678329028-101435549a4e?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1433838552652-f9a46b332c40?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://plus.unsplash.com/premium_photo-1700828284504-02bd8d5fb2d4?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://images.unsplash.com/photo-1433838552652-f9a46b332c40?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D",
    "https://plus.unsplash.com/premium_photo-1700483717331-6da3888bc3db?q=80&w=1170&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=NHwxMjA3fDA%3D"
];

// Wrapper around fetch that attaches JWT and kicks expired sessions back to /login
async function authFetch(url, options = {}) {
    const currentToken = localStorage.getItem("jwt_token");
    if (!currentToken) {
        window.location.href = "/login";
        return null;
    }

    const headers = {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${currentToken}`,
        ...(options.headers || {})
    };

    const response = await fetch(url, { ...options, headers });

    if (response.status === 401 || response.status === 403) {
        localStorage.removeItem("jwt_token");
        localStorage.removeItem("user_id");
        window.location.href = "/login";
        return null;
    }

    return response;
}

document.addEventListener("DOMContentLoaded", () => {
    fetchTrips();
    setupEventListeners();
});

// Load trips for the current user and re-render the grid
async function fetchTrips() {
    try {
        const userId = localStorage.getItem("user_id");
        const url = userId ? `${API_BASE_URL}/trips?userId=${userId}` : `${API_BASE_URL}/trips`;
        const response = await authFetch(url);
        if (!response) return;
        if (!response.ok) throw new Error("Failed to load trips");

        allTrips = await response.json();
        renderTrips();
    } catch (error) {
        console.error("Error fetching trips:", error);
        allTrips = [];
        renderTrips();
    }
}

// Strip accents and casing so search works with Polish diacritics too
function normalizeText(value) {
    return String(value || "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase()
        .trim();
}

function getTripTitle(trip) {
    return trip?.name ?? trip?.title ?? "";
}

// Filter by search query and past/upcoming tab, then rebuild card HTML
function renderTrips() {
    const grid = document.getElementById("tripsGrid");
    const emptyState = document.getElementById("emptyState");
    const searchInput = document.getElementById("searchInput");
    const searchQuery = normalizeText(searchInput ? searchInput.value : "");
    const today = new Date().toISOString().split("T")[0];

    if (allTrips.length === 0) {
        grid.classList.add("hidden");
        emptyState.classList.remove("hidden");
        return;
    }

    emptyState.classList.add("hidden");
    grid.classList.remove("hidden");

    const filtered = allTrips.filter(trip => {
        const title = normalizeText(getTripTitle(trip));
        const desc = normalizeText(trip?.description || "");
        const matchesSearch = !searchQuery || title.includes(searchQuery) || desc.includes(searchQuery);

        const endDate = trip.end_date || trip.endDate;
        const isPast = endDate && endDate < today;

        if (currentFilter === "upcoming") return matchesSearch && !isPast;
        if (currentFilter === "past") return matchesSearch && isPast;
        return matchesSearch;
    });

    if (filtered.length === 0) {
        grid.innerHTML = `<p class="helper-text" style="grid-column: 1 / -1; text-align: center; padding: 2rem;">No trips match your search.</p>`;
        return;
    }

    grid.innerHTML = filtered.map((trip, index) => {
        const startDate = trip.start_date || trip.startDate;
        const endDate = trip.end_date || trip.endDate;
        const isPast = endDate && endDate < today;
        const fallbackImg = DEFAULT_COVERS[index % DEFAULT_COVERS.length];
        const coverImg = trip.profilePicture || fallbackImg;
        const title = getTripTitle(trip) || "Untitled Trip";

        return `
            <article class="trip-card" data-id="${trip.id}">
                <div class="card-cover">
                    <img src="${coverImg}" alt="${title}" onerror="this.onerror=null; this.src='${fallbackImg}';">
                    <span class="status-badge ${isPast ? 'past' : ''}">
                        ${isPast ? 'Past' : 'Upcoming'}
                    </span>
                    <button type="button" class="cover-edit-btn" onclick="openCoverPicker(${trip.id})" title="Change trip photo" aria-label="Change trip photo">
                        📷
                    </button>
                </div>
                <div class="card-body">
                    <h3 class="card-title">${title}</h3>
                    <div class="card-dest">${trip.description || "No description"}</div>
                    <div class="card-dates">${formatDateRange(startDate, endDate)}</div>
                    <div class="card-tags">
                        <span class="tag-pill">Sightseeings</span>
                        <span class="tag-pill">Transport</span>
                    </div>
                    <div class="card-footer">
                        <a href="/trips/${trip.id}/view" class="btn-itinerary">Open Itinerary</a>
                        <button class="icon-btn edit" onclick="openEditModal(${trip.id})" title="Edit Trip">
                            ✎
                        </button>
                        <button class="icon-btn delete" onclick="deleteTrip(${trip.id})" title="Delete Trip">
                            🗑
                        </button>
                    </div>
                </div>
            </article>
        `;
    }).join("");
}

// Trigger the hidden file input for a specific trip card
function openCoverPicker(tripId) {
    selectedCoverTripId = tripId;
    const input = document.getElementById("tripCoverInput");
    if (input) {
        input.value = "";
        input.click();
    }
}

// Read a small image as base64 and persist it via PUT /trips/{id}
async function handleCoverFileChange(e) {
    const file = e.target.files[0];
    if (!file || !selectedCoverTripId) return;

    if (file.size > 1024 * 1024) {
        alert("Please choose an image smaller than 1 MB so it saves reliably.");
        e.target.value = "";
        return;
    }

    const trip = allTrips.find(t => t.id === selectedCoverTripId);
    if (!trip) return;

    const reader = new FileReader();
    reader.onload = async () => {
        try {
            const base64Image = reader.result;
            const payload = {
                id: trip.id,
                name: trip.name || "",
                description: trip.description || "",
                start_date: trip.start_date || trip.startDate || null,
                end_date: trip.end_date || trip.endDate || null,
                profilePicture: base64Image,
                user: { id: Number(localStorage.getItem("user_id")) || trip.user?.id || 1 }
            };

            const res = await authFetch(`${API_BASE_URL}/trips/${trip.id}`, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            if (!res) return;
            if (!res.ok) throw new Error(`Failed to update trip photo (${res.status})`);

            const updated = await res.json().catch(() => ({}));
            trip.profilePicture = updated?.profilePicture || base64Image;
            renderTrips();
        } catch (err) {
            console.error("Trip cover update failed:", err);
            alert("Could not save trip photo.");
        } finally {
            selectedCoverTripId = null;
            e.target.value = "";
        }
    };
    reader.readAsDataURL(file);
}

// Create a new trip or update an existing one from the modal form
async function handleFormSubmit(e) {
    e.preventDefault();

    const id = document.getElementById("tripId").value;
    const existingTrip = id ? allTrips.find(t => String(t.id) === String(id)) : null;

    const payload = {
        name: document.getElementById("tripName").value,
        description: document.getElementById("tripDestination").value,
        start_date: document.getElementById("startDate").value,
        end_date: document.getElementById("endDate").value,
        profilePicture: existingTrip?.profilePicture || null,
        user: { id: Number(localStorage.getItem("user_id")) || 1 }
    };

    const isEdit = Boolean(id);
    const url = isEdit ? `${API_BASE_URL}/trips/${id}` : `${API_BASE_URL}/trips`;
    const method = isEdit ? "PUT" : "POST";

    try {
        const response = await authFetch(url, {
            method,
            body: JSON.stringify(payload)
        });
        if (!response) return;
        if (!response.ok) throw new Error("Failed to save trip");

        closeModal();
        await fetchTrips();
    } catch (error) {
        console.error("Error saving trip:", error);
        alert("Could not save the trip.");
    }
}

// Delete a trip on the backend and drop it from local state
async function deleteTrip(id) {
    if (!confirm("Are you sure you want to delete this trip?")) return;

    try {
        const response = await authFetch(`${API_BASE_URL}/trips/${id}`, {
            method: "DELETE"
        });
        if (!response) return;

        if (response.status === 204 || response.ok) {
            allTrips = allTrips.filter(t => t.id !== id);
            renderTrips();
        }
    } catch (error) {
        console.error("Error deleting trip:", error);
    }
}

// Open the modal in create mode, optionally prefilled from an idea card
function openCreateModal(prefill = null) {
    document.getElementById("tripForm").reset();
    document.getElementById("tripId").value = "";
    document.getElementById("modalSubtitle").textContent = "NEW ADVENTURE";
    document.getElementById("modalTitle").textContent = "Plan your next trip";
    document.getElementById("saveTripBtn").textContent = "Create Trip";

    if (prefill) {
        document.getElementById("tripName").value = prefill.title;
        document.getElementById("tripDestination").value = prefill.dest;
        if (document.getElementById("tripBudget")) {
            document.getElementById("tripBudget").value = prefill.budget;
        }

        const start = new Date();
        start.setDate(start.getDate() + 14);
        const end = new Date(start);
        end.setDate(start.getDate() + Number(prefill.days));

        document.getElementById("startDate").value = start.toISOString().split("T")[0];
        document.getElementById("endDate").value = end.toISOString().split("T")[0];
    }

    document.getElementById("tripModal").classList.remove("hidden");
}

// Populate the modal with an existing trip's values for editing
function openEditModal(id) {
    const trip = allTrips.find(t => t.id === id);
    if (!trip) return;

    document.getElementById("tripId").value = trip.id;
    document.getElementById("tripName").value = getTripTitle(trip);
    document.getElementById("tripDestination").value = trip.description || "";
    document.getElementById("startDate").value = trip.start_date || trip.startDate || "";
    document.getElementById("endDate").value = trip.end_date || trip.endDate || "";

    document.getElementById("modalSubtitle").textContent = "UPDATE DETAILS";
    document.getElementById("modalTitle").textContent = "Edit your trip";
    document.getElementById("saveTripBtn").textContent = "Save Changes";
    document.getElementById("tripModal").classList.remove("hidden");
}

function closeModal() {
    document.getElementById("tripModal").classList.add("hidden");
}

function formatDateRange(start, end) {
    if (!start || !end) return "Dates not set";
    const opts = { month: "short", day: "numeric", year: "numeric" };
    return `${new Date(start).toLocaleDateString("en-US", opts)} – ${new Date(end).toLocaleDateString("en-US", opts)}`;
}

// Bind buttons, filters, search, and preset idea cards once on load
function setupEventListeners() {
    document.getElementById("openCreateModalBtn")?.addEventListener("click", () => openCreateModal());
    document.getElementById("emptyCreateBtn")?.addEventListener("click", () => openCreateModal());
    document.getElementById("closeModalBtn")?.addEventListener("click", closeModal);
    document.getElementById("tripForm")?.addEventListener("submit", handleFormSubmit);
    document.getElementById("searchInput")?.addEventListener("input", renderTrips);
    document.getElementById("tripCoverInput")?.addEventListener("change", handleCoverFileChange);

    document.querySelectorAll(".filter-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            document.querySelectorAll(".filter-btn").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            currentFilter = btn.dataset.filter;
            renderTrips();
        });
    });

    document.querySelectorAll(".idea-card").forEach(card => {
        card.addEventListener("click", () => {
            openCreateModal({
                title: card.dataset.title,
                dest: card.dataset.dest,
                days: card.dataset.days,
                budget: card.dataset.budget
            });
        });
    });
}