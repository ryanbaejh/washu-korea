import { loadFlairs, request, errorText, boardName, renderBoardTabs, flairName, flairOptions } from "./forum-api.js";

const params = new URLSearchParams(location.search);
const slug = params.get("tab") || params.get("slug") || "all";
const status = document.querySelector("#post-status");
const list = document.querySelector("#post-list");
const write = document.querySelector("#write-post");
const retry = document.querySelector("#retry-posts");
const previous = document.querySelector("#previous-page");
const next = document.querySelector("#next-page");
let page = Number(params.get("page") || 0);
if (!Number.isInteger(page) || page < 0 || page > 1000000) page = 0;
let data;
let loading = false;
let boards = [];
let flairs = [];
let flair = params.get("flair") || "";
const filter = document.querySelector("#flair-filter");
filter.addEventListener("change", () => { flair = filter.value; page = 0; load(); });

function render() {
    renderBoardTabs(boards, slug);
    if (!data) return;
    document.querySelector("#board-title").textContent = boardName(data.board);
    document.querySelector("#board-description").textContent =
        (I18n.language === "ko" ? data.board.descriptionKo : data.board.descriptionEn) || "";
    document.title = `${boardName(data.board)} | ${I18n.t("Forum")}`;
    write.hidden = !data.canCreate;
    flairOptions(filter, flairs.filter(f => slug === "all" || f.board === slug).map(f => f.code), flair, true);
    document.querySelector("#sign-in-to-post").hidden = data.canCreate || slug === "announcements";
    document.querySelector("#read-only-board").hidden = true;
    I18n.setText(document.querySelector("#post-count"), "{count} posts", { count: data.totalElements });
    const dateFormat = new Intl.DateTimeFormat(I18n.language, { year: "numeric", month: "2-digit", day: "2-digit" });
    list.replaceChildren(...data.posts.map((post, index) => {
        const row = document.createElement("tr");
        const number = document.createElement("td");
        number.className = "post-number";
        number.textContent = data.totalElements - page * 20 - index;
        const title = document.createElement("td");
        title.className = "post-subject";
        const link = document.createElement("a");
        link.href = `/post.html?id=${post.id}`;
        link.textContent = `[${flairName(post.flair)}] ${post.title}`;
        title.append(link);
        const author = document.createElement("td");
        author.className = "post-author";
        const profile = document.createElement("a"); profile.href = `/member.html?id=${post.authorId}`; profile.textContent = post.authorName || I18n.t("Member"); author.append(profile);
        const date = document.createElement("td");
        date.className = "post-date";
        const time = document.createElement("time");
        time.dateTime = post.createdAt;
        time.textContent = dateFormat.format(new Date(post.createdAt));
        date.append(time);
        row.append(number, title, author, date);
        return row;
    }));
    previous.disabled = loading || page === 0;
    next.disabled = loading || page + 1 >= data.totalPages;
    I18n.setText(document.querySelector("#page-number"), "Page {page} of {pages}", {
        page: page + 1, pages: Math.max(page + 1, data.totalPages),
    });
}

async function load() {
    loading = true;
    previous.disabled = next.disabled = true;
    retry.hidden = true;
    list.setAttribute("aria-busy", "true");
    I18n.setText(status, "Loading posts…");
    try {
        data = await request(`/api/boards/${encodeURIComponent(slug)}/posts?page=${page}${flair ? `&flair=${encodeURIComponent(flair)}` : ""}`);
        if (page > 0 && !data.posts.length) {
            page = Math.max(0, data.totalPages - 1);
            data = await request(`/api/boards/${encodeURIComponent(slug)}/posts?page=${page}${flair ? `&flair=${encodeURIComponent(flair)}` : ""}`);
        }
        history.replaceState(null, "", `${location.pathname}?tab=${encodeURIComponent(slug)}&page=${page}&flair=${encodeURIComponent(flair)}`);
        I18n.setText(status, data.posts.length ? "" : "No posts yet.");
    } catch (error) {
        I18n.setText(status, errorText(error));
        retry.hidden = false;
    } finally {
        loading = false;
        list.setAttribute("aria-busy", "false");
        render();
    }
}

write.addEventListener("click", () => location.assign(`/new-post.html?board=${encodeURIComponent(slug === "all" ? "general" : slug)}`));
previous.addEventListener("click", () => { if (!loading && page > 0) { page--; load(); } });
next.addEventListener("click", () => { if (!loading && data && page + 1 < data.totalPages) { page++; load(); } });
retry.addEventListener("click", load);
window.addEventListener("languagechange", render);
window.addEventListener("pageshow", event => { if (event.persisted) load(); });
request("/api/boards").then(result => { boards = result; render(); }).catch(() => {
    // The feed remains usable if loading board navigation fails independently.
    if (data) { boards = [data.board]; render(); }
});
loadFlairs().then(result => { flairs = result; load(); }).catch(() => load());
