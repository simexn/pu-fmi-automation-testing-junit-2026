package service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.enums.ModelSize;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.service.PriceCalculator;

import java.math.BigDecimal;

public class PriceCalculatorTests {
    private AiModel aiModel;
    private PriceCalculator priceCalculator;

    @BeforeEach
    public void setUp(){
        aiModel = new AiModel("trakia-medium-1", ModelSize.MEDIUM, new BigDecimal("0.40"));

        priceCalculator = new PriceCalculator();
    }

    @Test
    public void testPartnerNoDiscount(){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, 10000, Role.PARTNER);

        BigDecimal expected = new BigDecimal("4.00");
        Assertions.assertEquals(0, calculatedPrice.compareTo(expected));
    }

    @Test
    public void testStudentDiscount(){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, 10000, Role.STUDENT);

        BigDecimal expected = new BigDecimal("2.00");
        Assertions.assertEquals(0, calculatedPrice.compareTo(expected));
    }

    @Test
    public void testTeacherDiscount(){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, 10000, Role.TEACHER);

        BigDecimal expected = new BigDecimal("3.20");
        Assertions.assertEquals(0, calculatedPrice.compareTo(expected));
    }

    @Test
    public void testPhDDiscount(){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, 10000, Role.PHD);

        BigDecimal expected = new BigDecimal("2.80");
        Assertions.assertEquals(0, calculatedPrice.compareTo(expected));
    }

    @Test
    public void testPartnerOnTokenLimit(){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, 1000000, Role.PARTNER);

        Assertions.assertEquals(new BigDecimal("400.00"), calculatedPrice);
    }

    @Test
    public void testPartnerOverTokenLimit(){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, 1000001, Role.PARTNER);

        Assertions.assertEquals(new BigDecimal("360.00"), calculatedPrice);
    }



    @Test
    public void testNullModel(){
        Assertions.assertThrows(ModelRentException.class, () -> {
            priceCalculator.calculate(null, 1000000, Role.STUDENT);
        });
    }

    //Test 1 from homework
    @Test
    public void testNullRole(){
        ModelRentException e = Assertions.assertThrows(ModelRentException.class, () -> {
            priceCalculator.calculate(aiModel, 1000000, null);
        });

        Assertions.assertEquals("Role is required", e.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
            "0",
            "-1",
            "-100"
    })
    public void testNegativeTokens(int tokens){
        ModelRentException e = Assertions.assertThrows(ModelRentException.class, () -> {
            priceCalculator.calculate(aiModel, tokens, Role.STUDENT);
        });

        Assertions.assertEquals("Tokens must be positive", e.getMessage(), e.getMessage());
    }

    //Test 2 from homework
    @ParameterizedTest
    @CsvSource({
            "STUDENT, 2000000, 360.00",
            "PARTNER, 1000000, 400.00",
            "PARTNER, 1000001, 360.00",
            "PHD, 10000, 2.80",
            "TEACHER, 10000, 3.20"
    })
    public void testPriceForDifferentRolesAndTokens(Role role, int tokens, String expectedPrice){
        BigDecimal calculatedPrice = priceCalculator.calculate(aiModel, tokens, role);

        BigDecimal expected = new BigDecimal(expectedPrice);
        Assertions.assertEquals(0, calculatedPrice.compareTo(expected));
    }
}
