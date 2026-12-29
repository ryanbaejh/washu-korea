import {request} from './forum-api.js';
const id = new URLSearchParams(location.search).get('id');
const status = document.querySelector('#member-status');
const affiliations = {STUDENT: 'Current student', ALUMNI: 'Alumni', FACULTY_STAFF: 'Faculty or staff', COMMUNITY_MEMBER: 'No WashU affiliation'};
let profile;
function render() {
    if (!profile) return;
    document.querySelector('#member-name').textContent = profile.display_name;
    const month = profile.graduation_month ? new Intl.DateTimeFormat(I18n.language, {month: 'long'}).format(new Date(2000, profile.graduation_month - 1)) : '';
    const graduation = I18n.language === 'ko'
        ? [profile.graduation_year ? `${profile.graduation_year}년` : '', month].filter(Boolean).join(' ')
        : [month, profile.graduation_year].filter(Boolean).join(' ');
    const values = [['Email address', profile.email], ['WashU affiliation', profile.affiliation ? I18n.t(affiliations[profile.affiliation]) : null],
        ['Program or major', profile.program], ['Estimated graduation', graduation], ['Phone number', profile.phone_number]];
    document.querySelector('#member-details').replaceChildren(...values.filter(([, value]) => value).flatMap(([label, value]) => {
        const term = document.createElement('dt'); term.textContent = I18n.t(label);
        const detail = document.createElement('dd'); detail.textContent = value;
        return [term, detail];
    }));
}
window.addEventListener('languagechange', render);
if (!/^[1-9][0-9]*$/.test(id || '')) I18n.setText(status, 'Member not found.');
else request(`/api/users/${id}/profile`).then(p => { profile = p; I18n.setText(status, ''); render(); })
    .catch(() => I18n.setText(status, 'Profile unavailable. Please sign in.'));
