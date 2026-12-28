import {request} from './forum-api.js';
const $=s=>document.querySelector(s), results=$('#results'), status=$('#status'), dialog=$('#action-dialog');
let tab='members',page=0,total=0,q='',trashType='posts',me,flairs=[],boards=[],generation=0;
const labels={members:'Members',posts:'Posts',comments:'Comments',flairs:'Boards & flairs',trash:'Trash'};
function el(tag,text){const n=document.createElement(tag);if(text!==undefined)n.textContent=text;return n;}
function button(text,action){const b=el('button',text);b.type='button';b.onclick=action;return b;}
function link(text,url){const a=el('a',text);a.href=url;return a;}
function message(error){return error.status===403?'You do not have permission.':error.status===409?'Cannot complete this action. Keep a super admin; recovery expires after 7 days.':error.status===401?'Please sign in again.':'Could not save. Check your input and try again.';}
function field(label,name,type,value,options){const wrapper=el('label',label),input=el(options?'select':'input');input.name=name;if(options){for(const [v,t] of options)input.add(new Option(t,v));}else input.type=type;input.value=value??'';wrapper.append(input);return wrapper;}
function popup(title,fields,save){$('#dialog-title').textContent=title;$('#dialog-fields').replaceChildren(...fields);I18n.setText($('#dialog-status'),'');$('#confirm').disabled=false;$('#action-form').onsubmit=async e=>{e.preventDefault();$('#confirm').disabled=true;try{await save(new FormData(e.target));dialog.close();await load();}catch(error){I18n.setText($('#dialog-status'),message(error));}finally{$('#confirm').disabled=false;}};dialog.showModal();}
$('#cancel').onclick=()=>dialog.close();
function table(headers,rows){const t=el('table'),head=el('thead'),tr=el('tr');headers.forEach(h=>{const th=el('th',h);th.scope='col';tr.append(th);});head.append(tr);const body=el('tbody');for(const cells of rows){const row=el('tr');for(const value of cells){const cell=el('td');if(value instanceof Node)cell.append(value);else cell.textContent=value??'';row.append(cell);}body.append(row);}t.append(head,body);return t;}
function memberOptions(m) {
    const wrapper=el('div'); wrapper.className='member-actions';
    const trigger=button('⋯',()=>{}); trigger.className='member-menu-trigger';
    const menu=el('div'); menu.className='member-menu'; menu.id=`member-menu-${m.id}`;
    menu.setAttribute('popover','auto');
    trigger.setAttribute('aria-label',I18n.t('Actions for {name}',{name:m.display_name}));
    trigger.setAttribute('aria-expanded','false'); trigger.setAttribute('aria-controls',menu.id);
    trigger.onclick=()=>{ if(menu.matches(':popover-open')) menu.hidePopover(); else { menu.showPopover(); positionMenu(); } };
    function positionMenu() {
        const rect=trigger.getBoundingClientRect();
        menu.style.left=`${Math.max(8,Math.min(rect.right-menu.offsetWidth,innerWidth-menu.offsetWidth-8))}px`;
        menu.style.top=`${rect.bottom+menu.offsetHeight+8>innerHeight?Math.max(8,rect.top-menu.offsetHeight-4):rect.bottom+4}px`;
    }
    trigger.addEventListener('keydown',e=>{if(e.key==='ArrowDown'){e.preventDefault();if(!menu.matches(':popover-open'))menu.showPopover();positionMenu();menu.querySelector('a,button')?.focus();}});
    menu.addEventListener('keydown',e=>{if(e.key==='Escape'){e.preventDefault();menu.hidePopover();trigger.focus();}});
    menu.addEventListener('toggle',()=>trigger.setAttribute('aria-expanded',String(menu.matches(':popover-open'))));
    menu.addEventListener('click',e=>{if(e.target.closest('button,a')) menu.hidePopover();});
    wrapper.append(trigger,menu);
    menu.append(link(I18n.t("View profile"),`/member.html?id=${m.id}`));
 menu.append(button(I18n.t("Block / unblock"),()=>{const days=field(I18n.t("Days (0 removes block)"),'days','number',7);const input=days.querySelector('input');input.min=0;input.max=3650;input.required=true;const reason=field(I18n.t("Reason"),'reason','text',m.block_reason);reason.querySelector('input').maxLength=500;popup(I18n.t('Posting restriction for {name}',{name:m.display_name}),[days,reason],f=>request(`/api/admin/members/${m.id}/block`,'PUT',{days:Number(f.get('days')),reason:f.get('reason')}));}));
 menu.append(button(I18n.t("Manage roles"),()=>popup(I18n.t('Manage roles for {name}',{name:m.display_name}),[field(I18n.t("Role"),'role','',m.role,[['MEMBER',I18n.t("Member")],['ADMIN',I18n.t("Admin")],...(me.role==='SUPER_ADMIN'?[['SUPER_ADMIN',I18n.t("Super admin")]]:[])])],f=>request(`/api/admin/members/${m.id}/role`,'PUT',{role:f.get('role')}))));return wrapper;}
function flairDialog(f={}){const fields=[field(I18n.t("Code (A\u2013Z, numbers, underscore)"),'code','text',f.code),field(I18n.t('English name'),'nameEn','text',f.name_en),field(I18n.t("Korean name"),'nameKo','text',f.name_ko),field(I18n.t("Board"),'board','',f.board||'general',boards.map(b=>[b.slug,I18n.language==='ko'?b.nameKo:b.nameEn])),field(I18n.t("Who may use this flair?"),'adminOnly','',String(f.admin_only||false),[['false',I18n.t("Member")],['true',I18n.t("Admins")]])];fields.slice(0,3).forEach(n=>{n.querySelector('input').required=true;n.querySelector('input').maxLength=60;});const code=fields[0].querySelector('input');code.maxLength=30;code.pattern='[A-Z][A-Z0-9_]{0,29}';code.readOnly=!!f.code;popup(I18n.t("Save flair"),fields,data=>request('/api/admin/flairs','PUT',{...Object.fromEntries(data),adminOnly:data.get('adminOnly')==='true'}));}
async function load(){ $('#search').placeholder=I18n.t(tab==='members'?'Name or email':'Search content'); $('#search').dataset.i18nPlaceholder=tab==='members'?'Name or email':'Search content'; const token=++generation;I18n.setText(status,'Loading…');results.replaceChildren();$('#section-title').textContent=I18n.t(labels[tab]);$('#tools').replaceChildren();$('#search-form').hidden=tab==='flairs';document.querySelectorAll('[data-tab]').forEach(b=>{if(b.dataset.tab===tab)b.setAttribute('aria-current','page');else b.removeAttribute('aria-current');});try{
 if(tab==='flairs'){[flairs,boards]=await Promise.all([request('/api/flairs'),request('/api/boards')]);if(token!==generation)return;$('#tools').append(button(I18n.t("New flair"),()=>flairDialog()));results.append(table([I18n.t('Code'),I18n.t("Name"),I18n.t("Board"),''],flairs.map(f=>[f.code,I18n.language==='ko'?f.name_ko:f.name_en,(boards.find(b=>b.slug===f.board)?.[I18n.language==='ko'?'nameKo':'nameEn']||f.board),button(I18n.t("Edit"),()=>flairDialog(f))])));total=0;}
 else {if(tab==='trash'){const select=el('select');select.setAttribute('aria-label',I18n.t('Content type'));select.add(new Option(I18n.t("Posts"),'posts'));select.add(new Option(I18n.t("Comments"),'comments'));select.value=trashType;select.onchange=()=>{trashType=select.value;page=0;load();};$('#tools').append(el('p',I18n.t("Deleted content is recoverable for 7 days. Restore a post before its comments.")),select);}
 const type=tab==='trash'?trashType:tab;const path=tab==='members'?`/api/admin/members?q=${encodeURIComponent(q)}&page=${page}`:`/api/admin/content?type=${type}&trash=${tab==='trash'}&q=${encodeURIComponent(q)}&page=${page}`;const data=await request(path);if(token!==generation)return;total=data.total;
 if(tab==='members') results.append(table([I18n.t("Name"),I18n.t('Email'),I18n.t("Role"),I18n.t("Blocked until"),''],data.items.map(m=>[m.display_name,m.email,I18n.t({MEMBER:'Member',ADMIN:'Admin',SUPER_ADMIN:'Super admin'}[m.role]||m.role),m.blocked_until?new Date(m.blocked_until).toLocaleString(I18n.language):'—',memberOptions(m)])));
 else results.append(table([I18n.t("Content"),I18n.t("Author"),tab==='trash'?I18n.t("Deleted"):I18n.t("Created"),''],data.items.map(c=>{const preview=el('div');preview.className='content-preview';preview.append(type==='posts'&&tab!=='trash'?link(c.title,`/post.html?id=${c.id}`):el('span',c.title||c.content));const action=tab==='trash'?button(I18n.t("Restore"),()=>popup(I18n.t("Restore this item?"),[],()=>request(`/api/admin/restore/${type}/${c.id}`,'POST'))):button(I18n.t("Delete"),()=>popup(I18n.t("Delete? Recoverable for 7 days."),[],()=>request(`/api/${type}/${c.id}`,'DELETE')));return [preview,link(c.display_name||I18n.t('Member'),`/member.html?id=${c.author_id}`),new Date(c.deleted_at||c.created_at).toLocaleString(I18n.language),action];})));
 }I18n.setText(status,results.querySelector('tbody')?.children.length?'':'No results.');$('#page').textContent=tab==='flairs'?'':I18n.t('Page {page} of {pages}',{page:page+1,pages:Math.max(1,Math.ceil(total/25))});$('#previous').disabled=page===0||tab==='flairs';$('#next').disabled=(page+1)*25>=total||tab==='flairs';
 }catch(error){if(token===generation)I18n.setText(status,message(error));}}
document.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{tab=b.dataset.tab;page=0;q='';$('#search').value='';$('#search').placeholder=tab==='members'?I18n.t("Name or email"):I18n.t("Search content");load();});$('#search-form').onsubmit=e=>{e.preventDefault();q=$('#search').value;page=0;load();};$('#previous').onclick=()=>{page--;load();};$('#next').onclick=()=>{page++;load();};
request('/api/management/me').then(value=>{me=value;if(me.role==='MEMBER')throw {status:403};load();}).catch(e=>{I18n.setText(status,message(e));document.querySelector('.management nav').hidden=true;});

function closeMenus(){document.querySelectorAll('.member-menu:popover-open').forEach(menu=>menu.hidePopover());}
window.addEventListener('resize',closeMenus);
document.addEventListener('scroll',closeMenus,true);
window.addEventListener('languagechange',()=>{closeMenus();if(me&&me.role!=='MEMBER')load();});
