package com.juanfe.ghalab;

public class Calculator {

    public int sum(int a, int b) {
        return a + b;
    }

    public int divide(int a, int b) {
        if (b == 0) {
            throw new IllegalArgumentException("No se puede dividir por cero");
        }
        return a / b;
    }

    public int multiplicar(int a, int b) {
        return a * b;
    }

    // prueba reto A
}