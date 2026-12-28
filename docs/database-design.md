# WashU Korean Community Website — Database Design

**Current forum implementation:** See [forum.md](forum.md): one flair per post, filtered feeds, and one MEMBER/ADMIN/SUPER_ADMIN role per account. The board/tag and role join-table proposals below are historical and do not describe the current implementation.

**Status:** Proposed logical design for team review. This document describes the planned backend data model; it is not a record of implemented tables.  
**Target backend:** Java, Spring Boot, Spring Data JPA/Hibernate, PostgreSQL.  
**Frontend:** Not decided. The database and domain model should support either Thymeleaf or a separate client using REST APIs.

## 1. Goals and design choices

The database will support a central resource and community website for Korean students and alumni at Washington University in St. Louis. A club directory is outside the current project scope; KGSA leaders can publish announcements containing links to club-owned pages or group resources.

This design follows the project requirements and prior decisions:

- Use relational tables with explicit foreign keys.
- Keep forum boards as first-class records. A board says where a post belongs; tags describe topics.
- Store events as records linked to an optional forum post so event dates and locations can be queried without parsing post text.
- Use role records and join tables for authorization instead of an `is_admin` flag.
- Store image files in file/object storage; keep their storage keys and metadata in PostgreSQL.
- Prefer archive/hidden status for community content that may already have links or history.
- Treat profiles, directory visibility, and alumni contact availability as opt-in choices that still need team confirmation.

Names and columns below are logical recommendations. Exact Java types, SQL types, ID strategy, and enum mapping should be finalized when defining JPA entities.

## 2. Entity overview

```text
users ──< user_roles >── roles
  │
  ├──< posts >── forum_boards
  │      ├──< post_tags >── tags
  │      ├──< comments
  │      ├──< attachments
  │      └── 0..1 event_details
  │
  ├──< albums ──< photos
  ├──< photos (uploader)

users ── 0..1 public_profiles
users ── 0..1 alumni_profiles (opt-in)
```

`users` represents login accounts. `public_profiles` and `alumni_profiles` hold optional information intended for community display, keeping login credentials separate from directory data.

## 3. Accounts, profiles, and permissions

### `users`

Login identity and account lifecycle.

| Column | Suggested type | Notes |
|---|---|---|
| `id` | BIGINT | Primary key |
| `email` | VARCHAR(320) | Required; unique after normalization |
| `password_hash` | VARCHAR(255) | Required for local password login; never store a plaintext password |
| `account_status` | VARCHAR(30) | For example `ACTIVE`, `DISABLED`, `PENDING`; final values TBD |
| `created_at` | TIMESTAMPTZ | Required |
| `updated_at` | TIMESTAMPTZ | Optional; maintain only if account-level changes need tracking |
| `last_login_at` | TIMESTAMPTZ | Optional |

Keep display name, bio, school affiliation, and directory choices out of this table. `created_at` records when the account was made. `updated_at` is optional and should represent changes to account-level data only; profile edits belong to `public_profiles.updated_at`. If external WashU SSO is chosen, authentication fields may change.

### `public_profiles`

Optional community-facing details for an account. One-to-one with `users` (`user_id` is both PK and FK).

Suggested columns: `display_name`, `first_name`, `last_name`, `photo_key`, `bio`, `affiliation` (student, alumni, faculty/staff, other), `graduation_year`, `major_or_program`, `directory_opt_in`, `visibility`, `created_at`, `updated_at`.

Only show profile fields allowed by the person’s visibility settings. Do not treat account email as public profile information by default.

### `roles` and `user_roles`

`roles`: `id`, unique `name`, optional `description`.  
`user_roles`: `user_id` FK, `role_id` FK; composite primary key `(user_id, role_id)`.

Proposed initial role names are `USER`, `ADMIN`, and `SUPER_ADMIN`. Role names describe authorization; alumni/student affiliation belongs in profile data, not necessarily an access role.


## 4. Forum

### `forum_boards`

One record per configurable 게시판. The first implementation is now available; see [forum implementation notes](forum.md). It uses `name_en`, `name_ko`, `description_en`, and `description_ko` for bilingual board labels, and omits `created_by` for the initial system-created boards. The table below remains the broader logical proposal.

| Column | Suggested type | Notes |
|---|---|---|
| `id` | BIGINT | Primary key |
| `name` | VARCHAR(150) | Required |
| `slug` | VARCHAR(180) | Required; unique URL identifier |
| `description` | TEXT | Optional |
| `display_order` | INTEGER | Required; supports reordering |
| `status` | VARCHAR(30) | Proposed: `ACTIVE`, `HIDDEN`, `ARCHIVED` |
| `created_by` | BIGINT | FK → `users.id` |
| `created_at`, `updated_at` | TIMESTAMPTZ | Required; `updated_at` tracks board edits |

A board is not a tag. Archive or hide boards instead of deleting them when posts reference them. Whether boards need per-board read/post permissions remains a team decision.

### `posts`

A forum entry, announcement, resource, question, or the text portion of an event.

Suggested columns: `id`, `board_id` FK, `author_id` FK, `title`, `content`, `post_type` (for example `GENERAL`, `ANNOUNCEMENT`, `RESOURCE`, `QUESTION`, `EVENT`), `status` (`PUBLISHED`, `HIDDEN`, `DELETED` or an agreed set), `is_pinned`, `comments_locked`, `created_at`, `updated_at`.

A post belongs to one board. Keep moderation state separate from permanent deletion; soft deletion can preserve references and audit history.

### `tags` and `post_tags`

`tags`: `id`, unique normalized `name`, unique `slug`, optional `description` and display metadata.  
`post_tags`: `post_id` FK, `tag_id` FK; composite primary key `(post_id, tag_id)`.

This is a many-to-many relationship. Whether members may create tags or admins curate them remains open.

### `comments`

Suggested columns: `id`, `post_id` FK, `author_id` FK, `parent_comment_id` nullable self-FK, `content`, `status`, `created_at`, `updated_at`.

`parent_comment_id` supports replies if enabled. The initial release can restrict comments to one level without changing the table. Confirm whether threaded replies are in scope.

### `attachments`

Suggested columns: `id`, `post_id` FK, `uploaded_by` FK, `storage_key`, `original_filename`, `media_type`, `size_bytes`, `display_order`, `created_at`.

Store the file in approved object/file storage, not as a large binary in PostgreSQL. Use an equivalent image reference on gallery records where appropriate, or share one media table later if cross-feature media management is required.

## 5. Events

### `events`

Event-specific information, optionally linked to a forum post.

Suggested columns: `id`, `post_id` nullable unique FK → `posts.id`, `created_by` FK → `users.id`, `name`, `description`, `starts_at`, `ends_at`, `timezone`, `location`, `registration_url`, `contact_info`, `status` (`UPCOMING`, `COMPLETED`, `CANCELLED`), `created_at`, `updated_at`.

The `post_id` link lets an event have an announcement/discussion and tags. It can be nullable if the team wants events without forum posts. Store times with timezone-aware semantics; confirm how WashU/local time and all-day events should be represented. RSVPs and attendance tracking are not included unless separately approved.

## 6. Clubs and organizations (outside current scope)

The project will not maintain a club directory, club profiles, club images, or club membership records for now. Clubs already use their own systems. If useful, a KGSA leader can publish a normal forum announcement listing club names and links to the clubs' existing pages or group resources. Those links remain part of announcement content and do not require club-specific database tables.

## 7. Gallery

### `albums`

Suggested columns: `id`, `title`, `description`, `cover_photo_id` nullable FK → `photos.id`, `event_id` nullable FK → `events.id`, `created_by` FK → `users.id`, `visibility`, `status`, `created_at`, `updated_at`.

### `photos`

Suggested columns: `id`, `album_id` FK, `storage_key`, `caption`, `uploaded_by` FK, `display_order`, `status`, `created_at`.

The `cover_photo_id` relationship is optional and should be validated to point to a photo in that album. Album visibility, upload permissions, approval, and removal requests need team decisions. Person tagging and reactions are out of the first proposed model.

## 8. Alumni connections (optional, opt-in)

### `alumni_profiles`

One-to-one with `users` (`user_id` PK/FK). Suggested columns: `graduation_year`, `degree_or_major`, `industry`, `company`, `job_title`, `location`, `bio`, `open_to_contact`, `preferred_contact_method`, `visibility`, `updated_at`.

Only create/show this profile when the user opts in. Contact methods and professional details should not become visible just because a user has an account. Direct messaging and formal mentor matching are not included in this proposal.

## 9. Relationships and key constraints

- One user can author many posts, comments, events, photos, and albums.
- One board has many posts; every post has one board.
- Posts and tags are many-to-many through `post_tags`.
- One post has many comments and attachments.
- A comment may have a parent comment if threaded replies are enabled.
- A post may have zero or one event record.
- Albums contain many photos; a photo belongs to one album.
- Users and roles are many-to-many through `user_roles`.
- All foreign keys should have deliberate delete behavior. Prefer restrict/soft-delete for authors, boards, and content with history; cascade only for dependent join rows where safe.
- Add unique constraints for normalized email, board slug, tag slug, and join-table pairs.
- Use timestamps consistently and define whether `updated_at` is maintained by the application or database.

## 10. Indexes and query support

Add indexes to the foreign keys used for joins and common pages, including:

- `posts(board_id, status, created_at)` for board feeds.
- `posts(author_id, created_at)` for a user’s posts.
- `comments(post_id, created_at)` for discussion display.
- `events(status, starts_at)` for event listings.
- `photos(album_id, display_order)` for gallery display.
- `user_roles(role_id, user_id)` as needed.
- Unique indexes for normalized email and slugs.

Search should respect visibility and status. PostgreSQL full-text search can be evaluated when implementing search; it is not a separate source-of-truth table in this model.

## 11. Privacy, security, and lifecycle

- Store password hashes only; delegate password hashing and access checks to the Spring Security configuration.
- Keep account data and public profile data distinct. Apply visibility rules on every API/page and search result.
- Keep alumni participation and directory visibility opt-in.
- Do not put secrets, raw passwords, or sensitive contact details in logs.
- Decide what happens to authored posts/comments when an account is disabled or deleted. Preserve moderation history as required while honoring the final retention policy.
- Prefer status fields and audit-friendly updates for boards and content. A full audit-log table can be added if moderator accountability requires it.
- Validate uploaded file type and size in the application and protect storage access according to album/profile visibility.

## 12. Proposed first implementation slice

Build the first JPA entities in this order.

1. `users`, `roles`, `user_roles`
2. `forum_boards`, `posts`, `tags`, `post_tags`, `comments`
3. `events`
4. `albums`, `photos`

Then add `public_profiles` and `alumni_profiles` if the team confirms those features, along with richer attachment handling. The current scope excludes a club directory.

## 13. Decisions to confirm before implementing entities

1. Can anyone register, and is a WashU email required? Is WashU SSO planned?
2. Which profile fields are required, and what can visitors versus signed-in users see?
3. Is directory participation opt-in? Is alumni networking part of version one?
4. What are the initial boards, and who can read/post in each?
5. Who can create tags?
6. Are comment replies needed at launch?
7. Are event submissions moderated? Are event registrations external?
8. Who can upload/view gallery photos, and how are photo removal requests handled?
9. What is the retention behavior for deleted accounts, posts, and comments?
10. Which parts of the proposed README scope are required for the first release?

## 14. Future implementation mapping

Group entities, repositories, services and controllers by feature in packages such as `user`, `forum`, `event` and `gallery`.

For local development, start PostgreSQL with `docker compose up -d db` and run `CommunityApplication`. With `spring.jpa.hibernate.ddl-auto=update`, Hibernate creates missing tables and adds missing columns based on the JPA entities at startup. Handle column renames and data conversions explicitly to preserve existing data.
