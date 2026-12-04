package com.nextstop.security;

import com.nextstop.user.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    public DatabaseUserDetailsService(UserRepository users){this.users=users;}
    @Override public UserDetails loadUserByUsername(String username)throws UsernameNotFoundException{
        var u=users.findByUsernameIgnoreCase(username).orElseThrow(()->new UsernameNotFoundException("Invalid username or password."));
        return User.withUsername(u.getUsername()).password(u.getPasswordHash()).disabled(!u.isEnabled())
          .authorities(new SimpleGrantedAuthority("ROLE_"+u.getRole().name())).build();
    }
}
