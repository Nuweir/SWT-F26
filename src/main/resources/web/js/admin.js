// Handles admin.html: reads accounts & audit log from Java backend and sends transitions to /api/transition.

const toastBox = document.getElementById("admin-toast");
const searchInput = document.getElementById("search-input");
const statusFilter = document.getElementById("status-filter");
const tbody = document.getElementById("accounts-tbody");
const auditList = document.getElementById("audit-log-list");

let session = BankingApp.getSession();
if (!session || session.role !== "Administrator") {
    BankingApp.setSession("ACC-9999", "Administrator");
    session = BankingApp.getSession();
}
document.getElementById("header-admin").textContent = "ADMIN: " + session.userId;

function showToast(type, message) {
    toastBox.innerHTML = "";
    const box = document.createElement("div");
    box.className = "alert alert-" + type;
    box.textContent = message;
    toastBox.appendChild(box);
}

function makeButton(acc, trigger, label, colorClass) {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "btn btn-sm " + colorClass;
    btn.textContent = label;
    btn.dataset.trigger = trigger;
    btn.disabled = !BankingApp.canTransition(acc.status, trigger);
    btn.addEventListener("click", async () => {
        const res = await BankingApp.transition(acc.accountNumber, trigger, session.userId);
        showToast(res.ok ? "success" : "error", res.message);
        await renderAll();
    });
    return btn;
}

async function renderAll() {
    const state = await BankingApp.getState();

    ["Unverified", "Verified", "Suspended", "Closed"].forEach(status => {
        const count = state.accounts.filter(a => a.status === status).length;
        document.getElementById("stat-" + status.toLowerCase()).textContent = count;
    });

    const query = searchInput.value.trim().toLowerCase();
    const filter = statusFilter.value;
    const rows = state.accounts.filter(acc =>
        (filter === "ALL" || acc.status === filter) &&
        (!query || acc.accountNumber.toLowerCase().includes(query) || acc.ownerName.toLowerCase().includes(query))
    );

    tbody.innerHTML = "";
    rows.forEach(acc => {
        const tr = document.createElement("tr");
        tr.dataset.accountRow = acc.accountNumber;

        [acc.accountNumber, acc.ownerName, BankingApp.formatMoney(acc.balance)].forEach((text, i) => {
            const td = document.createElement("td");
            if (i === 0) td.className = "mono";
            td.textContent = text;
            tr.appendChild(td);
        });

        const statusTd = document.createElement("td");
        const badge = document.createElement("span");
        badge.className = "status-badge " + BankingApp.statusClass(acc.status);
        badge.textContent = acc.status;
        statusTd.appendChild(badge);
        tr.appendChild(statusTd);

        const actionsTd = document.createElement("td");
        const group = document.createElement("div");
        group.className = "action-group";
        const closeTrigger = acc.status === "Unverified" ? "AdminReject" : "AdminClose";
        const closeLabel = acc.status === "Unverified" ? "Reject" : "Close";

        group.appendChild(makeButton(acc, "AdminVerify", "Verify", "btn-success"));
        group.appendChild(makeButton(acc, "Violation", "Suspend", "btn-warning"));
        group.appendChild(makeButton(acc, "Appeal", "Appeal", "btn-primary"));
        group.appendChild(makeButton(acc, closeTrigger, closeLabel, "btn-danger"));
        actionsTd.appendChild(group);
        tr.appendChild(actionsTd);

        tbody.appendChild(tr);
    });

    auditList.innerHTML = "";
    state.auditLog.forEach(entry => {
        const li = document.createElement("li");
        li.className = "audit-item " + (entry.outcome === "BLOCKED" ? "audit-blocked" : "audit-ok");

        const head = document.createElement("div");
        head.className = "audit-head";
        const titleSpan = document.createElement("span");
        titleSpan.textContent = `${entry.action} · ${entry.accountNumber}`;
        const timeSpan = document.createElement("span");
        timeSpan.className = "audit-time";
        timeSpan.textContent = entry.time;
        head.appendChild(titleSpan);
        head.appendChild(timeSpan);

        const body = document.createElement("div");
        body.textContent = `[${entry.outcome}] ${entry.message} (${entry.actor})`;

        li.appendChild(head);
        li.appendChild(body);
        auditList.appendChild(li);
    });
}

searchInput.addEventListener("input", renderAll);
statusFilter.addEventListener("change", renderAll);

document.getElementById("reset-demo-btn").addEventListener("click", async () => {
    const res = await BankingApp.reset();
    showToast("info", res.message);
    await renderAll();
});

document.getElementById("logout-btn").addEventListener("click", () => {
    BankingApp.clearSession();
    window.location.href = "login.html";
});

window.addEventListener("storage", event => {
    if (event.key === BankingApp.SYNC_KEY) renderAll();
});

renderAll();
