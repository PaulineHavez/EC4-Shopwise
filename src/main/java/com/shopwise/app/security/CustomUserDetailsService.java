package com.shopwise.app.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.shopwise.app.entity.User;
import com.shopwise.app.repository.UserRepository;

/**
 * Tells Spring Security how to load a user from the database.
 * The "username" is the user's email.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())      // BCrypt hash, compared by the PasswordEncoder
                .roles(user.getRole().name())      // -> authority "ROLE_CUSTOMER", "ROLE_MERCHANT"...
                .build();
    }
}
