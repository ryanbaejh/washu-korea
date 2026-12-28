# Forum

Implemented: a public board list at `/forum.html`, board feeds at `/board.html?slug=general`, and individual posts at `/post.html?id=...`. Signed-in members can create, edit, and delete their own 자유게시판 posts. `GET /api/boards` returns active boards in display order, with ID as the tie-breaker. Hidden and archived boards are excluded.

| Slug | English | Korean | Purpose |
| --- | --- | --- | --- |
| `announcements` | Announcements | 공지사항 | Important community news and updates |
| `general` | General Discussion | 자유게시판 | General conversations, information sharing, and questions |

There is no separate 질문게시판. Questions belong in 자유게시판.

## Running locally

Start PostgreSQL using the existing Docker Compose setup, then start or restart `CommunityApplication`. Hibernate creates `forum_boards` and `posts`. The startup initializer inserts the two initial boards if their slugs are missing; it does not overwrite existing names, descriptions, order, or status. It also does not reactivate hidden or archived boards.

The table contains ID, unique slug, English/Korean names and optional descriptions, display order, status (`ACTIVE`, `HIDDEN`, `ARCHIVED`), and creation/update timestamps. These system-created boards do not require a creator account. Creator tracking can be added with administrator board management.

The board names/descriptions come from PostgreSQL. The page selects the English or Korean fields using the existing language preference. Other interface text comes from `js/i18n.js`. Content is rendered as plain text. Loading, empty, and error states are translated; failed loads have a retry button.

## Scope and next milestone

Board feeds show 20 posts per page, newest first, with profile display names and timestamps. Titles are limited to 200 characters and content to 20,000; blank submissions are rejected. Post content is plain text and is never translated or interpreted as HTML. All writes require a signed-in active account and CSRF protection. The backend enforces authorship for editing/deleting, independently of the buttons displayed in the browser. Deletion changes status to `DELETED`; deleted posts disappear from feeds and return 404 at their detail URLs. Posts in inactive boards are also unavailable.

The post schema is mapped with JPA; the service uses parameterized SQL for profile joins and mutations. It maintains timestamps and locks a post while checking ownership and updating/deleting it.

Announcements remain read-only until role-based publishing is implemented. Comments, tags, search, attachments, and administrative board management follow later.

To test manually: sign in, choose Forum → General Discussion → New post, publish a title/content, return to the board to check the listing, then open the post and edit or delete it. Refresh to verify persistence. A different signed-in account must not be able to edit/delete it.

## Verification

`ForumBoardIntegrationTests` uses a real PostgreSQL database and a random HTTP port. It checks public access, initial bilingual records, ordering, visibility, empty results, repeated initialization, preservation of customized board fields, and continued authentication requirements for private data and write requests.

`ForumPostIntegrationTests` exercises actual registration/sign-in, creation, reading, editing, soft deletion, pagination, input limits, CSRF checks, disabled accounts, hidden boards, and rejection of another member's edit/delete requests. Automated tests passed; the browser walkthrough was stopped at the user's request before creating a post.

The integration test runs only when `FORUM_TEST_DATABASE_URL` points to a disposable database named `washu_forum_test_...` on `127.0.0.1:5432`. It modifies that test database. For a full `mvnw.cmd test` run, set `SPRING_DATASOURCE_URL` to the same disposable URL so the existing context test uses it too. Existing local datasource credentials are reused. Remove the disposable database after the run.
