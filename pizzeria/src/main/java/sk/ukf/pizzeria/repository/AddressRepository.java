package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.Address;

import java.util.List;
import java.util.Optional;

public interface AddressRepository
        extends JpaRepository<Address, Long> {

    List<Address> findAllByUserIdAndDeletedAtIsNull(Long userId);

    Optional<Address> findByIdAndUserIdAndDeletedAtIsNull(
            Long id,
            Long userId
    );

    List<Address> findAllByUserIdAndDefaultAddressTrueAndDeletedAtIsNull(
            Long userId
    );
}