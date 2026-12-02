package com.epam.module4.secretprovider.service;

import com.epam.module4.secretprovider.entity.AppUser;
import com.epam.module4.secretprovider.entity.Emails;
import com.epam.module4.secretprovider.entity.Permission;
import com.epam.module4.secretprovider.repository.AppUserRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads users by email from the database. Their permissions become their authorities.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository repository;

    public AppUserDetailsService(AppUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String email) {
        AppUser user = repository.findByEmail(Emails.normalize(email))
                .orElseThrow(() -> new UsernameNotFoundException("No user with email " + email));
        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(user.getPermissions().stream().map(Permission::name).toArray(String[]::new))
                .build();
    }
}
