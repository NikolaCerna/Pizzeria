package sk.ukf.pizzeria.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.RegistrationForm;
import sk.ukf.pizzeria.entity.Role;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.entity.UserProfile;
import sk.ukf.pizzeria.exception.RegistrationException;
import sk.ukf.pizzeria.repository.RoleRepository;
import sk.ukf.pizzeria.repository.UserRepository;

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
            throw new RegistrationException("password", "Heslo je príliš dlhé.");
        }

        String email = form.getEmail().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new RegistrationException("email", "Účet s týmto e-mailom už existuje.");
        }
        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("V databáze chýba rola."));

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

        userRepository.save(user);
    }
}