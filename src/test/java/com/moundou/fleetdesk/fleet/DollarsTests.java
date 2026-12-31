package com.moundou.fleetdesk.fleet;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DollarsTests {

    @ParameterizedTest
    @CsvSource({"45,4500", "45.5,4550", "45.05,4505", "' 45.00 ',4500", "0,0", "0.01,1"})
    void dollarsBecomeWholeCents(String typed, int cents) {
        assertThat(Dollars.parseCents(typed)).hasValue(cents);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "abc", "-45", "45.005", "$45", "1,000", "99999999"})
    void anythingElseIsNotAnAmount(String typed) {
        assertThat(Dollars.parseCents(typed)).isEmpty();
    }
}
