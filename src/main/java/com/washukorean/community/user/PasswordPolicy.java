package com.washukorean.community.user;
import java.util.Locale;
import java.util.Set;
public final class PasswordPolicy {
    private static final Set<String> COMMON=Set.of("passwordpassword", "password123456789", "123456789012345", "1234567890123456", "qwertyuiopasdfgh", "qwertyuiopasdfghjkl", "iloveyouiloveyou", "washukoreancommunity", "washingtonuniversity");
    public static void validate(String password,String email) {
        int length=password==null?0:password.codePointCount(0,password.length());
        if(length<15 || length>128) throw new InvalidPassword("Use 15–128 characters. Spaces are welcome; no special character combinations are required.");
        String lower=password.toLowerCase(Locale.ROOT);
        if(COMMON.contains(lower) || lower.equals(email.toLowerCase(Locale.ROOT)) || lower.equals(email.split("@")[0].toLowerCase(Locale.ROOT)) || password.codePoints().distinct().count()==1)
            throw new InvalidPassword("Choose a less common password or a longer, unique passphrase.");
    }
    public static class InvalidPassword extends RuntimeException { public InvalidPassword(String message){super(message);} }
}
