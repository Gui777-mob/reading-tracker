package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.dto.FieldErrorDto;
import br.edu.unifalmg.readingtracker.dto.LoginRequest;
import br.edu.unifalmg.readingtracker.dto.RegisterRequest;
import br.edu.unifalmg.readingtracker.dto.UserDto;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.exception.ConflictException;
import br.edu.unifalmg.readingtracker.exception.ValidationException;
import br.edu.unifalmg.readingtracker.mapper.EntityMapper;
import br.edu.unifalmg.readingtracker.repository.UserAccountRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * User registration and authentication service (FR-16).
 */
@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CurrentUserService currentUserService;
    private final EntityMapper mapper;

    public AuthService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            CurrentUserService currentUserService,
            EntityMapper mapper
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
    }

    @Transactional
    public UserDto register(RegisterRequest request) {
        List<FieldErrorDto> errors = new ArrayList<>();
        String username = request != null && request.username() != null ? request.username().trim() : "";
        String displayName = request != null && request.displayName() != null ? request.displayName().trim() : "";
        String password = request != null && request.password() != null ? request.password() : "";

        if (username.isEmpty()) {
            errors.add(new FieldErrorDto("username", "Username is required."));
        } else if (!username.matches("^[a-zA-Z0-9._-]{3,50}$")) {
            errors.add(new FieldErrorDto("username", "Username must be 3-50 characters (letters, numbers, ., _, -)."));
        }
        if (displayName.isEmpty()) {
            displayName = username;
        }
        if (password.length() < 6) {
            errors.add(new FieldErrorDto("password", "Password must be at least 6 characters."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username \"" + username + "\" is already taken.");
        }

        UserAccount saved = userAccountRepository.save(
                new UserAccount(username.toLowerCase(), displayName, passwordEncoder.encode(password))
        );
        return mapper.toDto(saved);
    }

    public UserDto authenticate(LoginRequest request) {
        String username = request != null && request.username() != null ? request.username().trim() : "";
        String password = request != null && request.password() != null ? request.password() : "";

        List<FieldErrorDto> errors = new ArrayList<>();
        if (username.isEmpty()) {
            errors.add(new FieldErrorDto("username", "Username is required."));
        }
        if (password.isEmpty()) {
            errors.add(new FieldErrorDto("password", "Password is required."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        UserAccount account = userAccountRepository.findByUsernameIgnoreCase(auth.getName())
                .orElseThrow();
        return mapper.toDto(account);
    }

    public UserDto getCurrentUser() {
        return mapper.toDto(currentUserService.requireCurrentUser());
    }
}
