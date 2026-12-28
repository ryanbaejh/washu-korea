const passwordInput = document.querySelector('input[name="password"]');
if (passwordInput) {
    const field = document.createElement('div');
    field.className = 'password-field';
    passwordInput.before(field);
    field.append(passwordInput);

    const toggle = document.createElement('button');
    toggle.type = 'button';
    toggle.className = 'password-toggle';
    toggle.setAttribute('aria-controls', passwordInput.id);
    // Google Material Symbols via Iconify, Apache-2.0. See vendor/MATERIAL_SYMBOLS_LICENSE.txt.
    const eye = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    eye.setAttribute('viewBox', '0 0 24 24');
    eye.setAttribute('aria-hidden', 'true');
    eye.setAttribute('focusable', 'false');
    const icons = {"visibility-outline": "<path fill=\"currentColor\" d=\"M15.188 14.688Q16.5 13.375 16.5 11.5t-1.312-3.187T12 7T8.813 8.313T7.5 11.5t1.313 3.188T12 16t3.188-1.312m-5.1-1.276Q9.3 12.625 9.3 11.5t.788-1.912T12 8.8t1.913.788t.787 1.912t-.787 1.913T12 14.2t-1.912-.787m-4.738 3.55Q2.35 14.925 1 11.5q1.35-3.425 4.35-5.462T12 4t6.65 2.038T23 11.5q-1.35 3.425-4.35 5.463T12 19t-6.65-2.037m11.838-1.45Q19.55 14.025 20.8 11.5q-1.25-2.525-3.613-4.012T12 6T6.813 7.488T3.2 11.5q1.25 2.525 3.613 4.013T12 17t5.188-1.487\"/>", "visibility-off-outline": "<path fill=\"currentColor\" d=\"m16.1 13.3l-1.45-1.45q.225-1.175-.675-2.2t-2.325-.8L10.2 7.4q.425-.2.863-.3T12 7q1.875 0 3.188 1.313T16.5 11.5q0 .5-.1.938t-.3.862m3.2 3.15l-1.45-1.4q.95-.725 1.688-1.587T20.8 11.5q-1.25-2.525-3.588-4.012T12 6q-.725 0-1.425.1T9.2 6.4L7.65 4.85q1.025-.425 2.1-.638T12 4q3.775 0 6.725 2.087T23 11.5q-.575 1.475-1.513 2.738T19.3 16.45m.5 6.15l-4.2-4.15q-.875.275-1.762.413T12 19q-3.775 0-6.725-2.087T1 11.5q.525-1.325 1.325-2.463T4.15 7L1.4 4.2l1.4-1.4l18.4 18.4zM5.55 8.4q-.725.65-1.325 1.425T3.2 11.5q1.25 2.525 3.588 4.013T12 17q.5 0 .975-.062t.975-.138l-.9-.95q-.275.075-.525.113T12 16q-1.875 0-3.188-1.312T7.5 11.5q0-.275.038-.525t.112-.525zm4.2 4.2\"/>"};
    toggle.append(eye);
    const label = () => {
        const hidden = passwordInput.type === 'password';
        const text = I18n.t(hidden ? 'Show password' : 'Hide password');
        toggle.setAttribute('aria-label', text);
        toggle.title = text;
        eye.innerHTML = icons[hidden ? 'visibility-outline' : 'visibility-off-outline'];
    };
    toggle.addEventListener('click', () => {
        passwordInput.type = passwordInput.type === 'password' ? 'text' : 'password';
        label();
    });
    field.append(toggle);
    label();
    window.addEventListener('languagechange', label);
    if (document.querySelector('#registration-form')) {
        const hint = document.createElement('p');hint.id='password-requirements'; passwordInput.setAttribute('aria-describedby',hint.id);field.after(hint);
        const help = () => {hint.textContent = I18n.language === 'ko' ? '15~128자. 공백을 사용할 수 있으며 대문자, 숫자, 특수문자 조합은 필수가 아닙니다. 고유한 긴 암호를 사용하세요.' : '15–128 characters. Spaces are welcome. No required uppercase letters, numbers, or symbols. Choose a unique passphrase.';};help();window.addEventListener('languagechange',help);
        passwordInput.addEventListener('input',()=>{const length=[...passwordInput.value].length;passwordInput.setCustomValidity(length<15 || length>128 ? (I18n.language==='ko'?'15~128자를 입력하세요.':'Use 15–128 characters.'):'');});
    }
}
