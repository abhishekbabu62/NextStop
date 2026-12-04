package com.nextstop.admin;

import com.nextstop.user.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InitialAdminSetup implements ApplicationRunner {
 private final UserRepository users;private final PasswordEncoder encoder;private final Environment env;
 public InitialAdminSetup(UserRepository users,PasswordEncoder encoder,Environment env){this.users=users;this.encoder=encoder;this.env=env;}
 @Override @Transactional public void run(ApplicationArguments args){String password=env.getProperty("INITIAL_ADMIN_PASSWORD");if(password==null||password.isBlank()){if(env.matchesProfiles("prod")&&!users.existsByRoleAndEnabledTrue(Role.SUPER_ADMIN))throw new IllegalStateException("Set INITIAL_ADMIN_PASSWORD to create the first production administrator.");return;}int bytes=password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;if(password.length()<16||bytes>72)throw new IllegalStateException("INITIAL_ADMIN_PASSWORD must be at least 16 characters and no more than 72 UTF-8 bytes.");String username=env.getProperty("INITIAL_ADMIN_USERNAME","admin").trim().toLowerCase();String email=env.getProperty("INITIAL_ADMIN_EMAIL","admin@example.invalid").trim().toLowerCase();if(!users.existsByUsernameIgnoreCase(username))users.save(new AppUser(username,email,encoder.encode(password),Role.SUPER_ADMIN));}
}
