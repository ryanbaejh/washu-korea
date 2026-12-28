> Current account, comment, moderation, recovery, and dynamic-flair behavior is documented in [community management](community-management.md). That document supersedes the historical notes below.

# Forum roles and flairs

Posts now have exactly one flair: GENERAL (일반), QUESTION (질문), HOUSING (주거), CAREER (취업), or ANNOUNCEMENT (공지). The default forum view is 전체글, newest first. 공지사항 includes only ANNOUNCEMENT; 자유게시판 includes all other flairs. Both the combined feed and discussion feed support flair filtering.

Accounts have one role: MEMBER (default), ADMIN, or SUPER_ADMIN. Both admin roles can publish announcements and soft-delete any visible post, including another administrator's post. Editing remains author-only. The backend checks the current database role for every privileged operation, including changes to flair; an existing session cannot retain revoked publishing/deletion privileges. Banning and role management APIs/UI are deferred. SUPER_ADMIN has no additional implemented privileges yet.

The editor shows allowed flairs and separate edit/delete capabilities. Existing posts are backfilled at startup: announcement board posts become ANNOUNCEMENT, all others GENERAL. Post IDs, content, attachments and URLs remain intact. The existing board records and board_id remain as compatibility/visibility metadata, automatically derived from flair on every write; clients do not independently choose post membership. Feed classification is based on flair. Hidden/archived board content remains inaccessible, including uploads.

Initial administrators must be assigned by a database operator, since role management is deferred. No account is automatically elevated. After starting the updated application, use a parameterized database update with the intended normalized account email, setting users.role to ADMIN or SUPER_ADMIN. New and existing accounts otherwise default to MEMBER. Do not expose this operation through registration or profile updates.

API: `GET /api/boards/all/posts` provides the combined feed. Existing general/announcements feed routes remain supported, with optional `?flair=HOUSING` (or another enum value). Post create/update accepts `flair`; omitted flair defaults on creation and preserves the current flair on updates. Invalid values are rejected. List/detail responses include flair and allowedFlairs; detail includes separate canEdit and canDelete flags.

Regression coverage in ForumPostIntegrationTests includes restricted flair assignment, editing restrictions, deleting another admin's post, Super Admin deletion, immediate role revocation, and housing filters. These tests require the disposable PostgreSQL configuration described below.

---

The following records the earlier forum implementation and upload details; the role/flair behavior above supersedes references below to read-only announcements or unimplemented tags.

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

The board names/descriptions come from PostgreSQL. The page selects the English or Korean fields using the existing language preference. Other interface text comes from `js/i18n.js`. New posts use Tiptap rich-text editing; legacy plain-text posts remain readable and editable. Loading, empty, and error states are translated; failed loads have a retry button.

## Scope and next milestone

Board feeds show 20 posts per page, newest first, with profile display names and timestamps. Titles are limited to 200 characters and body text to 20,000. Posts may also contain only images or attachments with a title. New content uses `content_format = HTML`; the backend sanitizes supported HTML tags and formatting through jsoup, and the frontend uses DOMPurify when displaying it. Existing null/TEXT records are treated literally. Content is never translated. All writes require a signed-in active account and CSRF protection. The backend enforces authorship for editing/deleting, independently of the buttons displayed in the browser. Deletion changes status to `DELETED`; deleted posts and their uploads disappear from public access. Posts in inactive boards are also unavailable.

The post schema is mapped with JPA; the service uses parameterized SQL for profile joins and mutations. It maintains timestamps and locks a post while checking ownership and updating/deleting it.

Announcements remain read-only until role-based publishing is implemented. Comments, tags, search, and administrative board management follow later.

## Rich editor and uploads

The locally bundled Tiptap editor supports headings, font family/size/color, bold/italic/underline/strikethrough, lists, quotes, alignment, links, and undo/redo. Toolbar labels follow the English/Korean switch. Use Upload image / Attach file, or paste/drop files. PNG and JPEG images are inserted into the body. PDF, UTF-8 TXT/CSV, DOCX, XLSX, PPTX, and ZIP files appear as download attachments.

Limits: 10 images/files per post, 10 MB per file, 16 million decoded image pixels, and 100 MB of stored uploads per account. Images are decoded and re-encoded before storage. Files are type-checked and served as downloads with `nosniff`; uploads are not served as arbitrary executable HTML.

`post_uploads` stores metadata and references to the uploader and optional post. Bytes are stored in `uploads/` by default, outside the web root. Configure `UPLOAD_DIRECTORY` for deployment and use persistent storage; include it in backups alongside PostgreSQL. The folder is gitignored.

`POST /api/uploads` accepts multipart `file`. Pending uploads are visible only to their active owner. Saving a post binds its inline images and `attachmentIds` in the same database transaction, checking ownership, type, count, and that an upload is not already bound to another post. Published uploads follow post/board visibility. Removing an upload from a post makes it private again. Abandoned/unbound uploads expire after 24 hours via hourly cleanup; uploads on soft-deleted posts remain stored but inaccessible. Pending uploads can also be discarded through `DELETE /api/uploads/{id}`.

The editor bundle and third-party notices are committed under `static/js/vendor`, so normal Spring Boot startup needs no Node step. To rebuild after changing editor dependencies: `npm ci`, then `npm run build:editor`. Source exports are in `frontend/editor-vendor.js`; the integration is in `static/js/rich-editor.js`.

The rich-editor bundle was built and the backend compiled. Additional sanitizer/upload regression tests were added but not run; interactive testing is left to the user as requested.

To test manually: sign in, choose Forum → General Discussion → New post, publish a title/content, return to the board to check the listing, then open the post and edit or delete it. Refresh to verify persistence. A different signed-in account must not be able to edit/delete it.

## Verification

`ForumBoardIntegrationTests` uses a real PostgreSQL database and a random HTTP port. It checks public access, initial bilingual records, ordering, visibility, empty results, repeated initialization, preservation of customized board fields, and continued authentication requirements for private data and write requests.

`ForumPostIntegrationTests` exercises actual registration/sign-in, creation, reading, editing, soft deletion, pagination, input limits, CSRF checks, disabled accounts, hidden boards, and rejection of another member's edit/delete requests. Automated tests passed; the browser walkthrough was stopped at the user's request before creating a post.

The integration test runs only when `FORUM_TEST_DATABASE_URL` points to a disposable database named `washu_forum_test_...` on `127.0.0.1:5432`. It modifies that test database. For a full `mvnw.cmd test` run, set `SPRING_DATASOURCE_URL` to the same disposable URL so the existing context test uses it too. Existing local datasource credentials are reused. Remove the disposable database after the run.
