# Community management milestone

Implemented in December 2026. This document supersedes the older role/flair and deferred-feature descriptions in forum.md.

## Accounts and profiles

Login and registration include an accessible show/hide password button. New passwords must contain 15–128 Unicode code points; spaces and passphrases are allowed, with no character-composition requirements or scheduled password expiry. The server rejects a small built-in set of common/site-specific passwords, passwords equal to the account email/local part, and repeated single-character values. The blocklist is deliberately local; this is not a comprehensive breached-password lookup. Extend the list as the service grows.

New passwords use Spring Security's PBKDF2 encoder, supporting long Unicode passwords without bcrypt's input-length limit. Existing `{bcrypt}` hashes remain usable. Password rules apply to registration, not existing logins. Login attempts are limited to 20 per normalized account per 15-minute window in bounded process memory. Multi-instance deployments should replace this with shared throttling storage; restarts reset the current window.

Members can edit their display name in Profile. The server accepts only the name for this operation. Author links lead to `/member.html?id=...`; signed-in users can see the member's name, without email, academic details, or account status. A searchable public directory and optional additional public fields remain future work.

## Administration

Home → Profile → Administration opens `/admin.html`. The dashboard has Members, Posts, Comments, Boards & flairs, and Trash tabs. Every administrative API checks the current database role, including existing sessions after promotion/demotion. Merely hiding a link is not the authorization boundary.

Members are searchable by name/email, with 25 results per page. Each ellipsis menu includes View profile, Block/unblock, and Manage roles. Restriction dialogs accept 0–3650 days and an optional reason; zero removes the restriction. Expiry is evaluated using database time, so users regain posting permission automatically. Restricted users retain login/read/profile access and can delete their own content, but cannot publish or edit posts/comments.

Admins may manage MEMBER/ADMIN roles. Only SUPER_ADMIN may grant/remove SUPER_ADMIN, and the last active super admin cannot be demoted. Admins cannot block themselves, other admins, or super admins; a super admin can block other regular admins. No registration/profile request grants roles. Initial admin bootstrap still requires a database operator. The current local super-admin account can use the dashboard after restart.

Posts and Comments provide searchable, paginated moderation lists across all boards. Trash provides separate post/comment views, deletion timestamps, and restore actions. Member, role, flair, comment moderation, and restoration actions are recorded in `admin_audit`; posts also record `deleted_by` and `deleted_at`.

## Comments and retention

Comments are plain text, up to 5,000 characters, paginated oldest-first. Authors can edit/delete their comments; admins can delete others' comments. No nested replies or reactions.

Deletion hides content immediately. Posts and comments can be restored only within seven days of `deleted_at`. Deleting a post hides its comments and uploads through parent visibility without individually deleting its comments. Restoring the post brings back its otherwise-visible comments; individually deleted comments remain deleted. Restore a parent post before restoring one of its comments.

A transactional cleanup runs every minute after startup, permanently removing expired comments/posts. Post deletion cascades to remaining child comments. Attachments are retained during recovery and detached on permanent deletion and removed by invoking the upload cleanup worker in the same cleanup run. Existing deleted posts receive their prior `updated_at` as the deletion timestamp at startup. Backup retention is separate from live application deletion.

## Flairs and boards

`forum_flairs` stores a stable code, bilingual labels, board association, and admin-only flag. The five existing enum values are used only as initial seed definitions. New codes work without rebuilding the application. Creating/editing a flair is available in Boards & flairs; moving a flair to another board moves its existing posts too. Announcement-board flairs always require admin access. Existing board visibility still applies.

The board dropdown uses active board records. Creating/archiving board categories remains a future feature; new active categories added through the existing database model automatically become available. The feed filter is labeled Filter / 필터 and its default is All posts / 전체글. The composer retains Flair / 말머리 because it assigns a flair rather than filtering posts.

## Running and validation

Restart the Spring Boot application to apply the idempotent schema additions through the existing startup initializer. No frontend build is required for these static pages.

Run `mvnw.cmd test` with `JAVA_HOME` pointing to JDK 21 and both `FORUM_TEST_DATABASE_URL` and `SPRING_DATASOURCE_URL` pointing to a fresh disposable PostgreSQL database named `washu_forum_test_...` on port 5432. Integration tests use real HTTP sessions and CSRF tokens. Never point these tests at the community database.

Validation: all 12 tests passed against a fresh disposable PostgreSQL database, including real HTTP permission, comment, dynamic-flair, restoration, and permanent-cleanup checks. JavaScript syntax checks passed. The user will perform the final browser walkthrough.

The dashboard and member profile reuse the homepage account/navigation header and language switch. Administration, profile editing, and comments use the shared English/Korean translation catalog. Member action menus are floating popovers with outside-click and Escape dismissal; the dashboard uses the shared WashU color variables. Language switching preserves comment drafts.
