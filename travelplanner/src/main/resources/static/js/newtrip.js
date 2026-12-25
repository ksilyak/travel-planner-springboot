// Quick guard on load; authFetch still handles expired tokens during requests
const token = localStorage.getItem("jwt_token");
if (!token) {
    window.location.href = "/login";
}

const API_BASE_URL = "";

// Hold items in memory until POST /trips gives us a real trip ID
const stagedItems = {
    transport: [],
    activity: [],
    restaurant: [],
    expense: []
};

// Shared fetch wrapper with JWT auth and 401/403 redirect
async function authFetch(url, options = {}) {
    const currentToken = localStorage.getItem("jwt_token") || localStorage.getItem("token");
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

function getTripCurrency() {
    const el = document.getElementById("tripCurrency");
    return el ? el.value : (localStorage.getItem("pref_currency") || "EUR");
}

function updateCurrencyLabels(currency) {
    document.querySelectorAll(".currency-label").forEach(el => {
        el.textContent = currency;
    });
}

// Sync currency changes across every already-staged item and re-render
function applyTripCurrencyToAllStaged(currency) {
    updateCurrencyLabels(currency);

    ["transport", "activity", "restaurant"].forEach(cat => {
        stagedItems[cat].forEach(item => {
            if (item.expense) {
                item.expense.currency = currency;
            }
        });
        renderStagedList(cat);
    });

    stagedItems.expense.forEach(item => {
        item.currency = currency;
    });
    renderStagedList("expense");
}

// Normalize optional attached costs so we don't send empty/zero expense objects
function buildExpensePayload({ amountRaw, currency, description, date, category }) {
    const amount = parseFloat(amountRaw);
    if (isNaN(amount) || amount <= 0) {
        return null;
    }
    return {
        description: description || null,
        amount,
        currency: currency || getTripCurrency(),
        date: date || null,
        category
    };
}

function setNewExpenseDate2Visible(visible) {
    const group = document.getElementById("expDate2Group");
    const btn = document.getElementById("toggleExpDate2Btn");
    if (!group || !btn) return;
    group.classList.toggle("hidden", !visible);
    btn.textContent = visible ? "− Single day expense" : "+ Multi-day expense";
}

// Toggle optional end date and default it to the start date when opened
function toggleNewExpenseDate2() {
    const group = document.getElementById("expDate2Group");
    const input = document.getElementById("expDate2");
    if (!group) return;
    const willShow = group.classList.contains("hidden");
    if (!willShow && input) {
        input.value = "";
    } else if (willShow && input && !input.value) {
        const startDate = document.getElementById("expDate")?.value || document.getElementById("startDate")?.value;
        if (startDate) input.value = startDate;
    }
    setNewExpenseDate2Visible(willShow);
}

function formatExpenseRange(item) {
    const start = item?.date || "";
    const end = item?.date2 || "";
    if (start && end && end !== start) return `${start} → ${end}`;
    return start || end;
}

// Two-step wizard navigation with basic required-field checks before step 2
function goToWizardStep(step) {
    const step1 = document.getElementById("wizardStep1");
    const step2 = document.getElementById("wizardStep2");
    const step1Btn = document.getElementById("step1TabBtn");
    const step2Btn = document.getElementById("step2TabBtn");

    if (step === 2) {
        const name = document.getElementById("tripName").value.trim();
        const start_date = document.getElementById("startDate").value;
        const end_date = document.getElementById("endDate").value;

        if (!name || !start_date || !end_date) {
            alert("Please fill in Trip Name, Start Date, and End Date before going to Step 2.");
            return;
        }
        if (end_date < start_date) {
            alert("End date cannot be earlier than start date.");
            return;
        }

        step1?.classList.add("hidden");
        step2?.classList.remove("hidden");
        step1Btn?.classList.remove("active");
        step2Btn?.classList.add("active");
        window.scrollTo({ top: 0, behavior: "smooth" });
    } else {
        step2?.classList.add("hidden");
        step1?.classList.remove("hidden");
        step2Btn?.classList.remove("active");
        step1Btn?.classList.add("active");
        window.scrollTo({ top: 0, behavior: "smooth" });
    }
}

document.addEventListener("DOMContentLoaded", () => {
    // Seed currency select from saved preference
    const tripCurrencySelect = document.getElementById("tripCurrency");
    const savedCurrency = localStorage.getItem("pref_currency") || "EUR";
    if (tripCurrencySelect) {
        tripCurrencySelect.value = savedCurrency;
        tripCurrencySelect.addEventListener("change", (e) => {
            applyTripCurrencyToAllStaged(e.target.value);
        });
    }
    updateCurrencyLabels(getTripCurrency());
    updateTotalCost();

    // Category tabs inside step 2
    document.querySelectorAll(".cat-tab[data-tab]").forEach(tab => {
        tab.addEventListener("click", () => {
            document.querySelectorAll(".cat-tab[data-tab]").forEach(t => t.classList.remove("active"));
            document.querySelectorAll(".tab-panel").forEach(p => p.classList.remove("active"));

            tab.classList.add("active");
            document.getElementById(`panel-${tab.dataset.tab}`).classList.add("active");
        });
    });

    // Clamp end date and prefill empty child dates when trip start changes
    const startInput = document.getElementById("startDate");
    const endInput = document.getElementById("endDate");
    startInput.addEventListener("change", () => {
        endInput.min = startInput.value;
        ["trDepDate", "trArrDate", "actDate", "restDate", "expDate"].forEach(id => {
            const el = document.getElementById(id);
            if (el && !el.value) el.value = startInput.value;
        });
    });

    document.getElementById("submitAllBtn").addEventListener("click", saveCompleteTrip);
});

// Stage a transport entry and optional ticket cost
function addTransportItem() {
    const type = document.getElementById("trType").value;
    const route = document.getElementById("trRoute").value.trim();
    const departureDate = document.getElementById("trDepDate").value;
    const departureTime = document.getElementById("trDepTime").value;
    const arrivalDate = document.getElementById("trArrDate").value || departureDate;
    const arrivalTime = document.getElementById("trArrTime").value;
    const costRaw = document.getElementById("trCost").value;
    const currency = getTripCurrency();
    const expDesc = document.getElementById("trExpDesc").value.trim();

    if (!departureDate) {
        alert("Please select a departure date for the transport.");
        return;
    }

    const transportLabel = route ? `${type} (${route})` : type;
    const expense = buildExpensePayload({
        amountRaw: costRaw,
        currency,
        description: expDesc || `Transport: ${transportLabel}`,
        date: departureDate,
        category: "Transport"
    });

    const item = {
        type: transportLabel,
        departureDate,
        arrivalDate,
        departureTime: departureTime || null,
        arrivalTime: arrivalTime || null
    };
    if (expense) {
        item.expense = expense;
    }

    stagedItems.transport.push(item);

    document.getElementById("trRoute").value = "";
    document.getElementById("trCost").value = "";
    document.getElementById("trExpDesc").value = "";
    renderStagedList("transport");
}

// Stage an activity entry and optional admission cost
function addActivityItem() {
    const name = document.getElementById("actName").value.trim();
    const location = document.getElementById("actLocation").value.trim();
    const date = document.getElementById("actDate").value;
    const time = document.getElementById("actTime").value;
    const description = document.getElementById("actDesc").value.trim();
    const costRaw = document.getElementById("actCost").value;
    const currency = getTripCurrency();
    const expDesc = document.getElementById("actExpDesc").value.trim();

    if (!name || !date) {
        alert("Please enter an activity name and date.");
        return;
    }

    const expense = buildExpensePayload({
        amountRaw: costRaw,
        currency,
        description: expDesc || `Activity: ${name}`,
        date,
        category: "Activities"
    });

    const item = {
        name,
        description,
        date,
        time: time || null,
        location
    };
    if (expense) {
        item.expense = expense;
    }

    stagedItems.activity.push(item);

    document.getElementById("actName").value = "";
    document.getElementById("actLocation").value = "";
    document.getElementById("actDesc").value = "";
    document.getElementById("actCost").value = "";
    document.getElementById("actExpDesc").value = "";
    renderStagedList("activity");
}

// Stage a restaurant reservation and optional meal cost
function addRestaurantItem() {
    const name = document.getElementById("restName").value.trim();
    const address = document.getElementById("restAddress").value.trim();
    const date = document.getElementById("restDate").value;
    const time = document.getElementById("restTime").value;
    const costRaw = document.getElementById("restCost").value;
    const currency = getTripCurrency();
    const expDesc = document.getElementById("restExpDesc").value.trim();

    if (!name || !date) {
        alert("Please enter a restaurant name and date.");
        return;
    }

    const expense = buildExpensePayload({
        amountRaw: costRaw,
        currency,
        description: expDesc || `Restaurant: ${name}`,
        date,
        category: "Food"
    });

    const item = {
        name,
        address,
        date,
        time: time || null
    };
    if (expense) {
        item.expense = expense;
    }

    stagedItems.restaurant.push(item);

    document.getElementById("restName").value = "";
    document.getElementById("restAddress").value = "";
    document.getElementById("restCost").value = "";
    document.getElementById("restExpDesc").value = "";
    renderStagedList("restaurant");
}

// Stage a standalone expense (supports optional second date for multi-day ranges)
function addExpenseItem() {
    const description = document.getElementById("expDesc").value.trim();
    const category = document.getElementById("expCategory").value;
    const amount = parseFloat(document.getElementById("expAmount").value);
    const currency = getTripCurrency();
    const date = document.getElementById("expDate").value || document.getElementById("startDate").value || null;
    const date2Group = document.getElementById("expDate2Group");
    const isMultiDay = date2Group && !date2Group.classList.contains("hidden");
    const date2 = isMultiDay ? (document.getElementById("expDate2").value || null) : null;

    if (!description || isNaN(amount) || amount <= 0) {
        alert("Please enter a valid expense description and amount.");
        return;
    }
    if (date && date2 && date2 < date) {
        alert("End date cannot be earlier than start date.");
        return;
    }

    stagedItems.expense.push({
        description,
        category,
        amount,
        currency,
        date,
        date2
    });

    document.getElementById("expDesc").value = "";
    document.getElementById("expAmount").value = "";
    const date2Input = document.getElementById("expDate2");
    if (date2Input) date2Input.value = "";
    setNewExpenseDate2Visible(false);
    renderStagedList("expense");
}

function removeStagedItem(category, index) {
    stagedItems[category].splice(index, 1);
    renderStagedList(category);
}

// Render staged cards for one tab and refresh the count badge
function renderStagedList(category) {
    const listEl = document.getElementById(`list-${category}`);
    document.getElementById(`count-${category}`).textContent = stagedItems[category].length;

    listEl.innerHTML = stagedItems[category].map((item, idx) => {
        let title = item.name || item.type || item.description;
        let sub = "";
        const price = category === "expense"
            ? (item.amount ?? 0)
            : (item.expense?.amount ?? 0);
        const currency = category === "expense"
            ? (item.currency || getTripCurrency())
            : (item.expense?.currency || getTripCurrency());

        if (category === "transport") {
            sub = `${item.departureDate} ${item.departureTime || ""}`;
        } else if (category === "activity") {
            sub = `${item.date} ${item.time || ""} • ${item.location || "No location"}`;
        } else if (category === "restaurant") {
            sub = `${item.date} ${item.time || ""} • ${item.address || "No address"}`;
        } else {
            const dateText = formatExpenseRange(item);
            sub = `${item.category}${dateText ? ` • ${dateText}` : ""}`;
        }

        return `
            <div class="added-item-card">
                <div class="added-item-info">
                    <strong>${title}</strong>
                    <span>${sub}</span>
                </div>
                <div class="item-right">
                    ${price > 0 ? `<span class="item-price-tag">${price.toFixed(2)} ${currency}</span>` : ""}
                    <button type="button" class="remove-item-btn" onclick="removeStagedItem('${category}', ${idx})">&times;</button>
                </div>
            </div>
        `;
    }).join("");

    updateTotalCost();
}

// Sum standalone expenses plus any costs attached to staged items
function updateTotalCost() {
    let total = 0;
    stagedItems.transport.forEach(i => total += i.expense?.amount || 0);
    stagedItems.activity.forEach(i => total += i.expense?.amount || 0);
    stagedItems.restaurant.forEach(i => total += i.expense?.amount || 0);
    stagedItems.expense.forEach(i => total += i.amount || 0);

    document.getElementById("liveTotalCost").textContent = `${total.toFixed(2)} ${getTripCurrency()}`;
}

// Create the trip first, then fan out POSTs for all staged sub-items
async function saveCompleteTrip() {
    const name = document.getElementById("tripName").value.trim();
    const start_date = document.getElementById("startDate").value;
    const end_date = document.getElementById("endDate").value;
    const description = document.getElementById("tripDescription").value.trim();
    const userId = Number(localStorage.getItem("user_id")) || 1;

    if (!name || !start_date || !end_date) {
        alert("Please fill in Trip Name, Start Date, and End Date.");
        goToWizardStep(1);
        return;
    }
    if (end_date < start_date) {
        alert("End date cannot be earlier than start date.");
        goToWizardStep(1);
        return;
    }

    const submitBtn = document.getElementById("submitAllBtn");
    const submitBtnStep2 = document.getElementById("submitAllBtnStep2");
    const setSubmitting = (isSubmitting) => {
        if (submitBtn) {
            submitBtn.disabled = isSubmitting;
            submitBtn.textContent = isSubmitting ? "Saving Trip..." : "Save Complete Trip";
        }
        if (submitBtnStep2) {
            submitBtnStep2.disabled = isSubmitting;
            submitBtnStep2.textContent = isSubmitting ? "Saving Trip..." : "Save Complete Trip";
        }
    };

    setSubmitting(true);

    try {
        // Parent trip has to exist before its child endpoints can attach to tripId
        const tripRes = await authFetch(`${API_BASE_URL}/trips`, {
            method: "POST",
            body: JSON.stringify({
                name,
                description,
                start_date,
                end_date,
                user: { id: userId }
            })
        });

        if (!tripRes) return;
        if (!tripRes.ok) throw new Error("Failed to create trip");

        const createdTrip = await tripRes.json();
        const tripId = createdTrip.id;

        const childCalls = [
            ...stagedItems.transport.map(t => ({
                name: "transport",
                promise: authFetch(`${API_BASE_URL}/trips/${tripId}/transports`, {
                    method: "POST",
                    body: JSON.stringify(t)
                })
            })),
            ...stagedItems.activity.map(a => ({
                name: "activity",
                promise: authFetch(`${API_BASE_URL}/trips/${tripId}/activities`, {
                    method: "POST",
                    body: JSON.stringify(a)
                })
            })),
            ...stagedItems.restaurant.map(r => ({
                name: "restaurant",
                promise: authFetch(`${API_BASE_URL}/trips/${tripId}/restaurants`, {
                    method: "POST",
                    body: JSON.stringify(r)
                })
            })),
            ...stagedItems.expense.map(e => ({
                name: "expense",
                promise: authFetch(`${API_BASE_URL}/trips/${tripId}/expenses`, {
                    method: "POST",
                    body: JSON.stringify(e)
                })
            }))
        ];

        const responses = await Promise.all(childCalls.map(c => c.promise));
        const failed = [];

        for (let i = 0; i < responses.length; i++) {
            const res = responses[i];
            if (!res) continue;
            if (!res.ok) {
                const bodyText = await res.text().catch(() => "");
                failed.push(`${childCalls[i].name} (${res.status}): ${bodyText}`);
            }
        }

        if (failed.length > 0) {
            console.error("Failed child POSTs:", failed);
            alert("Some items failed to save:\n" + failed.join("\n"));
            setSubmitting(false);
            return;
        }

        window.location.href = "/mytrips";
    } catch (error) {
        console.error("Save error:", error);
        alert("Error saving trip. Make sure your Spring Boot backend is running.");
        setSubmitting(false);
    }
}