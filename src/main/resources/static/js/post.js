import { createRichEditor, renderRichContent, renderAttachments } from "./rich-editor.js";
import { loadFlairs, request, errorText, boardName, renderBoardTabs, postMeta, flairName, flairOptions } from "./forum-api.js";

const id = new URLSearchParams(location.search).get("id");
const status = document.querySelector("#post-status");
const article = document.querySelector("#post-detail");
const form = document.querySelector("#post-form");
const richEditor = createRichEditor(form);
const actions = document.querySelector("#post-actions");
const retry = document.querySelector("#retry-posts");
let post;
let busy = false;
let boards = [];

function render() {
    renderBoardTabs(boards, post?.board.slug);
    if (!post) return;
    const back = document.querySelector("#back-to-board");
    back.href = `/forum.html?tab=${encodeURIComponent(post.board.slug)}`;
    back.textContent = boardName(post.board);
    document.querySelector("#post-title").textContent = `[${flairName(post.flair)}] ${post.title}`;
    renderRichContent(document.querySelector("#post-content"), post);
    renderAttachments(document.querySelector("#post-attachments"), post.attachments || []);
    const meta = document.querySelector("#post-meta"); meta.textContent = postMeta(post);
    const profileLink = document.createElement("a"); profileLink.href = `/member.html?id=${post.authorId}`; profileLink.textContent = post.authorName || I18n.t("Member"); meta.prepend(profileLink, " · ");
    document.title = `${post.title} | ${I18n.t("Forum")}`;
    actions.hidden = !post.canEdit && !post.canDelete;
    document.querySelector("#edit-post").hidden = !post.canEdit;
    document.querySelector("#delete-post").hidden = !post.canDelete;
    flairOptions(form.elements.flair, post.allowedFlairs, form.hidden ? post.flair : form.elements.flair.value);
    article.hidden = false;
}

async function load() {
    retry.hidden = true;
    I18n.setText(status, "Loading post…");
    try {
        if (!id || !/^[1-9][0-9]*$/.test(id)) throw { status: 404 };
        post = await request(`/api/posts/${id}`);
        render();
        I18n.setText(status, "");
    } catch (error) {
        post = null;
        article.hidden = form.hidden = actions.hidden = true;
        I18n.setText(status, errorText(error));
        retry.hidden = error.status === 404;
    }
}

document.querySelector("#edit-post").addEventListener("click", () => {
    if (busy || richEditor.isUploading || !post?.canEdit) return;
    form.elements.title.value = post.title;
    richEditor.setContent(post);
    form.elements.flair.value = post.flair;
    form.hidden = false;
    form.elements.title.focus();
});
document.querySelector("#cancel-post").addEventListener("click", () => {
    if (!busy && !richEditor.isUploading) { form.hidden = true; document.querySelector("#edit-post").focus(); }
});
function setBusy(value) {
    busy = value;
    richEditor.setBusy(value);
    for (const button of document.querySelectorAll("#post-actions button, #post-form button")) button.disabled = value;
}
form.addEventListener("submit", async event => {
    event.preventDefault();
    if (busy || richEditor.isUploading) return;
    const input = richEditor.value();
    const feedback = document.querySelector("#editor-status");
    if (!input) { I18n.setText(feedback, errorText({ status: 400 })); return; }
    input.flair = form.elements.flair.value;
    setBusy(true);
    I18n.setText(feedback, "Saving…");
    try {
        await request(`/api/posts/${id}`, "PUT", input);
        form.hidden = true;
        I18n.setText(feedback, "");
        await load();
        if (post) I18n.setText(status, "Post updated.");
    } catch (error) { I18n.setText(feedback, errorText(error)); }
    finally { setBusy(false); }
});
document.querySelector("#delete-post").addEventListener("click", async () => {
    if (busy || richEditor.isUploading || !post?.canDelete || !confirm(I18n.t("Delete this post? It will be removed from the board."))) return;
    setBusy(true);
    I18n.setText(status, "Deleting post…");
    try {
        await request(`/api/posts/${id}`, "DELETE");
        location.assign(`/forum.html?tab=${encodeURIComponent(post.board.slug)}`);
    } catch (error) { I18n.setText(status, errorText(error)); setBusy(false); }
});
retry.addEventListener("click", load);
window.addEventListener("languagechange", render);
window.addEventListener("pageshow", event => { if (event.persisted) load(); });
request("/api/boards").then(result => { boards = result; render(); }).catch(() => {});
loadFlairs().finally(load);
