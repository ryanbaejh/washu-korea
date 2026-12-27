import { post } from "./signup-api.js";

const form = document.querySelector("#registration-form");
const submitButton = form.querySelector("button[type=submit]");
const statusMessage = document.querySelector("#registration-status");

const verification = document.querySelector("#verification");
const codeStatus = document.querySelector("#code-status");
const sendButton = document.querySelector("#send-code");
const { affiliation, email, code } = form.elements;

function updateVerification() {
    const required = Boolean(affiliation.value) && affiliation.value !== "COMMUNITY_MEMBER";
    verification.hidden = !required;
    code.disabled = !required;
    code.required = required;
    code.value = "";
    codeStatus.textContent = "";
    statusMessage.textContent = "";
}

affiliation.addEventListener("change", updateVerification);
email.addEventListener("input", updateVerification);
updateVerification();

sendButton.addEventListener("click", async () => {
    if (!email.reportValidity()) return;
    sendButton.disabled = true;
    statusMessage.textContent = "";
    codeStatus.textContent = "Sending code…";
    delete codeStatus.dataset.result;
    try {
        const response = await post("/api/users/email-verification/code", { email: email.value });
        const result = await response.json();
        codeStatus.textContent = result.message || "Check your email address and try again.";
        codeStatus.dataset.result = response.ok ? "success" : "error";
        if (response.ok) code.focus();
    } catch {
        codeStatus.textContent = "Could not request a code. Please try again.";
    } finally {
        sendButton.disabled = false;
    }
});

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const { email, password, affiliation } = form.elements;

    submitButton.disabled = true;
    statusMessage.textContent = "Creating account…";
    delete statusMessage.dataset.result;

    try {
        const response = await post("/api/users/register", {
            displayName: form.elements.displayName.value.trim(),
            email: email.value, password: password.value, affiliation: affiliation.value,
            code: code.disabled ? null : code.value,
        });

        if (response.status === 201) {
            const { profileStep } = await response.json();
            form.reset();
            if (profileStep) {
                window.location.replace("/signup-profile.html#" + profileStep);
                return;
            }
            updateVerification();
            statusMessage.dataset.result = "success";
            statusMessage.textContent = "Account created.";
        } else {
            statusMessage.dataset.result = "error";

            if (response.status === 400 || response.status === 409) {
                const error = await response.json().catch(() => null);
                statusMessage.textContent = error?.message
                    || "Check your email, password, and affiliation, then try again.";
            } else {
                statusMessage.textContent =
                    "Registration failed. Try an unused email or check the Spring Boot log.";
            }
        }
    } catch {
        statusMessage.dataset.result = "error";
        statusMessage.textContent = "Could not complete the request. Check that Spring Boot is running and try again.";
    } finally {
        submitButton.disabled = false;
    }
});

submitButton.disabled = false;
