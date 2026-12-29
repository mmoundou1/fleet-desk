package com.moundou.fleetdesk.fleet;

import com.moundou.fleetdesk.fleet.CheckedForm.Invalid;
import com.moundou.fleetdesk.fleet.CheckedForm.Valid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fast suite. Step 2: is every field filled in and valid? The tests check WHICH fields have
 * an error and that each has a message. The wording is yours.
 */
class VehicleFormCheckerTests {

    @Test
    void aCorrectFormBecomesAVehicle() {                                           // T-Vehicle-1a
        assertThat(check(Map.of())).isEqualTo(new Valid(new NewVehicle(
                "VEH-0061", "ABC-1234", "Toyota", "Corolla", 2024, Category.ECONOMY_CAR, 5, 4500, 32450, 3)));
    }

    @Test
    void spacesAreTrimmedAndTheTwoIdentifiersAreUpperCased() {
        CheckedForm result = check(Map.of("fleetId", " veh-0061 ", "registrationNumber", "abc-1234", "model", " Corolla "));

        assertThat(result).isInstanceOfSatisfying(Valid.class, valid -> {
            assertThat(valid.vehicle().fleetId()).isEqualTo("VEH-0061");
            assertThat(valid.vehicle().registrationNumber()).isEqualTo("ABC-1234");
            assertThat(valid.vehicle().model()).isEqualTo("Corolla");
        });
    }

    @ParameterizedTest
    @CsvSource({
            "year, 1980", "year, 2099",
            "seats, 1",
            "dailyRate, 0.01",
            "mileage, 0",                    // a brand-new car
            "fuelLevel, 0", "fuelLevel, 4",
            "category, CARGO_VAN"})
    void theLimitsAreAccepted(String field, String value) {
        assertThat(check(Map.of(field, value))).isInstanceOf(Valid.class);
    }

    @ParameterizedTest
    @CsvSource({
            "year, 1979", "year, 2100", "year, 24", "year, abc",
            "seats, 0", "seats, 2.5", "seats, 99999999999",
            "dailyRate, 0", "dailyRate, -45", "dailyRate, 45.005",
            "mileage, -1", "mileage, 32 450",
            "fuelLevel, 5", "fuelLevel, -1",
            "category, SPACESHIP"})          // T-Vehicle-4a
    void anImpossibleValueIsAnErrorOnItsOwnField(String field, String value) {
        assertThat(errorsOf(check(Map.of(field, value)))).containsOnlyKeys(field);
    }

    @ParameterizedTest
    @CsvSource({"fleetId", "registrationNumber", "make", "model", "year", "category", "seats", "dailyRate", "mileage", "fuelLevel"})
    void everyFieldIsRequired(String field) {
        assertThat(errorsOf(check(Map.of(field, "   ")))).containsOnlyKeys(field);
    }

    @Test
    void everyErrorIsReportedAtOnce() {
        assertThat(errorsOf(check(Map.of("make", "", "seats", "0", "mileage", "-1"))))
                .containsOnlyKeys("make", "seats", "mileage")
                .allSatisfy((field, message) -> assertThat(message).isNotBlank());
    }

    @Test
    void aRequestMadeByHandWithNoFieldsAtAllIsInvalidNotACrash() {
        VehicleForm empty = new VehicleForm(null, null, null, null, null, null, null, null, null, null);

        assertThat(errorsOf(VehicleFormChecker.check(empty)).keySet()).isEqualTo(Set.of(
                "fleetId", "registrationNumber", "make", "model", "year", "category", "seats", "dailyRate", "mileage", "fuelLevel"));
    }

    /** Checks a correct form with some of its fields changed. */
    private static CheckedForm check(Map<String, String> changes) {
        return VehicleFormChecker.check(formWith(changes));
    }

    static VehicleForm formWith(Map<String, String> changes) {
        Map<String, String> f = new HashMap<>(Map.of(
                "fleetId", "VEH-0061", "registrationNumber", "ABC-1234", "make", "Toyota", "model", "Corolla",
                "year", "2024", "category", "ECONOMY_CAR", "seats", "5", "dailyRate", "45.00",
                "mileage", "32450", "fuelLevel", "3"));
        f.putAll(changes);
        return new VehicleForm(f.get("fleetId"), f.get("registrationNumber"), f.get("make"), f.get("model"), f.get("year"),
                f.get("category"), f.get("seats"), f.get("dailyRate"), f.get("mileage"), f.get("fuelLevel"));
    }

    private static Map<String, String> errorsOf(CheckedForm result) {
        assertThat(result).isInstanceOf(Invalid.class);
        return ((Invalid) result).errors();
    }
}
