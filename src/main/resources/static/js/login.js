const form = document.querySelector("#login-form");
const submitButton = form.querySelector("button[type=submit]");
const csrfField = document.querySelector("#login-csrf");
const statusMessage = document.querySelector("#login-status");
const parameters = new URLSearchParams(window.location.search);

function showStatus(message, result, values = {}) {
    I18n.setText(statusMessage, message, values);
    statusMessage.dataset.result = result;
}

async function prepareLoginForm() {
    const response = await fetch("/api/users/csrf", {
        headers: { Accept: "application/json" },
        cache: "no-store",
    });

    if (!response.ok || response.redirected) {
        throw new Error("CSRF token unavailable");
    }

    const { parameterName, token } = await response.json();
    if (!parameterName || !token) {
        throw new Error("Invalid CSRF response");
    }

    csrfField.name = parameterName;
    csrfField.value = token;
    submitButton.disabled = false;
}

async function confirmLogin() {
    const response = await fetch("/api/users/me", {
        headers: { Accept: "application/json" },
        cache: "no-store",
    });

    if (!response.ok || response.redirected) {
        return false;
    }

    const { email } = await response.json();
    if (!email) {
        return false;
    }

    form.style.display = "none";
    showStatus("Signed in as {email}.", "success", { email });
    return true;
}

async function initializeLogin() {
    if (parameters.has("error")) {
        showStatus("Invalid email or password.", "error");
    }

    if (parameters.has("success")) {
        try {
            if (await confirmLogin()) {
                return;
            }
        } catch {
            // A failed session check still lets the visitor try signing in again.
        }

        showStatus("Could not confirm your session. Sign in again.", "error");
    }

    try {
        await prepareLoginForm();
    } catch {
        showStatus("Could not prepare sign-in. Reload the page to try again.", "error");
    }
}

initializeLogin();
