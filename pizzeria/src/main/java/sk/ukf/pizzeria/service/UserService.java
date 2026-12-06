package sk.ukf.pizzeria.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.ChangePasswordForm;
import sk.ukf.pizzeria.dto.ProfileForm;
import sk.ukf.pizzeria.dto.RegistrationForm;
import sk.ukf.pizzeria.entity.Role;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.entity.UserProfile;
import sk.ukf.pizzeria.exception.ProfileException;
import sk.ukf.pizzeria.exception.RegistrationException;
import sk.ukf.pizzeria.repository.RoleRepository;
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegistrationForm form) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new RegistrationException("confirmPassword", "Heslá sa nezhodujú.");
        }
        if (form.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegistrationException("password", "Heslo je príliš dlhé (najviac 72 bajtov v UTF-8).");
        }

        String email = form.getEmail().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new RegistrationException("email", "Účet s týmto e-mailom už existuje.");
        }
        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("V databáze chýba rola CUSTOMER."));

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole(customerRole);
        user.setActive(true);

        UserProfile profile = new UserProfile();
        profile.setFirstName(form.getFirstName());
        profile.setLastName(form.getLastName());
        profile.setPhone(form.getPhone());
        user.setProfile(profile);

        // User.setProfile sets both sides of the relationship; PERSIST cascades to the profile.
        userRepository.save(user);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public ProfileForm getProfile() {
        User user = getCurrentUser();
        UserProfile profile = user.getProfile();

        ProfileForm form = new ProfileForm();

        if (profile != null) {
            form.setFirstName(profile.getFirstName());
            form.setLastName(profile.getLastName());
            form.setPhone(profile.getPhone());
        }

        return form;
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public String getProfileEmail() {
        return getCurrentUser().getEmail();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public void updateProfile(ProfileForm form) {
        User user = getCurrentUser();
        UserProfile profile = user.getProfile();
        if (profile == null) {
            profile = new UserProfile();
            user.setProfile(profile);
        }

        // The login email is fixed after registration. Only contact/profile data may change.
        profile.setFirstName(form.getFirstName());
        profile.setLastName(form.getLastName());
        profile.setPhone(form.getPhone());

        userRepository.save(user);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public void changePassword(ChangePasswordForm form) {
        User user = getCurrentUser();
        verifyCurrentPassword(user, form.getCurrentPassword());

        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new ProfileException("confirmPassword", "Nové heslá sa nezhodujú.");
        }

        if (form.getNewPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ProfileException("newPassword", "Heslo je príliš dlhé (najviac 72 bajtov v UTF-8).");
        }

        if (passwordEncoder.matches(form.getNewPassword(), user.getPassword())) {
            throw new ProfileException("newPassword", "Nové heslo musí byť odlišné od aktuálneho.");
        }

        user.setPassword(passwordEncoder.encode(form.getNewPassword()));
        userRepository.save(user);
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup je povolený iba prihlásenému používateľovi.");
        }

        // The user ID comes from Spring Security, never from the submitted form.
        return userRepository.findById(principal.getId())
                .filter(user -> user.isActive() && user.getDeletedAt() == null)
                .orElseThrow(() -> new AccessDeniedException("Používateľský účet nie je dostupný."));
    }

    private void verifyCurrentPassword(User user, String password) {
        if (password == null || password.isBlank()) {
            throw new ProfileException("currentPassword", "Zadajte aktuálne heslo.");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(password, user.getPassword())) {
            throw new ProfileException("currentPassword", "Aktuálne heslo nie je správne.");
        }
    }
}