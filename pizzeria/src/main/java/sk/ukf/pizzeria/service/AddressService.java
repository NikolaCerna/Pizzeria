package sk.ukf.pizzeria.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.AddressForm;
import sk.ukf.pizzeria.dto.AddressView;
import sk.ukf.pizzeria.entity.Address;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.AddressRepository;
import sk.ukf.pizzeria.repository.UserRepository;
import sk.ukf.pizzeria.security.UserPrincipal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressView> getAddresses() {
        User user = currentCustomer(false);
        return activeAddresses(user).stream()
                .sorted(Comparator.comparing(Address::isDefaultAddress).reversed()
                        .thenComparing(Address::getId))
                .map(AddressView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressForm getAddressForm(Long id) {
        Address address = ownAddress(id, currentCustomer(false));
        AddressForm form = new AddressForm();
        form.setStreet(address.getStreet());
        form.setHouseNumber(address.getHouseNumber());
        form.setCity(address.getCity());
        form.setPostalCode(address.getPostalCode());
        form.setCountry(address.getCountry());
        form.setApartment(address.getApartment());
        form.setDeliveryNote(address.getDeliveryNote());
        return form;
    }

    @Transactional
    public Long create(AddressForm form) {
        User user = currentCustomer(true);
        List<Address> addresses = activeAddresses(user);
        Address address = new Address();
        address.setUser(user);
        applyForm(address, form);
        addresses.add(address);
        ensureDefault(addresses);
        return addressRepository.save(address).getId();
    }

    @Transactional
    public void update(Long id, AddressForm form) {
        User user = currentCustomer(true);
        Address address = ownAddress(id, user);
        applyForm(address, form);
        ensureDefault(activeAddresses(user));
    }

    @Transactional
    public void delete(Long id) {
        User user = currentCustomer(true);
        Address address = ownAddress(id, user);
        List<Address> remaining = activeAddresses(user);
        remaining.removeIf(item -> item.getId().equals(id));
        address.softDelete();
        ensureDefault(remaining);
    }

    @Transactional
    public void setDefault(Long id) {
        User user = currentCustomer(true);
        Address selected = ownAddress(id, user);
        selectDefault(activeAddresses(user), selected);
    }

    private User currentCustomer(boolean forUpdate) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Prístup je povolený iba zákazníkovi.");
        }

        // Lock the customer's row before writes so concurrent address changes cannot create two defaults.
        return (forUpdate ? userRepository.findByIdForUpdate(principal.getId())
                : userRepository.findById(principal.getId()))
                .filter(user -> user.isActive() && user.getDeletedAt() == null
                        && "CUSTOMER".equals(user.getRole().getName()))
                .orElseThrow(() -> new AccessDeniedException("Zákaznícky účet nie je dostupný."));
    }

    private Address ownAddress(Long id, User user) {
        return addressRepository.findByIdAndUserIdAndDeletedAtIsNull(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Adresa sa nenašla."));
    }

    private List<Address> activeAddresses(User user) {
        List<Address> addresses = new ArrayList<>(
                addressRepository.findAllByUserIdAndDeletedAtIsNull(user.getId()));
        addresses.sort(Comparator.comparing(Address::getId));
        return addresses;
    }

    private void ensureDefault(List<Address> addresses) {
        if (addresses.isEmpty()) {
            return;
        }
        Address selected = addresses.stream().filter(Address::isDefaultAddress)
                .findFirst().orElse(addresses.get(0));
        selectDefault(addresses, selected);
    }

    private void selectDefault(List<Address> addresses, Address selected) {
        // All addresses in this list are managed within the same transaction.
        for (Address address : addresses) {
            address.setDefaultAddress(address == selected
                    || (address.getId() != null && address.getId().equals(selected.getId())));
        }
    }

    private void applyForm(Address address, AddressForm form) {
        boolean locationChanged = !Objects.equals(address.getStreet(), form.getStreet())
                || !Objects.equals(address.getHouseNumber(), form.getHouseNumber())
                || !Objects.equals(address.getCity(), form.getCity())
                || !Objects.equals(address.getPostalCode(), form.getPostalCode())
                || !Objects.equals(address.getCountry(), form.getCountry());

        if (locationChanged) {
            // Old coordinates must not point to a different delivery location.
            address.setLatitude(null);
            address.setLongitude(null);
            address.setExternalAddressId(null);
        }

        address.setStreet(form.getStreet());
        address.setHouseNumber(form.getHouseNumber());
        address.setCity(form.getCity());
        address.setPostalCode(form.getPostalCode());
        address.setCountry(form.getCountry());
        address.setApartment(emptyToNull(form.getApartment()));
        address.setDeliveryNote(emptyToNull(form.getDeliveryNote()));
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}