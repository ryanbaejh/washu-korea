package com.washukorean.community;
import com.washukorean.community.user.PasswordPolicy;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class PasswordPolicyTests {
 @Test void acceptsPassphrasesWithoutCompositionRules() { assertThatCode(()->PasswordPolicy.validate("a quiet walk by the river","a@example.test")).doesNotThrowAnyException(); }
 @Test void enforcesLengthAndRejectsCommonPasswords() {
  assertThatThrownBy(()->PasswordPolicy.validate("short","a@example.test")).isInstanceOf(PasswordPolicy.InvalidPassword.class);
  assertThatThrownBy(()->PasswordPolicy.validate("123456789012345","a@example.test")).isInstanceOf(PasswordPolicy.InvalidPassword.class);
  assertThatThrownBy(()->PasswordPolicy.validate("a".repeat(129),"a@example.test")).isInstanceOf(PasswordPolicy.InvalidPassword.class);
 }
 @Test void supportsLongUnicodePasswordsAndExistingBcryptHashes() {
  var encoder=new PasswordConfig().passwordEncoder();String password="긴 암호 문장 ".repeat(12);
  PasswordPolicy.validate(password,"a@example.test");assertThat(encoder.matches(password,encoder.encode(password))).isTrue();
  String old=new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("old-password");assertThat(encoder.matches("old-password","{bcrypt}"+old)).isTrue();
 }
}
