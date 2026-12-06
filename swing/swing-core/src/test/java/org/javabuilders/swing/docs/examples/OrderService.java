package org.javabuilders.swing.docs.examples;

import java.util.List;

/** The application service the panel needs (e.g. a database access) */
public interface OrderService {

	List<Order> findAll();
}
