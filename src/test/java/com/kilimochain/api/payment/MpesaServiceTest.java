package com.kilimochain.api.payment;

import com.kilimochain.api.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class MpesaServiceTest {

    private MpesaService mpesaService;

    @BeforeEach
    void setUp() {
        mpesaService = new MpesaService(null, null, null, null, null, null);
    }

    @Test
    void testFormatPhoneNumberWithLeadingZero() {
        String result = invokeFormatPhoneNumber("0743445458");
        assertEquals("254743445458", result);
    }

    @Test
    void testFormatPhoneNumberWithCountryCode() {
        String result = invokeFormatPhoneNumber("254743445458");
        assertEquals("254743445458", result);
    }

    @Test
    void testFormatPhoneNumberWithSpaces() {
        String result = invokeFormatPhoneNumber("07 4344 5458");
        assertEquals("254743445458", result);
    }

    @Test
    void testFormatPhoneNumberWithLeadingZeroAndSpaces() {
        String result = invokeFormatPhoneNumber("0 743 445 458");
        assertEquals("254743445458", result);
    }

    @Test
    void testFormatPhoneNumberEmpty() {
        Exception exception = assertThrows(Exception.class, () -> invokeFormatPhoneNumber(""));
        assertTrue(exception.getCause() instanceof InvalidRequestException);
    }

    @Test
    void testFormatPhoneNumberNull() {
        Exception exception = assertThrows(Exception.class, () -> invokeFormatPhoneNumber(null));
        assertTrue(exception.getCause() instanceof InvalidRequestException);
    }

    private String invokeFormatPhoneNumber(String phoneNumber) {
        return (String) ReflectionTestUtils.invokeMethod(mpesaService, "formatPhoneNumber", phoneNumber);
    }
}
