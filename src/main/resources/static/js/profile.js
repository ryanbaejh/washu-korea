const affiliations = {
    STUDENT: "Current student",
    ALUMNI: "Alumni",
    FACULTY_STAFF: "Faculty or staff",
    COMMUNITY_MEMBER: "No WashU affiliation",
};

let currentProfile;

function renderProfile() {
    if (!currentProfile) return;
    const profile = currentProfile;
    const month = profile.graduationMonth
        ? new Intl.DateTimeFormat(I18n.language, { month: "long" }).format(new Date(2000, profile.graduationMonth - 1))
        : "";
    const graduation = I18n.language === "ko"
        ? [profile.graduationYear ? `${profile.graduationYear}년` : "", month].filter(Boolean).join(" ")
        : [month, profile.graduationYear].filter(Boolean).join(" ");
    const fields = {
        "display-name": profile.displayName,
        email: profile.email,
        affiliation: I18n.t(affiliations[profile.affiliation] || "Not provided"),
        program: profile.program,
        graduation,
        phone: profile.phoneNumber,
    };
    for (const [id, value] of Object.entries(fields)) {
        document.getElementById(id).textContent = value || I18n.t("Not provided");
    }
}

window.addEventListener("languagechange", renderProfile);

async function loadProfile() {
    const status = document.querySelector("#profile-status");
    try {
        const response = await fetch("/api/users/me/profile", {
            headers: { Accept: "application/json" }, cache: "no-store", redirect: "manual",
        });
        if (response.type === "opaqueredirect" || response.status === 401) {
            window.location.replace("/login.html");
            return;
        }
        if (!response.ok) throw new Error("Profile unavailable");
        currentProfile = await response.json();
        renderProfile();
        document.querySelector(".profile-details").hidden = false;
        status.hidden = true;
    } catch {
        I18n.setText(status, "Could not load your profile. Refresh the page to try again.");
    }
}

window.addEventListener("pageshow", event => {
    if (event.persisted) window.location.reload();
});
loadProfile();

fetch('/api/management/me', {cache: 'no-store'}).then(r => r.ok ? r.json() : null).then(p => {
    if (p) document.querySelector('#admin-link').hidden = p.role === 'MEMBER';
}).catch(() => {});
