import {request} from './forum-api.js';
const id=new URLSearchParams(location.search).get('id');
if(!/^[1-9][0-9]*$/.test(id||''))I18n.setText(document.querySelector('#member-status'),"Member not found.");
else request(`/api/users/${id}/profile`).then(p=>{document.querySelector('#member-name').textContent=p.display_name;document.querySelector('#member-status').textContent='';document.title=I18n.t('Member profile')+' | '+I18n.t('WashU Korean Community');}).catch(()=>{I18n.setText(document.querySelector('#member-status'),"Profile unavailable. Please sign in.");});
