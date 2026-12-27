const affiliations = {
    STUDENT: "Current student",
    ALUMNI: "Alumni",
    FACULTY_STAFF: "Faculty or staff",
    COMMUNITY_MEMBER: "No WashU affiliation",
};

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
        const profile = await response.json();
        const month = profile.graduationMonth
            ? new Intl.DateTimeFormat("en", { month: "long" }).format(new Date(2000, profile.graduationMonth - 1))
            : "";
        const graduation = [month, profile.graduationYear].filter(Boolean).join(" ");
        const fields = {
            "display-name": profile.displayName,
            email: profile.email,
            affiliation: affiliations[profile.affiliation],
            program: profile.program,
            graduation,
        };
        for (const [id, value] of Object.entries(fields)) {
            document.getElementById(id).textContent = value || "Not provided";
        }
        document.querySelector(".profile-details").hidden = false;
        status.hidden = true;
    } catch {
        status.textContent = "Could not load your profile. Refresh the page to try again.";
    }
}

window.addEventListener("pageshow", event => {
    if (event.persisted) window.location.reload();
});
loadProfile();
