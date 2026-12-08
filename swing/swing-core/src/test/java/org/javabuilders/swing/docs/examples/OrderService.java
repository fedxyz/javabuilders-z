package org.javabuilders.swing.docs.examples;

import java.util.List;

/** The application service the panel needs (e.g. a database access) */
public interface OrderService {

	List<Order> findAll();

	/**
	 * Processes the orders (e.g. a stored procedure) and returns them updated; it may fail. By default there is
	 * nothing to process.
	 */
	default List<Order> process(List<Order> orders) throws Exception {
		return orders;
	}
}
