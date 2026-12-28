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
    I18n.setText(codeStatus, "");
    I18n.setText(statusMessage, "");
}

affiliation.addEventListener("change", updateVerification);
email.addEventListener("input", updateVerification);
updateVerification();

sendButton.addEventListener("click", async () => {
    if (!email.reportValidity()) return;
    sendButton.disabled = true;
    I18n.setText(statusMessage, "");
    I18n.setText(codeStatus, "Sending code…");
    delete codeStatus.dataset.result;
    try {
        const response = await post("/api/users/email-verification/code", { email: email.value });
        const result = await response.json();
        I18n.setText(codeStatus, I18n.serverMessage(result.message, "Check your email address and try again."));
        codeStatus.dataset.result = response.ok ? "success" : "error";
        if (response.ok) code.focus();
    } catch {
        I18n.setText(codeStatus, "Could not request a code. Please try again.");
    } finally {
        sendButton.disabled = false;
    }
});

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const { email, password, affiliation } = form.elements;

    const passwordLength = [...password.value].length;
    if (passwordLength < 15 || passwordLength > 128) {
        statusMessage.textContent = I18n.language === "ko" ? "비밀번호는 15~128자여야 합니다." : "Use a password of 15–128 characters.";
        return;
    }
    submitButton.disabled = true;
    I18n.setText(statusMessage, "Creating account…");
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
            I18n.setText(statusMessage, "Account created.");
        } else {
            statusMessage.dataset.result = "error";

            if (response.status === 400 || response.status === 409) {
                const error = await response.json().catch(() => null);
                I18n.setText(statusMessage, I18n.serverMessage(error?.message, "Check your email, password, and affiliation, then try again."));
            } else {
                I18n.setText(statusMessage, "Registration failed. Please try again later.");
            }
        }
    } catch {
        statusMessage.dataset.result = "error";
        I18n.setText(statusMessage, "Could not complete the request. Please try again.");
    } finally {
        submitButton.disabled = false;
    }
});

submitButton.disabled = false;
