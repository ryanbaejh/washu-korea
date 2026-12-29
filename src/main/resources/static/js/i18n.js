(() => {
    // English source text is the translation key. Only explicitly marked UI is translated.
    const korean = {
        "Edit profile": "프로필 수정",
        "Username": "사용자 이름",
        "Your username is always visible.": "사용자 이름은 항상 공개됩니다.",
        "Phone number": "전화번호",
        "Phone number (optional)": "전화번호 (선택)",
        "Show email on my profile": "프로필에 이메일 공개",
        "Show affiliation on my profile": "프로필에 소속 공개",
        "Show program or major on my profile": "프로필에 과정 또는 전공 공개",
        "Show graduation on my profile": "프로필에 졸업 예정일 공개",
        "Show phone number on my profile": "프로필에 전화번호 공개",
        "Only checked information will appear on your member profile.": "체크한 정보만 회원 프로필에 표시됩니다.",
        "This is your private account view. Choose what others can see in Edit profile.": "본인만 볼 수 있는 계정 정보입니다. 프로필 수정에서 공개할 정보를 선택하세요.",
        "Please enter a username.": "사용자 이름을 입력해 주세요.",
        "Enter a graduation year when selecting a month.": "졸업 월을 선택한 경우 졸업 연도도 입력해 주세요.",
        "Enter a valid phone number using digits, spaces, +, -, or parentheses.": "숫자, 공백, +, -, 괄호를 사용하여 올바른 전화번호를 입력해 주세요.",
        "Share something with the community.": "커뮤니티에 이야기를 나눠 보세요.",
        "You cannot publish to this board. Choose another board.": "이 게시판에는 글을 작성할 수 없습니다. 다른 게시판을 선택해 주세요.",

        "Show password": "비밀번호 표시",
        "Hide password": "비밀번호 숨기기",
        "Administration": "관리자 대시보드",
        "Manage your community.": "커뮤니티를 관리하세요.",
        "Manage members, discussions, and community settings.": "회원, 게시글, 커뮤니티 설정을 관리하세요.",
        "Members": "회원 관리",
        "Posts": "게시글",
        "Comments": "댓글",
        "Boards & flairs": "게시판 및 말머리",
        "Trash": "휴지통",
        "Search": "검색",
        "Name or email": "이름 또는 이메일",
        "Search content": "내용 검색",
        "Name": "이름",
        "Email": "이메일",
        "Role": "역할",
        "Blocked until": "활동 제한 종료",
        "Deleted": "삭제일",
        "Created": "작성일",
        "Actions": "관리",
        "Actions for {name}": "{name} 관리",
        "View profile": "프로필 보기",
        "Block / unblock": "활동 제한 및 해제",
        "Manage roles": "역할 관리",
        "Days (0 removes block)": "제한 일수 (0은 제한 해제)",
        "Reason": "사유",
        "Posting restriction for {name}": "{name} 활동 제한",
        "Manage roles for {name}": "{name} 역할 관리",
        "Admin": "관리자",
        "Admins": "관리자",
        "Super admin": "최고 관리자",
        "Code (A–Z, numbers, underscore)": "코드 (영문 대문자, 숫자, 밑줄)",
        "English name": "영문 이름",
        "Korean name": "한국어 이름",
        "Board": "게시판",
        "Who may use this flair?": "말머리 사용 권한",
        "Save flair": "말머리 저장",
        "New flair": "말머리 추가",
        "Code": "코드",
        "Edit": "수정",
        "Save": "저장",
        "Delete": "삭제",
        "Restore": "복구",
        "Content type": "콘텐츠 유형",
        "Deleted content is recoverable for 7 days. Restore a post before its comments.": "삭제된 콘텐츠는 7일 이내에 복구할 수 있습니다. 댓글을 복구하려면 먼저 게시글을 복구하세요.",
        "Restore this item?": "이 항목을 복구하시겠습니까?",
        "Delete? Recoverable for 7 days.": "삭제하시겠습니까? 삭제 후 7일 이내에 복구할 수 있습니다.",
        "No results.": "검색 결과가 없습니다.",
        "Loading…": "불러오는 중…",
        "You do not have permission.": "권한이 없습니다.",
        "Cannot complete this action. Keep a super admin; recovery expires after 7 days.": "작업을 완료할 수 없습니다. 최고 관리자를 최소 한 명 유지해야 하며, 복구 기간은 7일입니다.",
        "Please sign in again.": "다시 로그인해 주세요.",
        "Could not save. Check your input and try again.": "저장하지 못했습니다. 입력 내용을 확인하고 다시 시도해 주세요.",
        "Save name": "이름 저장",
        "Saved.": "저장되었습니다.",
        "Could not save.": "저장하지 못했습니다.",
        "Member profile": "회원 프로필",
        "Member not found.": "회원을 찾을 수 없습니다.",
        "Profile unavailable. Please sign in.": "프로필을 불러올 수 없습니다. 로그인 후 다시 시도해 주세요.",
        "Write a comment": "댓글 작성",
        "Post comment": "댓글 등록",
        "Edited": "수정됨",
        "Delete this comment?": "댓글을 삭제하시겠습니까?",
        "Could not delete.": "삭제하지 못했습니다.",
        "No comments yet.": "아직 댓글이 없습니다.",
        "Comments unavailable.": "댓글을 불러올 수 없습니다.",
        "Could not post. Check your account restrictions.": "등록하지 못했습니다. 계정의 활동 제한을 확인해 주세요.",
        "Posting is temporarily restricted.": "게시글 및 댓글 작성이 일시적으로 제한되었습니다.",
        "Sign in to comment": "로그인 후 댓글 작성",
        "Edit comment": "댓글 수정",

        "Use 15–128 characters. Spaces are welcome; no special character combinations are required.": "15~128자를 사용하세요. 공백을 사용할 수 있으며 복잡한 문자 조합은 필수가 아닙니다.",
        "Choose a less common password or a longer, unique passphrase.": "흔하지 않은 비밀번호나 고유한 긴 암호를 선택하세요.",
        "WashU Korean Community": "WashU 한인 커뮤니티",
        "Sign in": "로그인",
        "Sign out": "로그아웃",
        "Create account": "회원가입",
        "Create an account": "회원가입",
        "Profile": "프로필",
        "My profile": "내 프로필",
        "Academic details": "학적 정보",
        "Account": "계정 메뉴",
        "Site navigation": "사이트 메뉴",
        "Forum": "게시판",
        "Home": "홈",
        "Forum boards": "게시판 선택",
        "Author": "작성자",
        "Date": "작성일",
        "No.": "번호",
        "{count} posts": "전체 {count}건",
        "About this community": "커뮤니티 안내",
        "A place to share news, ask questions, and stay connected at WashU.": "WashU에서 소식을 나누고, 궁금한 점을 묻고, 서로 연결되는 공간입니다.",
        "Anyone can browse public posts.": "공개 게시글은 누구나 읽을 수 있습니다.",
        "Sign in to join the conversation in General Discussion.": "로그인 후 자유게시판에서 이야기를 나눠 보세요.",
        "You can edit or delete your own posts.": "직접 작성한 글은 수정하거나 삭제할 수 있습니다.",
        "Connected at WashU.": "WashU에서 함께하는 우리.",
        "Visit the forum": "게시판 둘러보기",
        "Community boards": "커뮤니티 게시판",
        "Announcements": "공지사항",
        "General Discussion": "자유게시판",
        "Post": "게시글",
        "New post": "글쓰기",
        "Edit post": "글 수정",
        "Delete post": "글 삭제",
        "Title": "제목",
        "Content": "내용",
        "Text formatting": "글 서식",
        "Text style": "문단 스타일",
        "Paragraph": "본문",
        "Heading 2": "큰 제목",
        "Heading 3": "작은 제목",
        "Font": "글꼴",
        "Sans serif": "고딕체",
        "Serif": "명조체",
        "Monospace": "고정폭 글꼴",
        "Font size": "글자 크기",
        "Bold": "굵게",
        "Italic": "기울임",
        "Underline": "밑줄",
        "Strikethrough": "취소선",
        "Text color": "글자 색",
        "Default color": "기본 색",
        "Red": "빨강",
        "Green": "초록",
        "Blue": "파랑",
        "Bullet list": "글머리 기호 목록",
        "Numbered list": "번호 목록",
        "Quote": "인용문",
        "Alignment": "정렬",
        "Left": "왼쪽",
        "Center": "가운데",
        "Right": "오른쪽",
        "Link": "링크",
        "Clear formatting": "서식 지우기",
        "Undo": "실행 취소",
        "Redo": "다시 실행",
        "Upload image": "이미지 올리기",
        "Attach file": "파일 첨부",
        "Attachments": "첨부 파일",
        "Remove file": "첨부 취소",
        "Uploading…": "업로드 중…",
        "Upload complete. Publish or save the post to share it.": "업로드되었습니다. 글을 등록하거나 저장하면 함께 공개됩니다.",
        "A post can contain up to 10 images and files.": "이미지와 파일은 한 글에 최대 10개까지 첨부할 수 있습니다.",
        "Each file must be between 1 byte and 10 MB.": "파일은 비어 있지 않아야 하며 10 MB 이하여야 합니다.",
        "Unsupported file. Use PNG/JPEG images or PDF, TXT, CSV, DOCX, XLSX, PPTX, ZIP files.": "지원하지 않는 파일입니다. PNG/JPEG 이미지 또는 PDF, TXT, CSV, DOCX, XLSX, PPTX, ZIP 파일을 사용해 주세요.",
        "Your upload storage limit has been reached. Try again after unused uploads expire.": "업로드 저장 용량 한도에 도달했습니다. 사용하지 않은 파일이 만료된 후 다시 시도해 주세요.",
        "Enter a link URL. Leave blank to remove the link.": "링크 주소를 입력하세요. 비워 두면 링크가 삭제됩니다.",
        "Use an http, https, or mailto link.": "http, https 또는 mailto 형식의 주소를 사용해 주세요.",
        "Up to 10 images/files, 10 MB each. Images: PNG/JPEG. Files: PDF, TXT, CSV, DOCX, XLSX, PPTX, ZIP. You can also paste or drop files.": "이미지·파일은 최대 10개, 각각 10 MB까지 가능합니다. 이미지: PNG/JPEG. 파일: PDF, TXT, CSV, DOCX, XLSX, PPTX, ZIP. 붙여넣기나 드래그로도 올릴 수 있습니다.",
        "Publish post": "등록",
        "Save changes": "수정 완료",
        "Cancel": "취소",
        "Back to forum": "게시판 목록으로",
        "Sign in to write a post": "로그인하고 글쓰기",
        "This board is read-only for now.": "현재 이 게시판은 읽기만 가능합니다.",
        "No posts yet.": "아직 게시글이 없습니다.",
        "Loading posts…": "게시글 목록을 불러오는 중…",
        "Loading post…": "게시글을 불러오는 중…",
        "Previous": "이전",
        "Next": "다음",
        "Page {page} of {pages}": "{page} / {pages} 페이지",
        "Member": "회원",
        "Edited {date}": "수정: {date}",
        "Post updated.": "게시글이 수정되었습니다.",
        "Deleting post…": "게시글을 삭제하는 중…",
        "Delete this post? It will be removed from the board.": "이 글을 삭제하시겠습니까? 게시판에서 삭제됩니다.",
        "Please sign in again. Your text has been kept on this page.": "다시 로그인해 주세요. 작성한 내용은 이 페이지에 유지됩니다.",
        "You cannot make this change. Check your account or reload the page.": "변경할 수 없습니다. 로그인한 계정을 확인하거나 페이지를 새로고침해 주세요.",
        "This board or post is no longer available.": "이 게시판 또는 게시글을 찾을 수 없습니다.",
        "Enter a title of up to 200 characters and content of up to 20,000 characters.": "제목은 200자 이내, 내용은 20,000자 이내로 입력해 주세요.",
        "Community news, questions, and conversations.": "커뮤니티 소식과 질문, 다양한 이야기를 나누는 공간입니다.",
        "Loading boards…": "게시판을 불러오는 중…",
        "No boards are available yet.": "아직 등록된 게시판이 없습니다.",
        "Could not load the boards. Please try again.": "게시판을 불러오지 못했습니다. 다시 시도해 주세요.",
        "Try again": "다시 시도",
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
        document.querySelectorAll("input, select, textarea").forEach(field => field.setCustomValidity(""));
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
