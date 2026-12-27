import { post } from "./signup-api.js";

const form = document.querySelector("#academic-details");
const save = form.querySelector("button");
const status = document.querySelector("#registration-status");
const token = window.location.hash.slice(1);

if (token) {
    save.disabled = false;
} else {
    window.location.replace("/login.html");
}

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    save.disabled = true;
    I18n.setText(status, "Saving…");
    try {
        const { program, graduationMonth, graduationYear } = form.elements;
        const response = await post("/api/users/registration-profile", {
            token,
            program: program.value.trim() || null,
            graduationMonth: graduationMonth.value ? Number(graduationMonth.value) : null,
            graduationYear: graduationYear.value ? Number(graduationYear.value) : null,
        });
        if (response.status === 204) {
            window.location.replace("/login.html");
            return;
        }
        I18n.setText(status, response.status === 403
            ? "This signup step has expired. Your account is ready. Choose Skip to sign in."
            : "Could not save your details. Check the fields and try again.");
    } catch {
        I18n.setText(status, "Could not reach the server. Try again or skip to sign in.");
    } finally {
        save.disabled = false;
    }
});
