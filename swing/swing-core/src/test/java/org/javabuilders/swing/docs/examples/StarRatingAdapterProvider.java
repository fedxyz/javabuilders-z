package org.javabuilders.swing.docs.examples;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.function.IntConsumer;

import org.jdesktop.beansbinding.ext.BeanAdapterProvider;

/**
 * Lets data binding see the changes of StarRating.rating. Registered in
 * META-INF/services/org.jdesktop.beansbinding.ext.BeanAdapterProvider
 */
public class StarRatingAdapterProvider implements BeanAdapterProvider {

	private static final String PROPERTY = "rating";

	@Override
	public boolean providesAdapter(Class<?> type, String property) {
		return StarRating.class.isAssignableFrom(type) && PROPERTY.equals(property);
	}

	@Override
	public Object createAdapter(Object source, String property) {
		return new Adapter((StarRating) source);
	}

	@Override
	public Class<?> getAdapterClass(Class<?> type) {
		return StarRating.class.isAssignableFrom(type) ? Adapter.class : null;
	}

	/** Same property as the component (getRating/setRating), plus property change events */
	public static class Adapter {

		private final StarRating component;
		private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
		private final IntConsumer listener;
		private int old;

		public Adapter(StarRating component) {
			this.component = component;
			this.old = component.getRating();
			this.listener = rating -> {
				changes.firePropertyChange(PROPERTY, old, rating);
				old = rating;
			};
		}

		public int getRating() {
			return component.getRating();
		}

		public void setRating(int rating) {
			component.setRating(rating);
		}

		public void addPropertyChangeListener(PropertyChangeListener l) {
			if (changes.getPropertyChangeListeners().length == 0) {
				component.addRatingListener(listener);
			}
			changes.addPropertyChangeListener(l);
		}

		public void removePropertyChangeListener(PropertyChangeListener l) {
			changes.removePropertyChangeListener(l);
			if (changes.getPropertyChangeListeners().length == 0) {
				component.removeRatingListener(listener);
			}
		}
	}
}
