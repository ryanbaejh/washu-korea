export async function request(path, method = "GET", data) {
    const headers = { Accept: "application/json" };
    if (method !== "GET") {
        const response = await fetch("/api/users/csrf", { cache: "no-store", redirect: "manual" });
        if (!response.ok) throw Object.assign(new Error("Session unavailable"), { status: 401 });
        const { headerName, token } = await response.json();
        headers[headerName] = token;
        headers["Content-Type"] = "application/json";
    }
    const response = await fetch(path, {
        method, headers, cache: "no-store", redirect: "manual",
        body: data === undefined ? undefined : JSON.stringify(data),
    });
    if (!response.ok) throw Object.assign(new Error("Request failed"), {
        status: response.type === "opaqueredirect" ? 401 : response.status,
    });
    return response.status === 204 ? null : response.json();
}

export function errorText(error) {
    if (error.status === 401) return "Please sign in again. Your text has been kept on this page.";
    if (error.status === 403) return "You cannot make this change. Check your account or reload the page.";
    if (error.status === 404) return "This board or post is no longer available.";
    if (error.status === 400) return "Enter a title of up to 200 characters and content of up to 20,000 characters.";
    if (error.status === 413) return "Each file must be between 1 byte and 10 MB.";
    if (error.status === 415) return "Unsupported file. Use PNG/JPEG images or PDF, TXT, CSV, DOCX, XLSX, PPTX, ZIP files.";
    if (error.status === 429) return "Your upload storage limit has been reached. Try again after unused uploads expire.";
    return "Could not complete the request. Please try again.";
}

export function boardName(board) {
    return I18n.language === "ko" ? board.nameKo : board.nameEn;
}

export function renderBoardTabs(boards, activeSlug) {
    const tabs = document.querySelector("#board-tabs");
    if (!tabs) return;
    tabs.replaceChildren(...[{ slug: "all", nameEn: "All posts", nameKo: "전체글" }, ...boards.filter(board => board.slug !== "all")].map(board => {
        const link = document.createElement("a");
        link.href = `/forum.html?tab=${encodeURIComponent(board.slug)}`;
        link.textContent = boardName(board);
        if (board.slug === activeSlug) link.setAttribute("aria-current", "page");
        return link;
    }));
}

export function postMeta(post) {
    const date = new Intl.DateTimeFormat(I18n.language, { dateStyle: "medium", timeStyle: "short" });
    const created = date.format(new Date(post.createdAt));
    const edited = post.updatedAt !== post.createdAt
        ? " · " + I18n.t("Edited {date}", { date: date.format(new Date(post.updatedAt)) }) : "";
    return `${post.authorName || I18n.t("Member")} · ${created}${edited}`;
}

let remoteFlairs = [];
export async function loadFlairs() { remoteFlairs = await request("/api/flairs"); return remoteFlairs; }
const flairLabels = { GENERAL: ["General", "일반"], QUESTION: ["Question", "질문"], HOUSING: ["Housing", "주거"], CAREER: ["Career", "취업"], ANNOUNCEMENT: ["Announcement", "공지"] };
export function flairName(flair) { const remote = remoteFlairs.find(f => f.code === flair); if (remote) return I18n.language === "ko" ? remote.name_ko : remote.name_en; return flairLabels[flair]?.[I18n.language === "ko" ? 1 : 0] || flair; }
export function flairOptions(select, flairs, selected, includeAll = false) {
    select.replaceChildren();
    if (includeAll) select.add(new Option(I18n.language === "ko" ? "전체글" : "All posts", ""));
    for (const flair of flairs) select.add(new Option(flairName(flair), flair));
    select.value = selected || (includeAll ? "" : flairs[0]);
    document.querySelectorAll(".flair-label").forEach(label => { label.textContent = label.htmlFor === "flair-filter" ? (I18n.language === "ko" ? "필터" : "Filter") : (I18n.language === "ko" ? "말머리" : "Flair"); });
}
