package com.juanfe.ghalab;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalculatorTest {

    private final Calculator calculator = new Calculator();

    @Test
    void sumaDosNumeros() {
        assertEquals(999, calculator.sum(2, 3));
    }

    @Test
    void divideDosNumeros() {
        assertEquals(4, calculator.divide(8, 2));
    }

    @Test
    void dividirPorCeroLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> calculator.divide(5, 0));
    }

    @Test
    void multiplicarDosNumeros() {
        assertEquals(12, calculator.multiplicar(3, 4));
    }

}