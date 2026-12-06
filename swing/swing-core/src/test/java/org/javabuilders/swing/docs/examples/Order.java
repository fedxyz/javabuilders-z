package org.javabuilders.swing.docs.examples;

import java.math.BigDecimal;

public record Order(String number, String customer, BigDecimal total) {
}
