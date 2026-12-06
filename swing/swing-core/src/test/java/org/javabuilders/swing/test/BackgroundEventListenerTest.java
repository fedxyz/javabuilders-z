package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import javax.swing.JButton;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.event.BackgroundEventListener;
import org.javabuilders.event.IBackgroundCallback;
import org.javabuilders.event.IBackgroundProcessingHandler;
import org.javabuilders.swing.handler.event.CommonActionListenerHandler;
import org.javabuilders.swing.handler.property.AbstractButtonActionCommandHandler;
import org.javabuilders.swing.handler.property.AbstractButtonTextHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for the background event listener logic
 */
class BackgroundEventListenerTest {

	private boolean globalStarted = false, globalStopped = false, localStarted = false, localStopped = false, 
		handlerCalled = false, methodCalled = false;

	@BeforeEach
	void setup() {
		globalStarted = false;
		globalStopped = false;
		localStarted = false;
		localStopped = false;
		handlerCalled = false;
		methodCalled = false;
	}

	@Test
	void customListeners() {
		TestBuilderConfig config = new TestBuilderConfig(JButton.class);
		
		config.forType(JButton.class)
			.propertyHandler(AbstractButtonActionCommandHandler.getInstance(),CommonActionListenerHandler.getInstance(),
				new AbstractButtonTextHandler());
		
		config.setBackgroundProcessingHandler(new IBackgroundProcessingHandler() {
			@Override
			public void doInBackground(BuildResult result, Object target, Method method, BackgroundEvent event,
					IBackgroundCallback callbackWhenFinished) throws Exception {
				method.invoke(BackgroundEventListenerTest.this, event);
				handlerCalled = true;
				// the contract of a handler: call back when the task is finished
				callbackWhenFinished.done(null);
			}
		});
		
		config.addBackgroundEventListener(new BackgroundEventListener() {
			@Override
			public void backgroundTaskStarted(BuildResult r, BackgroundEvent evt) {
				globalStarted = true;
			}
			
			@Override
			public void backgroundTaskEnded(BuildResult r, BackgroundEvent evt) {
				globalStopped = true;
			}
		});
		
		
		String yaml =  "JButton(name=button,onAction=backgroundTask)"; 
		
		BuildResult r = Builder.buildFromString(config, this, yaml);
		r.addBackgroundEventListener(new BackgroundEventListener() {
			@Override
			public void backgroundTaskStarted(BuildResult r, BackgroundEvent evt) {
				localStarted = true;
			}
			
			@Override
			public void backgroundTaskEnded(BuildResult r, BackgroundEvent evt) {
				localStopped = true;
			}
		});
		
		JButton button = (JButton) r.get("button");
		assertThat(button).isNotNull();
		
		//invoke action and assert that all the listeners have fired
		button.doClick();

		assertThat(globalStarted).as("Global start not fired").isTrue();
		assertThat(globalStopped).as("Global stop not fired").isTrue();
		assertThat(localStarted).as("Local start not fired").isTrue();
		assertThat(localStopped).as("Local stop not fired").isTrue();
		assertThat(handlerCalled).as("Background handler not called").isTrue();
		assertThat(methodCalled).as("Background method not called").isTrue();
	}
	
	
	@SuppressWarnings("unused")
	@DoInBackground(blocking=false)
	private void backgroundTask(BackgroundEvent evt) {
		methodCalled = true;
	}
}
