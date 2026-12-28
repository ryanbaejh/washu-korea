# Interface languages

The homepage, registration, sign-in, academic-details, own-profile, and forum pages support English and Korean. The header button shows the language users can switch to: **한국어** or **English**. It stays available when signed in. Board names and descriptions are bilingual fields in `forum_boards`; the forum page selects the appropriate fields when the interface language changes.

The selection is stored under `washu-language` in browser local storage. Without a saved selection, Korean browser settings select Korean; other settings select English. Switching works without storage access, but the choice cannot persist in that case. Switching does not reload the page or clear entered form values.

## Adding interface text

Load `/js/i18n.js` before page scripts. Its Korean dictionary uses English source strings as keys and English as the fallback.

- For static text, use `data-i18n="English source text"` on an element containing only that text. Add its Korean translation to the dictionary in `i18n.js`.
- Use `data-i18n-label` for an accessible label and `data-i18n-placeholder` for a placeholder.
- Put the English page heading in `body`'s `data-page-title` attribute to translate the browser tab title.
- For changing status messages, use `I18n.setText(element, "English source text", values)`. This remembers the message so it updates when the language changes. Clear these messages with `I18n.setText(element, "")` as well.
- Use placeholders such as `{email}` with a values object rather than concatenating translated sentences. Text is inserted with `textContent`, never HTML.
- For computed display values, use `I18n.t(...)` and rerender on the window's `languagechange` event. The profile page demonstrates localized month/year formatting.
- Known account API messages are mapped through `I18n.serverMessage(message, fallback)`. If an API message changes, update its dictionary entry too. Unknown server messages use the supplied translated fallback.

Keep input values, API enum values, and URL paths independent of language. Do not apply translation markers to user content such as display names, programs, posts, or comments. This feature translates the website interface only; verification email content is unchanged.

## Checking future pages

Check both languages, navigation/reload persistence, switching with a partially completed form, dynamic success/error messages, keyboard focus, and narrow-screen header wrapping. Every public page must be able to load the shared translation script while signed out.
