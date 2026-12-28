import { Editor, StarterKit, Image, TextStyle, Color, FontFamily, FontSize, TextAlign, DOMPurify } from "./vendor/tiptap.js";
import { errorText } from "./forum-api.js";

const MAX_FILE_SIZE = 10 * 1024 * 1024;
const FILE_ACCEPT = ".png,.jpg,.jpeg,.pdf,.txt,.csv,.docx,.xlsx,.pptx,.zip";

export function renderRichContent(element, post) {
    element.classList.toggle("rich-content", post.contentFormat === "HTML");
    if (post.contentFormat === "HTML") {
        // The server sanitizes on save; keep a browser-side safeguard as well.
        element.innerHTML = DOMPurify.sanitize(post.content, {
            ALLOWED_TAGS: ["p", "br", "h2", "h3", "strong", "em", "u", "s", "ul", "ol", "li", "blockquote", "pre", "code", "hr", "a", "span", "img"],
            ALLOWED_ATTR: ["href", "rel", "src", "alt", "title", "style", "loading"],
        });
    } else element.textContent = post.content;
}

export function renderAttachments(element, attachments) {
    element.replaceChildren(...attachments.map(file => {
        const row = document.createElement("li");
        const link = document.createElement("a");
        link.href = file.url;
        link.textContent = `${file.name} (${Math.ceil(file.size / 1024)} KB)`;
        row.append(link);
        return row;
    }));
    element.hidden = !attachments.length;
}

export function createRichEditor(form) {
    const host = form.querySelector(".rich-editor-host");
    const toolbar = document.createElement("div");
    toolbar.className = "rich-toolbar";
    toolbar.setAttribute("role", "toolbar");
    const body = document.createElement("div");
    body.className = "rich-editor-body";
    const attached = document.createElement("ul");
    attached.className = "editor-attachments";
    const feedback = document.createElement("p");
    feedback.className = "upload-feedback";
    feedback.setAttribute("role", "status");
    const hint = document.createElement("p");
    hint.className = "upload-hint";
    host.append(toolbar, body, attached, feedback, hint);
    let files = [];
    let busy = false;
    let uploading = false;
    const controls = [];
    const localized = [];
    const buttons = [];

    const editor = new Editor({
        element: body,
        extensions: [
            StarterKit.configure({ heading: { levels: [2, 3] }, link: { openOnClick: false, autolink: true } }),
            Image.configure({ allowBase64: false }),
            TextStyle, Color, FontFamily, FontSize,
            TextAlign.configure({ types: ["heading", "paragraph"], alignments: ["left", "center", "right"] }),
        ],
        editorProps: {
            attributes: { role: "textbox", "aria-multiline": "true", "aria-label": I18n.t("Content") },
            handlePaste(view, event) {
                const items = [...(event.clipboardData?.files || [])];
                if (!items.length) return false;
                event.preventDefault(); upload(items); return true;
            },
            handleDrop(view, event) {
                const items = [...(event.dataTransfer?.files || [])];
                if (!items.length) return false;
                event.preventDefault();
                const position = view.posAtCoords({ left: event.clientX, top: event.clientY });
                if (position) editor.commands.setTextSelection(position.pos);
                upload(items); return true;
            },
        },
        onSelectionUpdate: () => updateButtons(),
        onTransaction: () => updateButtons(),
    });

    function button(label, text, action, active) {
        const control = document.createElement("button");
        control.type = "button";
        control.textContent = text || I18n.t(label);
        control.addEventListener("click", action);
        toolbar.append(control);
        controls.push(control);
        localized.push(() => {
            control.title = I18n.t(label);
            control.setAttribute("aria-label", I18n.t(label));
            if (!text) control.textContent = I18n.t(label);
        });
        if (active) buttons.push({ control, active });
        return control;
    }
    function select(label, choices, action) {
        const control = document.createElement("select");
        for (const [value, name] of choices) {
            const option = document.createElement("option");
            option.value = value;
            localized.push(() => { option.textContent = I18n.t(name); });
            control.append(option);
        }
        localized.push(() => { control.setAttribute("aria-label", I18n.t(label)); control.title = I18n.t(label); });
        control.addEventListener("change", () => action(control.value));
        toolbar.append(control); controls.push(control);
        return control;
    }
    const block = select("Text style", [["paragraph", "Paragraph"], ["2", "Heading 2"], ["3", "Heading 3"]], value => {
        const chain = editor.chain().focus();
        (value === "paragraph" ? chain.setParagraph() : chain.setHeading({ level: Number(value) })).run();
    });
    const font = select("Font", [["sans-serif", "Sans serif"], ["serif", "Serif"], ["monospace", "Monospace"]],
        value => editor.chain().focus().setFontFamily(value).run());
    const size = select("Font size", [["14px", "14px"], ["12px", "12px"], ["16px", "16px"], ["18px", "18px"], ["24px", "24px"]],
        value => editor.chain().focus().setFontSize(value).run());
    button("Bold", "B", () => editor.chain().focus().toggleBold().run(), () => editor.isActive("bold"));
    button("Italic", "I", () => editor.chain().focus().toggleItalic().run(), () => editor.isActive("italic"));
    button("Underline", "U", () => editor.chain().focus().toggleUnderline().run(), () => editor.isActive("underline"));
    button("Strikethrough", "S̶", () => editor.chain().focus().toggleStrike().run(), () => editor.isActive("strike"));
    select("Text color", [["#262b33", "Default color"], ["#ba0c2f", "Red"], ["#215732", "Green"], ["#1756a9", "Blue"]],
        value => editor.chain().focus().setColor(value).run());
    button("Bullet list", "•", () => editor.chain().focus().toggleBulletList().run(), () => editor.isActive("bulletList"));
    button("Numbered list", "1.", () => editor.chain().focus().toggleOrderedList().run(), () => editor.isActive("orderedList"));
    button("Quote", "❝", () => editor.chain().focus().toggleBlockquote().run(), () => editor.isActive("blockquote"));
    select("Alignment", [["left", "Left"], ["center", "Center"], ["right", "Right"]],
        value => editor.chain().focus().setTextAlign(value).run());
    button("Link", null, () => {
        const value = prompt(I18n.t("Enter a link URL. Leave blank to remove the link."), editor.getAttributes("link").href || "https://");
        if (value === null) return;
        if (!value.trim()) { editor.chain().focus().extendMarkRange("link").unsetLink().run(); return; }
        if (!/^(https?:\/\/|mailto:)/i.test(value.trim())) {
            I18n.setText(feedback, "Use an http, https, or mailto link."); return;
        }
        editor.chain().focus().extendMarkRange("link").setLink({ href: value.trim() }).run();
    }, () => editor.isActive("link"));
    button("Clear formatting", "Tx", () => editor.chain().focus().unsetAllMarks().clearNodes().run());
    button("Undo", "↶", () => editor.chain().focus().undo().run());
    button("Redo", "↷", () => editor.chain().focus().redo().run());
    for (const [label, accept] of [["Upload image", ".png,.jpg,.jpeg"], ["Attach file", FILE_ACCEPT]]) {
        const input = document.createElement("input");
        input.type = "file"; input.accept = accept; input.multiple = true; input.hidden = true;
        input.addEventListener("change", () => { upload([...input.files]); input.value = ""; });
        host.append(input);
        button(label, null, () => input.click());
    }

    function updateButtons() {
        for (const { control, active } of buttons) control.setAttribute("aria-pressed", String(active()));
        // Initialization can emit a transaction before all controls exist.
    }
    function renderFiles() {
        attached.replaceChildren(...files.map(file => {
            const item = document.createElement("li");
            const name = document.createElement("span");
            name.textContent = `${file.name} (${Math.ceil(file.size / 1024)} KB)`;
            const remove = document.createElement("button");
            remove.type = "button"; remove.textContent = I18n.t("Remove file"); remove.disabled = busy || uploading;
            remove.addEventListener("click", () => { files = files.filter(item => item.id !== file.id); renderFiles(); });
            item.append(name, remove); return item;
        }));
    }
    function setBusy(value) {
        busy = value;
        for (const control of controls) control.disabled = busy || uploading;
        editor.setEditable(!busy && !uploading);
        const save = form.querySelector("#save-post");
        save.disabled = busy || uploading;
        renderFiles();
    }
    async function upload(selected) {
        if (busy || uploading) return;
        const imageIds = new Set();
        editor.state.doc.descendants(node => { if (node.type.name === "image") imageIds.add(node.attrs.src); });
        if (files.length + imageIds.size + selected.length > 10) {
            I18n.setText(feedback, "A post can contain up to 10 images and files."); return;
        }
        uploading = true; setBusy(false);
        I18n.setText(feedback, "Uploading…");
        try {
            for (const file of selected) {
                if (!file.size || file.size > MAX_FILE_SIZE) throw { status: 413 };
                const tokenResponse = await fetch("/api/users/csrf", { cache: "no-store", redirect: "manual" });
                if (!tokenResponse.ok) throw { status: 401 };
                const { headerName, token } = await tokenResponse.json();
                const payload = new FormData(); payload.append("file", file);
                const response = await fetch("/api/uploads", { method: "POST", headers: { [headerName]: token }, body: payload, redirect: "manual" });
                if (!response.ok) throw { status: response.type === "opaqueredirect" ? 401 : response.status };
                const uploaded = await response.json();
                if (uploaded.image) editor.chain().focus().setImage({ src: uploaded.url, alt: uploaded.name }).run();
                else files.push(uploaded);
                renderFiles();
            }
            I18n.setText(feedback, "Upload complete. Publish or save the post to share it.");
        } catch (error) { I18n.setText(feedback, errorText(error)); }
        finally { uploading = false; setBusy(false); }
    }
    function localize() {
        toolbar.setAttribute("aria-label", I18n.t("Text formatting"));
        for (const apply of localized) apply();
        editor.view.dom.setAttribute("aria-label", I18n.t("Content"));
        hint.textContent = I18n.t("Up to 10 images/files, 10 MB each. Images: PNG/JPEG. Files: PDF, TXT, CSV, DOCX, XLSX, PPTX, ZIP. You can also paste or drop files.");
        renderFiles(); updateButtons();
    }
    editor.on("selectionUpdate", () => {
        block.value = editor.isActive("heading", { level: 2 }) ? "2" : editor.isActive("heading", { level: 3 }) ? "3" : "paragraph";
        font.value = editor.getAttributes("textStyle").fontFamily || "sans-serif";
        size.value = editor.getAttributes("textStyle").fontSize || "14px";
    });
    window.addEventListener("languagechange", localize);
    localize();
    return {
        setBusy,
        get isUploading() { return uploading; },
        setContent(post) {
            files = [...(post.attachments || [])];
            const content = post.contentFormat === "HTML" ? DOMPurify.sanitize(post.content) : {
                type: "doc", content: post.content.split(/\r?\n/).map(text => ({ type: "paragraph", content: text ? [{ type: "text", text }] : [] })),
            };
            editor.commands.setContent(content);
            I18n.setText(feedback, ""); renderFiles();
        },
        value() {
            const title = form.elements.title.value.trim();
            const text = editor.getText().trim();
            const images = [];
            editor.state.doc.descendants(node => { if (node.type.name === "image") images.push(node.attrs.src); });
            if (!title || title.length > 200 || text.length > 20000 || (!text && !images.length && !files.length)) return null;
            return { title, content: editor.getHTML(), contentFormat: "HTML", attachmentIds: files.map(file => file.id) };
        },
    };
}
