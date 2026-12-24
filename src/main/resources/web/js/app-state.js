/**
 * Thin API helper connecting the 3 HTML pages to BankingWebServer.java.
 * All banking rules run in Java (Account, AccountService, ClientController, TransactionProcessor).
 */

const SESSION_KEY = "swt_banking_session_v1";
const SYNC_KEY = "swt_banking_sync_v1";

const ALLOWED_TRANSITIONS = {
    Unverified: { AdminVerify: "Verified", AdminReject: "Closed" },
    Verified:   { Violation: "Suspended", AdminClose: "Closed" },
    Suspended:  { Appeal: "Verified", AdminClose: "Closed" },
    Closed:     {}
};

function formatMoney(amount) {
    return "$" + Number(amount).toLocaleString("en-US", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function getSession() {
    const raw = localStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;
}

function setSession(userId, role) {
    localStorage.setItem(SESSION_KEY, JSON.stringify({ userId, role }));
}

function clearSession() {
    localStorage.removeItem(SESSION_KEY);
}

// Ping other open tabs so dashboard.html refreshes live when admin.html updates state.
function notifyTabs() {
    localStorage.setItem(SYNC_KEY, String(Date.now()));
}

async function getState() {
    const res = await fetch("/api/state");
    return res.json();
}

async function postForm(url, params) {
    const res = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams(params).toString()
    });
    const data = await res.json();
    if (url !== "/api/login") notifyTabs();
    return data;
}

function canTransition(status, trigger) {
    return Boolean(ALLOWED_TRANSITIONS[status] && ALLOWED_TRANSITIONS[status][trigger]);
}

function statusClass(status) {
    return "status-" + status.toLowerCase();
}

window.BankingApp = {
    SYNC_KEY,
    formatMoney,
    getSession,
    setSession,
    clearSession,
    getState,
    canTransition,
    statusClass,
    login:      (clientId, password, role) => postForm("/api/login", { clientId, password, role }),
    deposit:    (accountNumber, amount) => postForm("/api/deposit", { accountNumber, amount }),
    withdraw:   (accountNumber, amount) => postForm("/api/withdraw", { accountNumber, amount }),
    transfer:   (fromAccount, toAccount, amount) => postForm("/api/transfer", { fromAccount, toAccount, amount }),
    transition: (accountNumber, trigger, actor) => postForm("/api/transition", { accountNumber, trigger, actor }),
    reset:      () => postForm("/api/reset", {})
};
