// Pull trip ID from /trips/{id}/view and keep itinerary state in memory
const tripId = window.location.pathname.split("/")[2];

let currentTrip = null;
let lockedCurrency = "EUR";
let isEditMode = false;

let transports = [];
let activities = [];
let restaurants = [];
let expenses = [];

// Items added during edit mode before "Save" flushes them to the API
let pendingNew = {
    transport: [],
    activity: [],
    restaurant: [],
    expense: []
};

// Shared fetch wrapper that sends JWT and kicks expired sessions back to login
async function authFetch(url, options = {}) {
    const token = localStorage.getItem("jwt_token") || localStorage.getItem("token");
    if (!token) {
        window.location.href = "/login";
        return null;
    }
    const headers = {
        "Content-Type": "application/json",
        "Accept": "application/json",
        "Authorization": `Bearer ${token}`,
        ...(options.headers || {})
    };
    const res = await fetch(url, { ...options, headers });
    if (res.status === 401 || res.status === 403) {
        localStorage.removeItem("jwt_token");
        localStorage.removeItem("user_id");
        window.location.href = "/login";
        return null;
    }
    return res;
}

// Guard against HTML error pages or broken JSON before parsing
async function fetchJson(url) {
    const res = await authFetch(url);
    if (!res) return null;

    const contentType = (res.headers.get("content-type") || "").toLowerCase();
    const text = await res.text().catch(() => "");

    if (!res.ok) {
        console.error(`[trip-details] HTTP ${res.status} for ${url}:`, text.slice(0, 200));
        return null;
    }
    const trimmed = text.trim();
    if (trimmed.startsWith("<") || !contentType.includes("application/json")) {
        console.error(`[trip-details] Expected JSON from ${url}, got ${contentType}:`, text.slice(0, 200));
        return null;
    }
    try {
        return JSON.parse(text);
    } catch (err) {
        console.error(`[trip-details] JSON parse failed for ${url} (len=${text.length}):`, err);
        return null;
    }
}

document.addEventListener("DOMContentLoaded", () => {
    // Switch itinerary category tabs
    document.querySelectorAll(".cat-tab").forEach(tab => {
        tab.addEventListener("click", () => {
            document.querySelectorAll(".cat-tab").forEach(t => t.classList.remove("active"));
            document.querySelectorAll(".tab-panel").forEach(p => p.classList.remove("active"));
            tab.classList.add("active");
            document.getElementById(`panel-${tab.dataset.tab}`).classList.add("active");
        });
    });

    loadAllData();
});

// Fetch trip header and all four sub-lists in parallel
async function loadAllData() {
    if (!tripId) return;

    const [trip, trData, actData, restData, expData] = await Promise.all([
        fetchJson(`/trips/${tripId}`),
        fetchJson(`/trips/${tripId}/transports`),
        fetchJson(`/trips/${tripId}/activities`),
        fetchJson(`/trips/${tripId}/restaurants`),
        fetchJson(`/trips/${tripId}/expenses`)
    ]);

    if (trip) {
        currentTrip = trip;
        document.getElementById("tripTitleHeader").textContent = trip.name || "Untitled Trip";
        const start = trip.start_date || trip.startDate || "";
        const end = trip.end_date || trip.endDate || "";
        document.getElementById("tripDatesHeader").textContent = start && end ? `${start} → ${end}` : "";
        document.getElementById("tripDescHeader").textContent = trip.description || "";
    } else {
        document.getElementById("tripTitleHeader").textContent = "Failed to load trip";
    }

    transports = Array.isArray(trData) ? trData : [];
    activities = Array.isArray(actData) ? actData : [];
    restaurants = Array.isArray(restData) ? restData : [];
    expenses = Array.isArray(expData) ? expData : [];

    detectLockedCurrency();
    renderAll();
}

// Reuse the currency already used by existing expenses so totals stay consistent
function detectLockedCurrency() {
    for (const e of expenses) {
        if (e?.currency) {
            lockedCurrency = e.currency;
            return;
        }
    }
    for (const list of [transports, activities, restaurants]) {
        for (const item of list) {
            if (item?.expense?.currency) {
                lockedCurrency = item.expense.currency;
                return;
            }
        }
    }
    lockedCurrency = localStorage.getItem("pref_currency") || "EUR";
}

function getItemAmount(item) {
    if (typeof item?.amount === "number") return Number(item.amount);
    if (item?.expense && typeof item.expense.amount === "number") return Number(item.expense.amount);
    return 0;
}

function setEditControlsVisible(visible) {
    document.querySelectorAll(".edit-controls").forEach(el => {
        el.classList.toggle("hidden", !visible);
    });
}

// Show inline forms and row actions; discard any half-staged drafts
function enterEditMode() {
    isEditMode = true;
    pendingNew = { transport: [], activity: [], restaurant: [], expense: [] };
    setEditControlsVisible(true);
    document.getElementById("editBtn").classList.add("hidden");
    document.getElementById("saveBtn").classList.remove("hidden");
    document.getElementById("cancelBtn").classList.remove("hidden");
    renderAll();
}

// Exit edit mode, reset forms, and drop unsaved additions
function cancelEditMode() {
    isEditMode = false;
    pendingNew = { transport: [], activity: [], restaurant: [], expense: [] };
    resetTransportForm();
    resetActivityForm();
    resetRestaurantForm();
    resetExpenseForm();
    setEditControlsVisible(false);
    document.getElementById("editBtn").classList.remove("hidden");
    document.getElementById("saveBtn").classList.add("hidden");
    document.getElementById("cancelBtn").classList.add("hidden");
    renderAll();
}

function buildExpensePayload(amountRaw, desc, date, category, date2 = null) {
    const amount = parseFloat(amountRaw);
    if (isNaN(amount) || amount <= 0) return null;
    const payload = {
        amount,
        currency: lockedCurrency,
        description: desc || null,
        date: date || null,
        category
    };
    if (date2) payload.date2 = date2;
    return payload;
}

function formatExpenseDateRange(expense) {
    const start = expense?.date || "";
    const end = expense?.date2 || "";
    if (start && end && end !== start) return `${start} → ${end}`;
    return start || end;
}

function setExpenseDate2Visible(visible) {
    const group = document.getElementById("expDate2Group");
    const btn = document.getElementById("toggleExpDate2Btn");
    if (!group || !btn) return;
    group.classList.toggle("hidden", !visible);
    btn.textContent = visible ? "− Single day expense" : "+ Multi-day expense";
}

// Toggle optional second date for multi-day expenses
function toggleExpenseDate2() {
    const group = document.getElementById("expDate2Group");
    const input = document.getElementById("expDate2");
    if (!group) return;
    const willShow = group.classList.contains("hidden");
    if (!willShow && input) {
        input.value = "";
    } else if (willShow && input && !input.value) {
        const startDate = document.getElementById("expDate")?.value;
        if (startDate) input.value = startDate;
    }
    setExpenseDate2Visible(willShow);
}

// Render all four lists, counters, and deduplicated trip total
function renderAll() {
    document.querySelectorAll(".locked-currency").forEach(el => {
        el.textContent = lockedCurrency;
    });

    const allTransport = [...transports, ...pendingNew.transport];
    const allActivity = [...activities, ...pendingNew.activity];
    const allRestaurant = [...restaurants, ...pendingNew.restaurant];
    const allExpense = [...expenses, ...pendingNew.expense];

    document.getElementById("count-transport").textContent = allTransport.length;
    document.getElementById("count-activity").textContent = allActivity.length;
    document.getElementById("count-restaurant").textContent = allRestaurant.length;
    document.getElementById("count-expense").textContent = allExpense.length;

    document.getElementById("list-transport").innerHTML = allTransport.length
        ? allTransport.map((t, idx) => {
            const isPending = idx >= transports.length;
            const price = getItemAmount(t);
            const curr = t.expense?.currency || lockedCurrency;
            return `
                <div class="added-item-card">
                    <div class="added-item-info">
                        <strong>${t.type}${isPending ? " (nowe)" : ""}</strong>
                        <span>${t.departureDate || ""} ${t.departureTime || ""} → ${t.arrivalDate || ""} ${t.arrivalTime || ""}</span>
                    </div>
                    <div class="item-right">
                        ${price > 0 ? `<span class="item-price-tag">${price.toFixed(2)} ${curr}</span>` : ""}
                        ${isEditMode && !isPending ? `
                            <button class="icon-btn edit" onclick="editTransport(${t.id})">✎</button>
                            <button class="icon-btn delete" onclick="deleteItem('/transports/${t.id}')">🗑</button>
                        ` : ""}
                    </div>
                </div>
            `;
        }).join("")
        : `<p class="helper-text">Brak pozycji.</p>`;

    document.getElementById("list-activity").innerHTML = allActivity.length
        ? allActivity.map((a, idx) => {
            const isPending = idx >= activities.length;
            const price = getItemAmount(a);
            const curr = a.expense?.currency || lockedCurrency;
            return `
                <div class="added-item-card">
                    <div class="added-item-info">
                        <strong>${a.name}${isPending ? " (nowe)" : ""}</strong>
                        <span>${a.date || ""} ${a.time || ""} • ${a.location || ""} ${a.description ? `(${a.description})` : ""}</span>
                    </div>
                    <div class="item-right">
                        ${price > 0 ? `<span class="item-price-tag">${price.toFixed(2)} ${curr}</span>` : ""}
                        ${isEditMode && !isPending ? `
                            <button class="icon-btn edit" onclick="editActivity(${a.id})">✎</button>
                            <button class="icon-btn delete" onclick="deleteItem('/activities/${a.id}')">🗑</button>
                        ` : ""}
                    </div>
                </div>
            `;
        }).join("")
        : `<p class="helper-text">Brak pozycji.</p>`;

    document.getElementById("list-restaurant").innerHTML = allRestaurant.length
        ? allRestaurant.map((r, idx) => {
            const isPending = idx >= restaurants.length;
            const price = getItemAmount(r);
            const curr = r.expense?.currency || lockedCurrency;
            return `
                <div class="added-item-card">
                    <div class="added-item-info">
                        <strong>${r.name}${isPending ? " (nowe)" : ""}</strong>
                        <span>${r.date || ""} ${r.time || ""} • ${r.address || ""}</span>
                    </div>
                    <div class="item-right">
                        ${price > 0 ? `<span class="item-price-tag">${price.toFixed(2)} ${curr}</span>` : ""}
                        ${isEditMode && !isPending ? `
                            <button class="icon-btn edit" onclick="editRestaurant(${r.id})">✎</button>
                            <button class="icon-btn delete" onclick="deleteItem('/restaurants/${r.id}')">🗑</button>
                        ` : ""}
                    </div>
                </div>
            `;
        }).join("")
        : `<p class="helper-text">Brak pozycji.</p>`;

    // Deduplicate linked expenses so items attached to a trip element aren't double-counted
    const seenExpenseIds = new Set();
    let total = 0;

    for (const list of [transports, activities, restaurants]) {
        for (const item of list) {
            const exp = item?.expense;
            if (!exp || !exp.amount) continue;
            if (exp.id != null) {
                if (seenExpenseIds.has(exp.id)) continue;
                seenExpenseIds.add(exp.id);
            }
            total += Number(exp.amount);
        }
    }

    for (const e of expenses) {
        if (!e || !e.amount) continue;
        if (e.id != null) {
            if (seenExpenseIds.has(e.id)) continue;
            seenExpenseIds.add(e.id);
        }
        total += Number(e.amount);
    }

    for (const list of [pendingNew.transport, pendingNew.activity, pendingNew.restaurant]) {
        for (const item of list) {
            if (item?.expense?.amount) total += Number(item.expense.amount);
        }
    }
    for (const e of pendingNew.expense) {
        if (e?.amount) total += Number(e.amount);
    }

    document.getElementById("list-expense").innerHTML = allExpense.length
        ? allExpense.map((e, idx) => {
            const isPending = idx >= expenses.length;
            const dateText = formatExpenseDateRange(e);
            return `
                <div class="added-item-card">
                    <div class="added-item-info">
                        <strong>${e.description}${isPending ? " (nowe)" : ""}</strong>
                        <span>${e.category || "General"}${dateText ? ` • ${dateText}` : ""}</span>
                    </div>
                    <div class="item-right">
                        <span class="item-price-tag">${Number(e.amount || 0).toFixed(2)} ${e.currency || lockedCurrency}</span>
                        ${isEditMode && !isPending ? `
                            <button class="icon-btn edit" onclick="editExpense(${e.id})">✎</button>
                            <button class="icon-btn delete" onclick="deleteItem('/expenses/${e.id}')">🗑</button>
                        ` : ""}
                    </div>
                </div>
            `;
        }).join("")
        : `<p class="helper-text">Brak pozycji.</p>`;

    document.getElementById("tripTotalCost").textContent = `${total.toFixed(2)} ${lockedCurrency}`;
}

// Update an existing transport via PUT or stage a new one for batch save
async function saveTransport() {
    const id = document.getElementById("trEditId").value;
    const type = document.getElementById("trType").value;
    const departureDate = document.getElementById("trDepDate").value;
    if (!type || !departureDate) return alert("Podaj typ i datę wyjazdu.");

    const expense = buildExpensePayload(
        document.getElementById("trCost").value,
        document.getElementById("trExpDesc").value.trim() || `Transport: ${type}`,
        departureDate,
        "Transport"
    );

    const payload = {
        type,
        departureDate,
        departureTime: document.getElementById("trDepTime").value || null,
        arrivalDate: document.getElementById("trArrDate").value || departureDate,
        arrivalTime: document.getElementById("trArrTime").value || null
    };
    if (expense) payload.expense = expense;

    if (id) {
        await authFetch(`/transports/${id}`, { method: "PUT", body: JSON.stringify(payload) });
        resetTransportForm();
        await loadAllData();
    } else {
        pendingNew.transport.push(payload);
        resetTransportForm();
        renderAll();
    }
}

function editTransport(id) {
    const t = transports.find(x => x.id === id);
    if (!t) return;
    document.getElementById("trEditId").value = t.id;
    document.getElementById("trType").value = t.type || "";
    document.getElementById("trDepDate").value = t.departureDate || "";
    document.getElementById("trDepTime").value = t.departureTime || "";
    document.getElementById("trArrDate").value = t.arrivalDate || "";
    document.getElementById("trArrTime").value = t.arrivalTime || "";
    document.getElementById("trCost").value = t.expense?.amount || "";
    document.getElementById("trExpDesc").value = t.expense?.description || "";
    document.getElementById("trFormTitle").textContent = "Edit Transport";
    document.getElementById("cancelTrBtn").classList.remove("hidden");
}

function resetTransportForm() {
    document.getElementById("trEditId").value = "";
    document.getElementById("trType").value = "";
    document.getElementById("trDepDate").value = "";
    document.getElementById("trDepTime").value = "";
    document.getElementById("trArrDate").value = "";
    document.getElementById("trArrTime").value = "";
    document.getElementById("trCost").value = "";
    document.getElementById("trExpDesc").value = "";
    document.getElementById("trFormTitle").textContent = "Add Transport";
    document.getElementById("cancelTrBtn").classList.add("hidden");
}

// Update an existing activity via PUT or stage a new one for batch save
async function saveActivity() {
    const id = document.getElementById("actEditId").value;
    const name = document.getElementById("actName").value.trim();
    const date = document.getElementById("actDate").value;
    if (!name || !date) return alert("Podaj nazwę i datę aktywności.");

    const expense = buildExpensePayload(
        document.getElementById("actCost").value,
        document.getElementById("actExpDesc").value.trim() || `Activity: ${name}`,
        date,
        "Activities"
    );

    const payload = {
        name,
        location: document.getElementById("actLocation").value.trim(),
        date,
        time: document.getElementById("actTime").value || null,
        description: document.getElementById("actDesc").value.trim()
    };
    if (expense) payload.expense = expense;

    if (id) {
        await authFetch(`/activities/${id}`, { method: "PUT", body: JSON.stringify(payload) });
        resetActivityForm();
        await loadAllData();
    } else {
        pendingNew.activity.push(payload);
        resetActivityForm();
        renderAll();
    }
}

function editActivity(id) {
    const a = activities.find(x => x.id === id);
    if (!a) return;
    document.getElementById("actEditId").value = a.id;
    document.getElementById("actName").value = a.name || "";
    document.getElementById("actLocation").value = a.location || "";
    document.getElementById("actDate").value = a.date || "";
    document.getElementById("actTime").value = a.time || "";
    document.getElementById("actDesc").value = a.description || "";
    document.getElementById("actCost").value = a.expense?.amount || "";
    document.getElementById("actExpDesc").value = a.expense?.description || "";
    document.getElementById("actFormTitle").textContent = "Edit Activity";
    document.getElementById("cancelActBtn").classList.remove("hidden");
}

function resetActivityForm() {
    document.getElementById("actEditId").value = "";
    document.getElementById("actName").value = "";
    document.getElementById("actLocation").value = "";
    document.getElementById("actDate").value = "";
    document.getElementById("actTime").value = "";
    document.getElementById("actDesc").value = "";
    document.getElementById("actCost").value = "";
    document.getElementById("actExpDesc").value = "";
    document.getElementById("actFormTitle").textContent = "Add Activity";
    document.getElementById("cancelActBtn").classList.add("hidden");
}

// Update an existing restaurant via PUT or stage a new one for batch save
async function saveRestaurant() {
    const id = document.getElementById("restEditId").value;
    const name = document.getElementById("restName").value.trim();
    const date = document.getElementById("restDate").value;
    if (!name || !date) return alert("Podaj nazwę i datę restauracji.");

    const expense = buildExpensePayload(
        document.getElementById("restCost").value,
        document.getElementById("restExpDesc").value.trim() || `Restaurant: ${name}`,
        date,
        "Food"
    );

    const payload = {
        name,
        address: document.getElementById("restAddress").value.trim(),
        date,
        time: document.getElementById("restTime").value || null
    };
    if (expense) payload.expense = expense;

    if (id) {
        await authFetch(`/restaurants/${id}`, { method: "PUT", body: JSON.stringify(payload) });
        resetRestaurantForm();
        await loadAllData();
    } else {
        pendingNew.restaurant.push(payload);
        resetRestaurantForm();
        renderAll();
    }
}

function editRestaurant(id) {
    const r = restaurants.find(x => x.id === id);
    if (!r) return;
    document.getElementById("restEditId").value = r.id;
    document.getElementById("restName").value = r.name || "";
    document.getElementById("restAddress").value = r.address || "";
    document.getElementById("restDate").value = r.date || "";
    document.getElementById("restTime").value = r.time || "";
    document.getElementById("restCost").value = r.expense?.amount || "";
    document.getElementById("restExpDesc").value = r.expense?.description || "";
    document.getElementById("restFormTitle").textContent = "Edit Restaurant";
    document.getElementById("cancelRestBtn").classList.remove("hidden");
}

function resetRestaurantForm() {
    document.getElementById("restEditId").value = "";
    document.getElementById("restName").value = "";
    document.getElementById("restAddress").value = "";
    document.getElementById("restDate").value = "";
    document.getElementById("restTime").value = "";
    document.getElementById("restCost").value = "";
    document.getElementById("restExpDesc").value = "";
    document.getElementById("restFormTitle").textContent = "Add Restaurant";
    document.getElementById("cancelRestBtn").classList.add("hidden");
}

// Update an existing expense via PUT or stage a new one for batch save
async function saveExpense() {
    const id = document.getElementById("expEditId").value;
    const description = document.getElementById("expDesc").value.trim();
    const amount = parseFloat(document.getElementById("expAmount").value) || 0;
    const date = document.getElementById("expDate").value || null;
    const date2Group = document.getElementById("expDate2Group");
    const isMultiDay = date2Group && !date2Group.classList.contains("hidden");
    const date2 = isMultiDay ? (document.getElementById("expDate2").value || null) : null;

    if (!description || amount <= 0) return alert("Podaj opis i kwotę.");
    if (date && date2 && date2 < date) {
        return alert("Data końcowa nie może być wcześniejsza niż data początkowa.");
    }

    const payload = {
        description,
        category: document.getElementById("expCategory").value,
        amount,
        currency: lockedCurrency,
        date,
        date2
    };

    if (id) {
        await authFetch(`/expenses/${id}`, { method: "PUT", body: JSON.stringify(payload) });
        resetExpenseForm();
        await loadAllData();
    } else {
        pendingNew.expense.push(payload);
        resetExpenseForm();
        renderAll();
    }
}

function editExpense(id) {
    const e = expenses.find(x => x.id === id);
    if (!e) return;
    document.getElementById("expEditId").value = e.id;
    document.getElementById("expDesc").value = e.description || "";
    document.getElementById("expCategory").value = e.category || "Other";
    document.getElementById("expAmount").value = e.amount || 0;
    document.getElementById("expDate").value = e.date || "";
    const date2Input = document.getElementById("expDate2");
    if (date2Input) date2Input.value = e.date2 || "";
    setExpenseDate2Visible(Boolean(e.date2));
    document.getElementById("expFormTitle").textContent = "Edit Expense";
    document.getElementById("cancelExpBtn").classList.remove("hidden");
}

function resetExpenseForm() {
    document.getElementById("expEditId").value = "";
    document.getElementById("expDesc").value = "";
    document.getElementById("expAmount").value = "";
    document.getElementById("expDate").value = "";
    const date2Input = document.getElementById("expDate2");
    if (date2Input) date2Input.value = "";
    setExpenseDate2Visible(false);
    document.getElementById("expFormTitle").textContent = "Add Expense";
    document.getElementById("cancelExpBtn").classList.add("hidden");
}

// Flush all staged additions across every category before exiting edit mode
async function saveAllPendingChanges() {
    const calls = [
        ...pendingNew.transport.map(t => authFetch(`/trips/${tripId}/transports`, { method: "POST", body: JSON.stringify(t) })),
        ...pendingNew.activity.map(a => authFetch(`/trips/${tripId}/activities`, { method: "POST", body: JSON.stringify(a) })),
        ...pendingNew.restaurant.map(r => authFetch(`/trips/${tripId}/restaurants`, { method: "POST", body: JSON.stringify(r) })),
        ...pendingNew.expense.map(e => authFetch(`/trips/${tripId}/expenses`, { method: "POST", body: JSON.stringify(e) }))
    ];

    const responses = await Promise.all(calls);
    const failed = responses.filter(r => r && !r.ok);
    if (failed.length > 0) {
        alert("Nie udało się zapisać części nowych pozycji.");
        return;
    }

    pendingNew = { transport: [], activity: [], restaurant: [], expense: [] };
    cancelEditMode();
    await loadAllData();
}

async function deleteItem(endpoint) {
    if (!confirm("Delete this item?")) return;
    const res = await authFetch(endpoint, { method: "DELETE" });
    if (!res) return;
    if (!res.ok) {
        const body = await res.text().catch(() => "");
        console.error(`[trip-details] DELETE ${endpoint} failed (${res.status}):`, body);
        alert(`Nie udało się usunąć elementu (HTTP ${res.status}).`);
        return;
    }
    await loadAllData();
}