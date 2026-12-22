package sk.ukf.pizzeria.service;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.AddressForm;
import sk.ukf.pizzeria.dto.AddressView;
import sk.ukf.pizzeria.entity.Address;
import sk.ukf.pizzeria.entity.User;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.AddressRepository;
import sk.ukf.pizzeria.exception.AddressLookupException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class AddressService {

    private final AddressRepository addressRepository;
    private final CurrentUserService currentUserService;
    private final GeocodingService geocodingService;

    public AddressService(
            AddressRepository addressRepository,
            CurrentUserService currentUserService,
            GeocodingService geocodingService
    ) {
        this.addressRepository = addressRepository;
        this.currentUserService = currentUserService;
        this.geocodingService = geocodingService;
    }

    @Transactional(readOnly = true)
    public List<AddressView> getAddresses() {
        return getAddressViews(false);
    }

    @Transactional(readOnly = true)
    public List<AddressView> getDeliveryAddresses() {
        return getAddressViews(true);
    }

    private List<AddressView> getAddressViews(boolean deliveryOnly) {

        User user = currentUserService.getCurrentUser("CUSTOMER");

        return activeAddresses(user).stream()
                .filter(address -> !deliveryOnly || canDeliverTo(address))
                .sorted(
                        Comparator.comparing(Address::isDefaultAddress)
                                .reversed()
                                .thenComparing(Address::getId)
                )
                .map(AddressView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressForm getAddressForm(Long id) {
        Address address = ownAddress(id, currentUserService.getCurrentUser("CUSTOMER"));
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
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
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
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
        Address address = ownAddress(id, user);
        applyForm(address, form);
        ensureDefault(activeAddresses(user));
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
        Address address = ownAddress(id, user);
        List<Address> remaining = activeAddresses(user);
        remaining.removeIf(item -> item.getId().equals(id));
        address.softDelete();
        ensureDefault(remaining);
    }

    @Transactional
    public void setDefault(Long id) {
        User user = currentUserService.getCurrentUserForUpdate("CUSTOMER");
        Address selected = ownAddress(id, user);
        selectDefault(activeAddresses(user), selected);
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
        if (!isDeliveryArea(form.getCity(), form.getCountry())) {

            throw new AddressLookupException(
                    "Pizza sa momentálne doručuje iba v rámci mesta Nitra."
            );
        }
        boolean locationChanged = !Objects.equals(address.getStreet(), form.getStreet())
                || !Objects.equals(address.getHouseNumber(), form.getHouseNumber())
                || !Objects.equals(address.getCity(), form.getCity())
                || !Objects.equals(address.getPostalCode(), form.getPostalCode())
                || !Objects.equals(address.getCountry(), form.getCountry());

        if (locationChanged
                || address.getLatitude() == null
                || address.getLongitude() == null) {

            GeocodingService.Location location =
                    geocodingService.locate(form);

            address.setLatitude(location.latitude());
            address.setLongitude(location.longitude());
            address.setExternalAddressId(location.externalAddressId());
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

    public static boolean isDeliveryArea(String city, String country) {

        return "Nitra".equalsIgnoreCase(city)
                && ("Slovensko".equalsIgnoreCase(country)
                || "Slovakia".equalsIgnoreCase(country)
                || "SK".equalsIgnoreCase(country));
    }

    public static boolean canDeliverTo(Address address) {

        return isDeliveryArea(address.getCity(), address.getCountry())
                && address.getLatitude() != null
                && address.getLongitude() != null;
    }
}