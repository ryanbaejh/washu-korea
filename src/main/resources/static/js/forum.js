(() => {
    const list = document.querySelector("#board-list");
    const status = document.querySelector("#forum-status");
    const retry = document.querySelector("#retry-boards");
    let boards = [];

    function renderBoards() {
        const korean = I18n.language === "ko";
        const rows = boards.map(board => {
            const row = document.createElement("li");
            const heading = document.createElement("h2");
            const description = document.createElement("p");
            const link = document.createElement("a");
            link.href = `/board.html?slug=${encodeURIComponent(board.slug)}`;
            link.textContent = korean ? board.nameKo : board.nameEn;
            heading.append(link);
            description.textContent = (korean ? board.descriptionKo : board.descriptionEn) || "";
            row.append(heading, description);
            return row;
        });
        list.replaceChildren(...rows);
    }

    async function loadBoards() {
        retry.hidden = true;
        list.setAttribute("aria-busy", "true");
        I18n.setText(status, "Loading boards…");
        try {
            const response = await fetch("/api/boards", {
                headers: { Accept: "application/json" }, cache: "no-store",
            });
            if (!response.ok || response.redirected) throw new Error("Boards unavailable");
            const result = await response.json();
            if (!Array.isArray(result)) throw new Error("Invalid board list");
            boards = result;
            renderBoards();
            I18n.setText(status, boards.length ? "" : "No boards are available yet.");
        } catch {
            I18n.setText(status, "Could not load the boards. Please try again.");
            retry.hidden = false;
        } finally {
            list.setAttribute("aria-busy", "false");
        }
    }

    retry.addEventListener("click", loadBoards);
    window.addEventListener("languagechange", renderBoards);
    loadBoards();
})();
