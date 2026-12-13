package sk.ukf.pizzeria.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

/** Resolves the authenticated account inside the calling service transaction. */
@Service
public class CurrentUserService {
    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup je povolený iba prihlásenému používateľovi.");
        }
        return principal.getId();
    }

    public User getCurrentUser() {
        return resolve(null, false);
    }

    public User getCurrentUser(String role) {
        return resolve(role, false);
    }

    // Call only from an existing write transaction; keep the lock until its commit.
    public User getCurrentUserForUpdate(String role) {
        return resolve(role, true);
    }

    private User resolve(String role, boolean forUpdate) {
        Long id = getCurrentUserId();
        return (forUpdate ? userRepository.findByIdForUpdate(id) : userRepository.findById(id))
                .filter(user -> user.isActive() && user.getDeletedAt() == null
                        && (role == null || role.equals(user.getRole().getName())))
                .orElseThrow(() -> new AccessDeniedException("Používateľský účet nie je dostupný."));
    }
}