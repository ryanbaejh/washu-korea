(() => {
    // English source text is the translation key. Only explicitly marked UI is translated.
    const korean = {
        "WashU Korean Community": "WashU 한인 커뮤니티",
        "Sign in": "로그인",
        "Sign out": "로그아웃",
        "Create account": "회원가입",
        "Create an account": "회원가입",
        "Profile": "프로필",
        "My profile": "내 프로필",
        "Academic details": "학적 정보",
        "Account": "계정 메뉴",
        "Email address": "이메일 주소",
        "Password": "비밀번호",
        "Display name": "닉네임",
        "WashU affiliation": "WashU 소속",
        "What’s your affiliation with WashU?": "WashU와 어떤 관계인가요?",
        "Select your affiliation": "소속을 선택하세요",
        "Current student": "재학생",
        "Alumni": "동문",
        "Faculty or staff": "교직원",
        "No WashU affiliation": "WashU 소속 아님",
        "Email me a code": "인증 코드 받기",
        "Six-digit verification code": "6자리 인증 코드",
        "WashU students, alumni, faculty, and staff must use a": "WashU 재학생, 동문, 교직원은",
        "email. If you have no WashU affiliation, you can use a personal email.": "이메일을 사용해야 합니다. WashU 소속이 아닌 경우 개인 이메일을 사용할 수 있습니다.",
        "Already have an account?": "이미 계정이 있으신가요?",
        "Your account is ready. These details are optional.": "계정이 생성되었습니다. 아래 정보는 선택 사항입니다.",
        "Program or major": "학과 또는 전공",
        "Estimated graduation": "졸업 예정 시기",
        "Month": "월",
        "Year": "연도",
        "Select month": "월 선택",
        "YYYY": "연도 4자리",
        "January": "1월", "February": "2월", "March": "3월",
        "April": "4월", "May": "5월", "June": "6월",
        "July": "7월", "August": "8월", "September": "9월",
        "October": "10월", "November": "11월", "December": "12월",
        "Save and continue": "저장하고 계속하기",
        "Skip": "건너뛰기",
        "Back to home": "홈으로 돌아가기",
        "Loading profile…": "프로필을 불러오는 중…",
        "Not provided": "입력하지 않음",
        "WashU email verified": "WashU 이메일 인증 완료",
        "Signed in as {email}.": "{email} 계정으로 로그인했습니다.",
        "Could not check your session. Reload the page to try again.": "로그인 상태를 확인하지 못했습니다. 페이지를 새로고침해 주세요.",
        "Could not prepare sign-out. Reload the page to try again.": "로그아웃을 준비하지 못했습니다. 페이지를 새로고침해 주세요.",
        "Invalid email or password.": "이메일 또는 비밀번호가 올바르지 않습니다.",
        "Could not confirm your session. Sign in again.": "로그인 상태를 확인하지 못했습니다. 다시 로그인해 주세요.",
        "Could not prepare sign-in. Reload the page to try again.": "로그인을 준비하지 못했습니다. 페이지를 새로고침해 주세요.",
        "Could not load your profile. Refresh the page to try again.": "프로필을 불러오지 못했습니다. 페이지를 새로고침해 주세요.",
        "Sending code…": "인증 코드를 보내는 중…",
        "Check your email address and try again.": "이메일 주소를 확인한 후 다시 시도해 주세요.",
        "Could not request a code. Please try again.": "인증 코드를 요청하지 못했습니다. 다시 시도해 주세요.",
        "Creating account…": "계정을 만드는 중…",
        "Account created.": "계정이 생성되었습니다.",
        "Check your email, password, and affiliation, then try again.": "이메일, 비밀번호, 소속을 확인한 후 다시 시도해 주세요.",
        "Registration failed. Please try again later.": "회원가입에 실패했습니다. 잠시 후 다시 시도해 주세요.",
        "Could not complete the request. Please try again.": "요청을 처리하지 못했습니다. 다시 시도해 주세요.",
        "Saving…": "저장하는 중…",
        "This signup step has expired. Your account is ready. Choose Skip to sign in.": "정보 입력 시간이 만료되었습니다. 계정은 생성되었으니 건너뛰기를 눌러 로그인해 주세요.",
        "Could not save your details. Check the fields and try again.": "정보를 저장하지 못했습니다. 입력 내용을 확인한 후 다시 시도해 주세요.",
        "Could not reach the server. Try again or skip to sign in.": "서버에 연결하지 못했습니다. 다시 시도하거나 건너뛰기를 눌러 로그인해 주세요.",
        "An account with this email already exists.": "이미 가입된 이메일 주소입니다.",
        "Check your WashU inbox for a six-digit code.": "WashU 이메일로 전송된 6자리 인증 코드를 확인해 주세요.",
        "WashU email verified.": "WashU 이메일 인증이 완료되었습니다.",
        "Use your @wustl.edu email for this affiliation.": "이 소속으로 가입하려면 @wustl.edu 이메일을 사용해 주세요.",
        "A code was sent recently or you reached the hourly limit. Use your latest code or try again later.": "인증 코드를 최근에 보냈거나 시간당 요청 한도에 도달했습니다. 가장 최근 코드를 사용하거나 잠시 후 다시 시도해 주세요.",
        "Request a verification code first.": "먼저 인증 코드를 요청해 주세요.",
        "That code expired. Request another code.": "인증 코드가 만료되었습니다. 새 코드를 요청해 주세요.",
        "That code is incorrect. Check your email and try again.": "인증 코드가 올바르지 않습니다. 이메일을 확인한 후 다시 시도해 주세요.",
        "Too many incorrect guesses. Request another code.": "인증 시도 횟수를 초과했습니다. 새 코드를 요청해 주세요.",
        "Could not send or check a code. Try again later.": "인증 코드를 보내거나 확인하지 못했습니다. 잠시 후 다시 시도해 주세요.",
        "Please fill out this field.": "이 항목을 입력해 주세요.",
        "Please select an option.": "항목을 선택해 주세요.",
        "Please enter a valid email address.": "올바른 이메일 주소를 입력해 주세요.",
        "Please enter a six-digit code.": "숫자 6자리 인증 코드를 입력해 주세요.",
        "Please enter a four-digit year.": "연도를 숫자 4자리로 입력해 주세요.",
        "Please check this value.": "입력 내용을 확인해 주세요."
    };
    const storageKey = "washu-language";
    let language = navigator.language?.toLowerCase().startsWith("ko") ? "ko" : "en";
    try {
        const saved = localStorage.getItem(storageKey);
        if (saved === "ko" || saved === "en") language = saved;
    } catch { /* The switch still works when browser storage is unavailable. */ }

    function t(key, values = {}) {
        const text = language === "ko" ? (korean[key] ?? key) : key;
        return text.replace(/\{(\w+)\}/g, (match, name) => values[name] ?? match);
    }

    const messages = new Map();
    function setText(element, key, values = {}) {
        messages.set(element, { key, values });
        element.textContent = t(key, values);
    }

    function applyLanguage() {
        document.documentElement.lang = language;
        document.querySelectorAll("[data-i18n]").forEach(element => {
            element.textContent = t(element.dataset.i18n);
        });
        document.querySelectorAll("[data-i18n-placeholder]").forEach(element => {
            element.placeholder = t(element.dataset.i18nPlaceholder);
        });
        document.querySelectorAll("[data-i18n-label]").forEach(element => {
            element.setAttribute("aria-label", t(element.dataset.i18nLabel));
        });
        const title = document.body.dataset.pageTitle;
        document.title = title ? `${t(title)} | ${t("WashU Korean Community")}` : t("WashU Korean Community");
        for (const [element, { key, values }] of messages) element.textContent = t(key, values);
        const toggle = document.querySelector("#language-toggle");
        toggle.textContent = language === "en" ? "한국어" : "English";
        toggle.lang = language === "en" ? "ko" : "en";
        toggle.setAttribute("aria-label", language === "en" ? "한국어로 변경" : "Switch to English");
        document.querySelectorAll("input, select").forEach(field => field.setCustomValidity(""));
        window.dispatchEvent(new Event("languagechange"));
    }

    window.I18n = {
        t, setText,
        get language() { return language; },
        // Unknown server text gets a translated fallback, never exposed as raw UI.
        serverMessage(message, fallback) { return Object.hasOwn(korean, message) ? message : fallback; }
    };
    document.querySelector("#language-toggle").addEventListener("click", () => {
        language = language === "en" ? "ko" : "en";
        try { localStorage.setItem(storageKey, language); } catch { /* Optional persistence. */ }
        applyLanguage();
    });
    document.addEventListener("invalid", event => {
        const field = event.target;
        field.setCustomValidity("");
        const validity = field.validity;
        let key = "Please check this value.";
        if (validity.valueMissing) key = field.tagName === "SELECT" ? "Please select an option." : "Please fill out this field.";
        else if (validity.typeMismatch && field.type === "email") key = "Please enter a valid email address.";
        else if (validity.patternMismatch && field.name === "code") key = "Please enter a six-digit code.";
        else if (validity.patternMismatch && field.name === "graduationYear") key = "Please enter a four-digit year.";
        field.setCustomValidity(t(key));
    }, true);
    for (const eventName of ["input", "change"]) {
        document.addEventListener(eventName, event => event.target.setCustomValidity?.(""));
    }
    applyLanguage();
})();
