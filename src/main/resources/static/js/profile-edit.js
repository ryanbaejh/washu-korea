import {request} from './forum-api.js';
const form = document.querySelector('#edit-profile');
const status = document.querySelector('#edit-status');
const visibility = ['showEmail', 'showAffiliation', 'showProgram', 'showGraduation', 'showPhone'];
function months() {
    const select = form.elements.graduationMonth;
    const value = select.value;
    select.replaceChildren(new Option(I18n.t('Not provided'), ''), ...Array.from({length: 12}, (_, i) =>
        new Option(new Intl.DateTimeFormat(I18n.language, {month: 'long'}).format(new Date(2000, i)), String(i + 1))));
    select.value = value;
}
months();
window.addEventListener('languagechange', months);
request('/api/users/me/profile').then(p => {
    for (const field of ['displayName', 'affiliation', 'program', 'graduationMonth', 'graduationYear', 'phoneNumber']) form.elements[field].value = p[field] ?? '';
    for (const field of visibility) form.elements[field].checked = p[field] === true;
    document.querySelector('#profile-email').value = p.email;
    form.hidden = false;
    I18n.setText(status, '');
}).catch(() => I18n.setText(status, 'Could not load your profile. Refresh the page to try again.'));
form.addEventListener('submit', async event => {
    event.preventDefault();
    const button = form.querySelector('button[type="submit"]');
    if (button.disabled) return;
    const data = Object.fromEntries(['displayName', 'affiliation', 'program', 'phoneNumber'].map(f => [f, form.elements[f].value.trim()]));
    for (const field of ['graduationMonth', 'graduationYear']) data[field] = form.elements[field].value ? Number(form.elements[field].value) : null;
    for (const field of visibility) data[field] = form.elements[field].checked;
    if (!data.displayName) { I18n.setText(status, 'Please enter a username.'); return; }
    if (data.graduationMonth && !data.graduationYear) { I18n.setText(status, 'Enter a graduation year when selecting a month.'); return; }
    if (!/^[0-9+(). xX-]*$/.test(data.phoneNumber)) { I18n.setText(status, 'Enter a valid phone number using digits, spaces, +, -, or parentheses.'); return; }
    button.disabled = true;
    I18n.setText(status, 'Saving…');
    try {
        await request('/api/users/me/profile', 'PUT', data);
        location.assign('/profile.html');
    } catch { I18n.setText(status, 'Could not save.'); }
    finally { button.disabled = false; }
});
