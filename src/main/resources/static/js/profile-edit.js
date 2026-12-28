import {request} from './forum-api.js';
const form=document.querySelector('#edit-name');
request('/api/users/me/profile').then(p=>{form.elements.displayName.value=p.displayName;});
request('/api/management/me').then(p=>{document.querySelector('#admin-link').hidden=p.role==='MEMBER';});
form.addEventListener('submit',async e=>{e.preventDefault();const status=document.querySelector('#edit-status');const button=form.querySelector('button');button.disabled=true;try{await request('/api/users/me/profile','PUT',{displayName:form.elements.displayName.value.trim()});await window.loadProfile();I18n.setText(status,"Saved.");}catch{I18n.setText(status,"Could not save.");}finally{button.disabled=false;}});
