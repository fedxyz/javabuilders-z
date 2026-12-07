package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import javax.swing.JTable;
import javax.swing.table.TableModel;

import org.javabuilders.BuildResult;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.junit.jupiter.api.Test;

/**
 * Binding a list to JTable.model is not supported: it must be ignored (with a warning in the log)
 * without failing the build or replacing the table model.
 */
public class JTableModelBindingTest {

	private final List<String> rows = Arrays.asList("a", "b");

	public List<String> getRows() {
		return rows;
	}

	@Test
	void modelBindingIsIgnored() {
		BuildResult r = new SwingYamlBuilder("JScrollPane(name=pane):") {{
			___("JTable(name=table)");
			bind();
			___("- table.model: this.rows");
		}}.build(this);

		JTable table = (JTable) r.get("table");
		TableModel model = table.getModel();
		assertThat(model.getRowCount()).isZero();
	}
}
