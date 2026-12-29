import { createRichEditor } from './rich-editor.js';
import { request, loadFlairs, boardName, flairOptions, errorText } from './forum-api.js';

const form = document.querySelector('#post-form');
const editor = createRichEditor(form);
const status = document.querySelector('#compose-status');
const retry = document.querySelector('#retry-compose');
const initialBoard = new URLSearchParams(location.search).get('board') || 'general';
let boards = [], flairs = [], allowed = [];
let saving = false;

function renderFlairs() {
    const choices = flairs.filter(f => f.board === form.elements.board.value && allowed.includes(f.code)).map(f => f.code);
    const selected = choices.includes(form.elements.flair.value) ? form.elements.flair.value : choices[0];
    flairOptions(form.elements.flair, choices, selected);
    document.querySelector('#save-post').disabled = saving || !choices.length || editor.isUploading;
    I18n.setText(status, choices.length ? '' : 'You cannot publish to this board. Choose another board.');
}

function render() {
    const selected = form.elements.board.value || (boards.some(b => b.slug === initialBoard) ? initialBoard : 'general');
    form.elements.board.replaceChildren(...boards.map(b => new Option(boardName(b), b.slug)));
    form.elements.board.value = selected;
    if (!form.elements.board.value) form.elements.board.selectedIndex = 0;
    renderFlairs();
}

async function load() {
    retry.hidden = true;
    try {
        const results = await Promise.all([request('/api/boards'), loadFlairs(), request('/api/boards/all/posts')]);
        boards = results[0]; flairs = results[1]; allowed = results[2].allowedFlairs;
        form.hidden = false;
        render();
    } catch (error) {
        I18n.setText(status, errorText(error));
        retry.hidden = false;
    }
}
form.elements.board.addEventListener('change', renderFlairs);
window.addEventListener('languagechange', () => { if (boards.length) render(); });
retry.addEventListener('click', load);
document.querySelector('#cancel-post').addEventListener('click', () => {
    location.assign(`/forum.html?tab=${encodeURIComponent(form.elements.board.value || 'all')}`);
});
form.addEventListener('submit', async event => {
    event.preventDefault();
    if (saving || editor.isUploading || !allowed.includes(form.elements.flair.value)) return;
    const input = editor.value();
    const feedback = document.querySelector('#editor-status');
    if (!input) { I18n.setText(feedback, errorText({status: 400})); return; }
    input.flair = form.elements.flair.value;
    const board = form.elements.board.value;
    saving = true;
    editor.setBusy(true);
    form.elements.board.disabled = true;
    form.elements.flair.disabled = true;
    I18n.setText(feedback, 'Saving…');
    try {
        const post = await request(`/api/boards/${encodeURIComponent(board)}/posts`, 'POST', input);
        location.assign(`/post.html?id=${post.id}`);
    } catch (error) { I18n.setText(feedback, errorText(error)); }
    finally {
        saving = false;
        editor.setBusy(false);
        form.elements.board.disabled = false;
        form.elements.flair.disabled = false;
        renderFlairs();
    }
});
load();
