package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.exception.ResourceNotFoundException;
import br.edu.unifalmg.readingtracker.repository.UserAccountRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Resolves the currently authenticated user (FR-16).
 * Falls back to the default seeded reader account when called outside a security context (e.g., direct service tests).
 */
@Service
public class CurrentUserService {

    public static final String DEFAULT_USERNAME = "reader";

    private final UserAccountRepository userAccountRepository;

    public CurrentUserService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public UserAccount requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return userAccountRepository.findByUsernameIgnoreCase(auth.getName())
                    .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + auth.getName()));
        }
        return userAccountRepository.findByUsernameIgnoreCase(DEFAULT_USERNAME)
                .orElseThrow(() -> new ResourceNotFoundException("Default user account not initialized."));
    }
}
