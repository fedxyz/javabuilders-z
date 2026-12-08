package org.javabuilders.swing.docs.examples;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

public class OrdersTableModel extends AbstractTableModel {

	private static final String[] COLUMNS = { "Number", "Customer", "Total" };

	private List<Order> orders = new ArrayList<>();

	public void setOrders(List<Order> orders) {
		this.orders = new ArrayList<>(orders);
		fireTableDataChanged();
	}

	public Order getOrderAt(int row) {
		return orders.get(row);
	}

	@Override
	public int getRowCount() {
		return orders.size();
	}

	@Override
	public int getColumnCount() {
		return COLUMNS.length;
	}

	@Override
	public String getColumnName(int column) {
		return COLUMNS[column];
	}

	@Override
	public Object getValueAt(int row, int column) {
		Order order = orders.get(row);
		return switch (column) {
			case 0 -> order.number();
			case 1 -> order.customer();
			default -> order.total();
		};
	}
}
