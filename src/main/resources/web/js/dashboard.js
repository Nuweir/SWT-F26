// Handles dashboard.html: loads account state from Java backend and sends transactions to /api/*.

const toastBox = document.getElementById("toast-box");
const statusBadge = document.getElementById("account-status");
const stateNotice = document.getElementById("state-notice");
const amountInput = document.getElementById("tx-amount");
const amountError = document.getElementById("tx-amount-error");
const targetInput = document.getElementById("target-account");
const targetError = document.getElementById("target-account-error");

const depositBtn = document.getElementById("deposit-btn");
const withdrawBtn = document.getElementById("withdraw-btn");
const transferBtn = document.getElementById("transfer-btn");
const statementModal = document.getElementById("statement-modal");

let session = BankingApp.getSession();
if (!session || session.role !== "Client") {
    BankingApp.setSession("ACC-1001", "Client");
    session = BankingApp.getSession();
}
const accNo = session.userId;

function showToast(type, message) {
    toastBox.innerHTML = "";
    const box = document.createElement("div");
    box.className = "alert alert-" + type;
    box.textContent = message;
    toastBox.appendChild(box);
}

function clearErrors() {
    amountError.textContent = "";
    targetError.textContent = "";
    amountInput.classList.remove("is-invalid");
    targetInput.classList.remove("is-invalid");
}

function checkAmountLocal(raw) {
    const text = raw.trim();
    if (!text) return "Amount is required. Enter a positive number.";
    if (!/^-?\d+(\.\d{1,2})?$/.test(text)) return "Invalid amount: Enter numeric values only.";
    if (Number(text) <= 0) return "Invalid amount: Amount must be greater than zero.";
    return "";
}

async function renderAccount() {
    const state = await BankingApp.getState();
    const acc = state.accounts.find(a => a.accountNumber === accNo);
    if (!acc) return;

    document.getElementById("header-user").textContent = acc.accountNumber;
    document.getElementById("client-name").textContent = acc.ownerName;
    document.getElementById("account-number").textContent = acc.accountNumber;
    document.getElementById("account-balance").textContent = BankingApp.formatMoney(acc.balance);
    document.getElementById("credit-score").textContent = acc.creditScore;
    document.getElementById("daily-limit-text").textContent =
        "Daily transfer used: " + BankingApp.formatMoney(acc.dailyTransferred) + " / $1,000.00";

    statusBadge.textContent = acc.status;
    statusBadge.className = "status-badge " + BankingApp.statusClass(acc.status);

    // State-dependent button rules (DOCX Page 1 & 2)
    depositBtn.disabled  = (acc.status === "Closed" || acc.status === "Unverified");
    withdrawBtn.disabled = (acc.status !== "Verified");
    transferBtn.disabled = (acc.status !== "Verified");

    if (acc.status === "Verified") {
        stateNotice.className = "alert alert-success state-notice";
        stateNotice.textContent = "Account is Verified. All banking operations are enabled.";
    } else if (acc.status === "Suspended") {
        stateNotice.className = "alert alert-warning state-notice";
        stateNotice.textContent = "Account is Suspended: Withdraw and Transfer are disabled.";
    } else if (acc.status === "Closed") {
        stateNotice.className = "alert alert-error state-notice";
        stateNotice.textContent = "Account is Closed: All transaction buttons are disabled.";
    } else {
        stateNotice.className = "alert alert-info state-notice";
        stateNotice.textContent = "Account is Unverified: Transactions blocked until KYC approval.";
    }
}

async function finishAction(res) {
    showToast(res.ok ? "success" : "error", res.message);
    if (res.ok) {
        amountInput.value = "";
        targetInput.value = "";
    }
    await renderAccount();
}

depositBtn.addEventListener("click", async function () {
    clearErrors();
    const err = checkAmountLocal(amountInput.value);
    if (err) {
        amountError.textContent = err;
        amountInput.classList.add("is-invalid");
        showToast("error", err);
        return;
    }
    await finishAction(await BankingApp.deposit(accNo, amountInput.value));
});

withdrawBtn.addEventListener("click", async function () {
    clearErrors();
    const err = checkAmountLocal(amountInput.value);
    if (err) {
        amountError.textContent = err;
        amountInput.classList.add("is-invalid");
        showToast("error", err);
        return;
    }
    await finishAction(await BankingApp.withdraw(accNo, amountInput.value));
});

transferBtn.addEventListener("click", async function () {
    clearErrors();
    const amtErr = checkAmountLocal(amountInput.value);
    const target = targetInput.value.trim();
    const targetErr = !target ? "Target account is required."
        : !/^ACC-\d{4}$/.test(target) ? "Invalid format. Expected format: ACC-XXXX." : "";

    if (amtErr) { amountError.textContent = amtErr; amountInput.classList.add("is-invalid"); }
    if (targetErr) { targetError.textContent = targetErr; targetInput.classList.add("is-invalid"); }
    if (amtErr || targetErr) {
        showToast("error", amtErr || targetErr);
        return;
    }
    await finishAction(await BankingApp.transfer(accNo, target, amountInput.value));
});

document.getElementById("view-statement-btn").addEventListener("click", async function () {
    const body = document.getElementById("statement-body");
    const state = await BankingApp.getState();
    const rows = state.statements.filter(s => s.accountNumber === accNo);
    body.innerHTML = "";

    if (rows.length === 0) {
        body.innerHTML = '<tr><td colspan="5">No transactions yet.</td></tr>';
    } else {
        rows.forEach(tx => {
            const tr = document.createElement("tr");
            [tx.timestamp, tx.type, tx.amount, tx.counterparty, tx.balanceAfter].forEach(val => {
                const td = document.createElement("td");
                td.textContent = val;
                tr.appendChild(td);
            });
            body.appendChild(tr);
        });
    }
    statementModal.hidden = false;
});

document.getElementById("close-statement-btn").addEventListener("click", () => {
    statementModal.hidden = true;
});

document.getElementById("logout-btn").addEventListener("click", () => {
    BankingApp.clearSession();
    window.location.href = "login.html";
});

// Live update when Admin changes status in another open tab
window.addEventListener("storage", async function (event) {
    if (event.key !== BankingApp.SYNC_KEY) return;
    const oldStatus = statusBadge.textContent;
    await renderAccount();
    if (statusBadge.textContent !== oldStatus) {
        showToast("warning", "Status changed by administrator: " + oldStatus + " -> " + statusBadge.textContent + ".");
    }
});

renderAccount();
