// Handles login.html: sends credentials to /api/login (Java backend) and redirects by role.

const form = document.getElementById("login-form");
const clientIdInput = document.getElementById("client-id");
const passwordInput = document.getElementById("password");
const notice = document.getElementById("login-notification");
const clientIdError = document.getElementById("client-id-error");
const passwordError = document.getElementById("password-error");
const roleError = document.getElementById("role-error");

form.addEventListener("submit", async function (event) {
    event.preventDefault();

    notice.textContent = "";
    clientIdError.textContent = "";
    passwordError.textContent = "";
    roleError.textContent = "";
    clientIdInput.classList.remove("is-invalid");
    passwordInput.classList.remove("is-invalid");

    const picked = document.querySelector('input[name="role"]:checked');
    const role = picked ? picked.value : "";

    const res = await BankingApp.login(clientIdInput.value, passwordInput.value, role);
    if (!res.ok) {
        if (res.clientIdError) {
            clientIdError.textContent = res.clientIdError;
            clientIdInput.classList.add("is-invalid");
        }
        if (res.passwordError) {
            passwordError.textContent = res.passwordError;
            passwordInput.classList.add("is-invalid");
        }
        if (res.roleError) roleError.textContent = res.roleError;
        notice.textContent = [res.clientIdError, res.passwordError, res.roleError].filter(Boolean).join(" ");
        return;
    }

    BankingApp.setSession(res.clientId, res.role);
    window.location.href = res.role === "Client" ? "dashboard.html" : "admin.html";
});
