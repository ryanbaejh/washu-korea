(() => {
const guestActions = document.querySelector("#guest-actions");
const logoutForm = document.querySelector("#logout-form");
const logoutButton = logoutForm.querySelector("button");
const csrfField = document.querySelector("#logout-csrf");
const statusMessage = document.querySelector("#account-status");
const verifiedBadge = document.querySelector("#washu-verified");

async function loadAccount() {
    const options = {
        headers: { Accept: "application/json" },
        cache: "no-store",
        redirect: "manual",
    };

    try {
        const session = await fetch("/api/users/me", options);

        if (session.type === "opaqueredirect" || session.status === 401) {
            return;
        }
        if (!session.ok) {
            throw new Error("Could not check session");
        }

        const { email, washuEmailVerified } = await session.json();
        if (verifiedBadge) verifiedBadge.hidden = !washuEmailVerified;
        guestActions.hidden = true;
        logoutForm.hidden = false;
        I18n.setText(statusMessage, "Signed in as {email}.", { email });

        const tokenResponse = await fetch("/api/users/csrf", options);
        if (!tokenResponse.ok) {
            throw new Error("Could not load sign-out token");
        }

        const { parameterName, headerName, token } = await tokenResponse.json();
        if (!parameterName || !headerName || !token) {
            throw new Error("Invalid sign-out token");
        }

        csrfField.name = parameterName;
        csrfField.value = token;
        logoutButton.disabled = false;
    } catch {
        I18n.setText(statusMessage, logoutForm.hidden
            ? "Could not check your session. Reload the page to try again."
            : "Could not prepare sign-out. Reload the page to try again.");
    }
}

window.addEventListener("pageshow", (event) => {
    if (event.persisted) {
        window.location.reload();
    }
});

loadAccount();

})();
