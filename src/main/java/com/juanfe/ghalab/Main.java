package com.juanfe.ghalab;

public class Main {

    public static void main(String[] args) {
        Calculator calculator = new Calculator();

        System.out.println("🧮 gha-lab Calculator");
        System.out.println("2 + 3 = " + calculator.sum(2, 3));
        System.out.println("8 / 2 = " + calculator.divide(8, 2));
        System.out.println("3 x 4 = " + calculator.multiplicar(3, 4));
        System.out.println("Corriendo en: " + System.getProperty("os.name"));
        System.out.println("Con Java: " + System.getProperty("java.version"));
    }
}