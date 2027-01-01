package sk.ukf.pizzeria.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import sk.ukf.pizzeria.dto.AddressForm;
import sk.ukf.pizzeria.exception.AddressLookupException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class GeocodingService {

    private final RestClient restClient;
    private final String apiKey;

    public GeocodingService(
            @Value("${app.geoapify.key:}") String apiKey
    ) {
        this.apiKey = apiKey;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);

        this.restClient = RestClient.builder()
                .baseUrl("https://api.geoapify.com")
                .requestFactory(factory)
                .build();
    }

    public Location locate(AddressForm form) {

        if (apiKey.isBlank()) {
            throw new AddressLookupException(
                    "Overovanie adries momentálne nie je dostupné."
            );
        }

        if (!"Slovensko".equalsIgnoreCase(form.getCountry())
                && !"Slovakia".equalsIgnoreCase(form.getCountry())
                && !"SK".equalsIgnoreCase(form.getCountry())) {

            throw new AddressLookupException(
                    "Doručujeme iba na Slovensku."
            );
        }

        String query = form.getStreet() + " "
                + form.getHouseNumber() + ", "
                + form.getPostalCode() + " "
                + form.getCity() + ", Slovensko";

        GeocodingResponse response;

        try {
            response = restClient.get()
                    .uri(builder -> builder
                            .path("/v1/geocode/search")
                            .queryParam("text", "{address}")
                            .queryParam("format", "json")
                            .queryParam("lang", "sk")
                            .queryParam("filter", "countrycode:sk")
                            .queryParam("limit", 5)
                            .queryParam("apiKey", "{key}")
                            .build(query, apiKey))
                    .retrieve()
                    .body(GeocodingResponse.class);

        } catch (RestClientException ex) {
            throw new AddressLookupException(
                    "Adresu sa momentálne nepodarilo overiť. Skúste to neskôr."
            );
        }

        if (response != null && response.results() != null) {

            for (GeocodingResult result : response.results()) {

                if (matches(form, result)) {

                    String externalId = result.placeId();

                    if (externalId != null && externalId.length() > 100) {
                        externalId = null;
                    }

                    return new Location(
                            result.lat().setScale(6, RoundingMode.HALF_UP),
                            result.lon().setScale(6, RoundingMode.HALF_UP),
                            externalId
                    );
                }
            }
        }

        throw new AddressLookupException(
                "Adresu sa nepodarilo nájsť. Skontrolujte ulicu, číslo domu, mesto a PSČ."
        );
    }

    private boolean matches(AddressForm form, GeocodingResult result) {
        String street = result.street();

        if (street == null || street.isBlank()) {
            street = result.city();
        }

        return ("building".equals(result.resultType())
                || "amenity".equals(result.resultType()))
                && "sk".equalsIgnoreCase(result.countryCode())
                && same(form.getStreet(), street)
                && sameHouseNumber(form.getHouseNumber(), result.houseNumber())
                && same(form.getCity(), result.city())
                && samePostalCode(form.getPostalCode(), result.postalCode())
                && result.lat() != null
                && result.lon() != null;
    }

    private boolean sameHouseNumber(String first, String second) {
        if (same(first, second)) {
            return true;
        }

        if (first == null || second == null) {
            return false;
        }

        if (!first.contains("/") && second.contains("/")) {
            String[] parts = second.split("/");
            return same(first, parts[parts.length - 1]);
        }

        return false;
    }

    private boolean same(String first, String second) {
        return first != null
                && second != null
                && first.strip().equalsIgnoreCase(second.strip());
    }

    private boolean samePostalCode(String first, String second) {
        return first != null
                && second != null
                && first.replaceAll("\\s+", "")
                .equals(second.replaceAll("\\s+", ""));
    }

    public record Location(
            BigDecimal latitude,
            BigDecimal longitude,
            String externalAddressId
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingResponse(
            List<GeocodingResult> results
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingResult(
            String street,
            String city,
            BigDecimal lat,
            BigDecimal lon,

            @JsonProperty("housenumber")
            String houseNumber,

            @JsonProperty("postcode")
            String postalCode,

            @JsonProperty("result_type")
            String resultType,

            @JsonProperty("country_code")
            String countryCode,

            @JsonProperty("place_id")
            String placeId
    ) {}
}