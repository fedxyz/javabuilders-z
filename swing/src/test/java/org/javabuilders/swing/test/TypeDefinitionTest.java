package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Frame;

import javax.swing.JFrame;

import org.javabuilders.TypeDefinition;
import org.javabuilders.TypeDefinitionClassHierarchyComparator;
import org.junit.jupiter.api.Test;

/**
 * Tests for Type Definitions
 * @author Jacek Furmankiewicz
 *
 */
class TypeDefinitionTest {

	@Test
	void comparator() {
		
		TypeDefinition def0 = new TypeDefinition(Frame.class);
		TypeDefinition def1 = new TypeDefinition(JFrame.class);
		
		TypeDefinitionClassHierarchyComparator comp = new TypeDefinitionClassHierarchyComparator();

		assertThat(comp.compare(def0, def0)).isZero();
		assertThat(comp.compare(def1, def1)).isZero();

		assertThat(comp.compare(def0, def1)).isOne();
		assertThat(comp.compare(def1, def0)).isEqualTo(-1);
		
	}
	
	
}
