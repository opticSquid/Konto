package bank.konto.accountservice.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import bank.konto.accountservice.errors.DataAssertionError;
import lombok.RequiredArgsConstructor;

@SpringBootTest
@RequiredArgsConstructor
public class AccountUtilTest {
    private final AccountUtil accountUtil;

    @Test
    void testCreateIBANAccountNumber_CountryCodeLessThan2Characters() {
        var ex = assertThrowsExactly(DataAssertionError.class, () -> {
            accountUtil.createIBANAccountNumber("I", 214536);
        });
        assertEquals("country code should strictly be of 2 characters", ex.getMessage());
    }
}
