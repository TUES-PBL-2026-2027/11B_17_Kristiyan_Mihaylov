package com.trustage.company.dto.request;

import com.trustage.company.entity.enums.ServiceType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CreateCompanyRequestTests {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest
    @ValueSource(strings = {"123456789", "1234567890123"})
    void acceptsValidCompany(String EIK) {
        assertThat(validator.validate(request("Ремонти ЕООД", EIK, "0888123456"))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "'', 123456789, 0888123456, companyName",
            "Ремонти, 12345678, 0888123456, EIK",
            "Ремонти, 1234567890, 0888123456, EIK",
            "Ремонти, 123456789, 12345, phoneNumber"
    })
    void rejectsInvalidField(String name, String EIK, String phone, String invalidField) {
        assertThat(validator.validate(request(name, EIK, phone)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsOnly(invalidField);
    }

    @Test
    void requiresServiceType() {
        var request = new CreateCompanyRequest("Ремонти", "123456789", null, null, "0888123456", "София");

        assertThat(validator.validate(request)).hasSize(1);
    }

    private CreateCompanyRequest request(String name, String EIK, String phone) {
        return new CreateCompanyRequest(name, EIK, ServiceType.PLUMBING, null, phone, "София");
    }
}
