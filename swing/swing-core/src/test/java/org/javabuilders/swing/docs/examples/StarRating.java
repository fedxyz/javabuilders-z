package org.javabuilders.swing.docs.examples;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.JComponent;

/**
 * Stands for a third-party component: it notifies changes with its own listener,
 * not with PropertyChangeEvents, so data binding cannot see them without an adapter.
 */
public class StarRating extends JComponent {

	private final List<IntConsumer> listeners = new ArrayList<>();
	private int rating;

	public int getRating() {
		return rating;
	}

	public void setRating(int rating) {
		this.rating = rating;
		listeners.forEach(listener -> listener.accept(rating));
	}

	public void addRatingListener(IntConsumer listener) {
		listeners.add(listener);
	}

	public void removeRatingListener(IntConsumer listener) {
		listeners.remove(listener);
	}
}
