package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseListener;

import javax.swing.ButtonGroup;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDesktopPane;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.border.BevelBorder;
import javax.swing.border.EtchedBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.controls.JBSeparator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/components.md
 */
class DocsComponentsTest {

	/** A cell renderer for the table example */
	public static class AmountRenderer extends DefaultTableCellRenderer {
		public AmountRenderer() {
			setHorizontalAlignment(SwingConstants.RIGHT);
		}
	}

	private AmountRenderer amountRenderer;

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml);
	}

	private static void needsDisplay() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Needs a display");
	}

	@Test
	void frame() {
		needsDisplay();
		BuildResult r = build("JFrame(name=frame, title=Orders, size=800x400, state=max, defaultCloseOperation=exitOnClose):\n" +
			"    - JLabel(name=l, text=x)\n");
		JFrame frame = (JFrame) r.get("frame");
		assertThat(frame.getTitle()).isEqualTo("Orders");
		assertThat(frame.getSize()).isEqualTo(new Dimension(800, 400));
		assertThat(frame.getExtendedState()).isEqualTo(Frame.MAXIMIZED_BOTH);
		assertThat(frame.getDefaultCloseOperation()).isEqualTo(WindowConstants.EXIT_ON_CLOSE);
		frame.dispose();
	}

	@Test
	void dialogPacked() {
		needsDisplay();
		BuildResult r = build("JDialog(name=dialog, title=Edit, modal=true, size=packed, defaultCloseOperation=disposeOnClose):\n" +
			"    - JLabel(name=l, text=Hello)\n");
		JDialog dialog = (JDialog) r.get("dialog");
		assertThat(dialog.isModal()).isTrue();
		assertThat(dialog.getWidth()).isGreaterThan(0);
		assertThat(dialog.getDefaultCloseOperation()).isEqualTo(WindowConstants.DISPOSE_ON_CLOSE);
		dialog.dispose();
	}

	@Test
	void panelsAndContainers() {
		BuildResult r = build("JPanel:\n" +
			"    - JPanel(name=pnlCustomer, groupTitle=Customer)\n" +
			"    - JScrollPane(name=scroll, vScrollBar=always, hScrollBar=never):\n" +
			"        JTextArea(name=txaNotes)\n" +
			"    - JSplitPane(name=split, orientation=verticalSplit, resizeWeight=0.5):\n" +
			"        - JPanel(name=top)\n" +
			"        - JPanel(name=bottom)\n" +
			"    - JTabbedPane(name=tabs):\n" +
			"        - JPanel(name=tabGeneral, tabTitle=General, tabToolTip=General data, tabIcon=images/save.png)\n" +
			"        - JPanel(name=tabNotes, tabTitle=Notes, tabEnabled=false)\n" +
			"    - JBSeparator(name=sepAddress, text=Address)\n");
		assertThat(((TitledBorder) ((JPanel) r.get("pnlCustomer")).getBorder()).getTitle()).isEqualTo("Customer");

		JScrollPane scroll = (JScrollPane) r.get("scroll");
		assertThat(scroll.getVerticalScrollBarPolicy()).isEqualTo(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
		assertThat(scroll.getHorizontalScrollBarPolicy()).isEqualTo(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		assertThat(scroll.getViewport().getView()).isSameAs(r.get("txaNotes"));

		JSplitPane split = (JSplitPane) r.get("split");
		assertThat(split.getOrientation()).isEqualTo(JSplitPane.VERTICAL_SPLIT);
		assertThat(split.getTopComponent()).isSameAs(r.get("top"));
		assertThat(split.getBottomComponent()).isSameAs(r.get("bottom"));

		JTabbedPane tabs = (JTabbedPane) r.get("tabs");
		assertThat(tabs.getTitleAt(0)).isEqualTo("General");
		assertThat(tabs.getToolTipTextAt(0)).isEqualTo("General data");
		assertThat(tabs.getIconAt(0)).isNotNull();
		assertThat(tabs.isEnabledAt(1)).isFalse();

		assertThat(((JBSeparator) r.get("sepAddress")).getText()).isEqualTo("Address");
	}

	@Test
	void menusPopupAndButtonGroup() {
		BuildResult r = build("JPanel:\n" +
			"    - JPopupMenu(name=popup):\n" +
			"        - JMenuItem(name=mnuCopy, text=Copy)\n" +
			"        - JMenuItem(name=mnuPaste, text=Paste)\n" +
			"    - JTextArea(name=txaNotes, popupMenu=popup)\n" +
			"    - JMenu(name=mnuView, text=View):\n" +
			"        - JRadioButtonMenuItem(name=mnuList, text=List, selected=true)\n" +
			"        - JRadioButtonMenuItem(name=mnuGrid, text=Grid)\n" +
			"        - ButtonGroup: [mnuList, mnuGrid]\n" +
			"        - JSeparator()\n" +
			"        - JMenuItem(name=mnuRefresh, text=Refresh)\n" +
			"    - JRadioButton(name=rbYes, text=Yes, selected=true)\n" +
			"    - JRadioButton(name=rbNo, text=No)\n" +
			"    - ButtonGroup(name=answer): [rbYes, rbNo]\n");
		assertThat(((JPopupMenu) r.get("popup")).getComponentCount()).isEqualTo(2);
		JTextArea notes = (JTextArea) r.get("txaNotes");
		MouseListener[] listeners = notes.getMouseListeners();
		assertThat(listeners.length).isGreaterThan(new JTextArea().getMouseListeners().length);

		JMenu view = (JMenu) r.get("mnuView");
		assertThat(view.getMenuComponentCount()).isEqualTo(4);
		assertThat(view.getMenuComponent(2)).isInstanceOf(JSeparator.class);

		ButtonGroup answer = (ButtonGroup) r.get("answer");
		assertThat(answer.getButtonCount()).isEqualTo(2);
		((JRadioButton) r.get("rbNo")).setSelected(true);
		assertThat(((JRadioButton) r.get("rbYes")).isSelected()).isFalse();
	}

	@Test
	void tableColumns() {
		BuildResult r = build("JPanel:\n" +
			"    - JScrollPane(name=scroll):\n" +
			"        JTable(name=tblItems, selectionMode=singleSelection, autoResizeMode=autoResizeLastColumn):\n" +
			"            - TableColumn(name=colProduct, headerValue=Product):\n" +
			"                - JComboBox(name=cmbProduct)\n" +
			"            - TableColumn(name=colQuantity, headerValue=Quantity, preferredWidth=60)\n" +
			"            - TableColumn(name=colAmount, headerValue=Amount):\n" +
			"                - AmountRenderer(name=amountRenderer)\n");
		JTable table = (JTable) r.get("tblItems");
		assertThat(table.getSelectionModel().getSelectionMode()).isEqualTo(ListSelectionModel.SINGLE_SELECTION);
		assertThat(table.getAutoResizeMode()).isEqualTo(JTable.AUTO_RESIZE_LAST_COLUMN);
		assertThat(table.getColumnModel().getColumnCount()).isEqualTo(3);
		TableColumn product = table.getColumnModel().getColumn(0);
		assertThat(product.getHeaderValue()).isEqualTo("Product");
		assertThat(product.getCellEditor()).isInstanceOf(DefaultCellEditor.class);
		assertThat(((DefaultCellEditor) product.getCellEditor()).getComponent()).isSameAs(r.get("cmbProduct"));
		assertThat(table.getColumnModel().getColumn(1).getPreferredWidth()).isEqualTo(60);
		assertThat(table.getColumnModel().getColumn(2).getCellRenderer()).isSameAs(amountRenderer);
	}

	@Test
	void desktopPane() {
		BuildResult r = build("JPanel:\n" +
			"    - JDesktopPane(name=desktop):\n" +
			"        - JInternalFrame(name=frmOrders, title=Orders, visible=true, resizable=true):\n" +
			"            - JLabel(name=lblOrders, text=Orders)\n");
		JDesktopPane desktop = (JDesktopPane) r.get("desktop");
		assertThat(desktop.getAllFrames()[0]).isSameAs(r.get("frmOrders"));
		assertThat(((JInternalFrame) r.get("frmOrders")).getContentPane().getComponent(0)).isSameAs(r.get("lblOrders"));
	}

	@Test
	void propertyValues() {
		BuildResult r = build("JPanel:\n" +
			"    - JLabel(name=l1, background=olive, foreground=ff00ee, font=italic bold 14pt Arial, horizontalAlignment=right)\n" +
			"    - JLabel(name=l2, foreground=f0e, font=bold, preferredSize=200x30, icon=images/save.png)\n" +
			"    - JPanel(name=p1, border=loweredBevel)\n" +
			"    - JPanel(name=p2, border=raisedEtched)\n" +
			"    - JPanel(name=p3, border=3)\n" +
			"    - JPanel(name=p4, border=red 2)\n" +
			"    - JPanel(name=p5, border=ff00ee 1)\n" +
			"    - JButton(name=b, icon=/org/javabuilders/swing/docs/images/save.png, enabled=false, toolTipText=Not now)\n");
		JLabel l1 = (JLabel) r.get("l1");
		assertThat(l1.getBackground()).isEqualTo(new Color(0x808000));
		assertThat(l1.getForeground()).isEqualTo(new Color(0xff00ee));
		assertThat(l1.getFont().getStyle()).isEqualTo(Font.BOLD | Font.ITALIC);
		assertThat(l1.getFont().getSize()).isEqualTo(14);
		assertThat(l1.getFont().getName()).isEqualTo("Arial");
		assertThat(l1.getHorizontalAlignment()).isEqualTo(SwingConstants.RIGHT);

		JLabel l2 = (JLabel) r.get("l2");
		assertThat(l2.getForeground()).isEqualTo(new Color(0xff00ee));
		assertThat(l2.getFont().getStyle()).isEqualTo(Font.BOLD);
		assertThat(l2.getPreferredSize()).isEqualTo(new Dimension(200, 30));
		assertThat(l2.getIcon()).isNotNull();

		assertThat(((BevelBorder) ((JPanel) r.get("p1")).getBorder()).getBevelType()).isEqualTo(BevelBorder.LOWERED);
		assertThat(((EtchedBorder) ((JPanel) r.get("p2")).getBorder()).getEtchType()).isEqualTo(EtchedBorder.RAISED);
		assertThat(((LineBorder) ((JPanel) r.get("p3")).getBorder()).getThickness()).isEqualTo(3);
		LineBorder red = (LineBorder) ((JPanel) r.get("p4")).getBorder();
		assertThat(red.getLineColor()).isEqualTo(Color.RED);
		assertThat(red.getThickness()).isEqualTo(2);
		assertThat(((LineBorder) ((JPanel) r.get("p5")).getBorder()).getLineColor()).isEqualTo(new Color(0xff00ee));

		JButton b = (JButton) r.get("b");
		assertThat(b.getIcon()).isNotNull();
		assertThat(b.isEnabled()).isFalse();
	}

	@Test
	void comboBoxStartsEmpty() {
		BuildResult r = build("JPanel:\n    - JComboBox(name=cmbColor)\n");
		assertThat(((JComboBox<?>) r.get("cmbColor")).getItemCount()).isZero();
	}

	public static class Icons extends java.util.ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "icon.save", "/org/javabuilders/swing/docs/images/save.png" } };
		}
	}

	@Test
	void moreValues() {
		SwingJavaBuilder.getConfig().addType("DocsStars", org.javabuilders.swing.docs.examples.StarRating.class);
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, "JPanel:\n" +
			"    - JTable(name=t, dropMode=onOrInsert)\n" +
			"    - JLabel(name=l, font=bold)\n" +
			"    - JButton(name=b, icon=icon.save)\n" +
			"    - DocsStars(name=stars, rating=4)\n", new Icons());
		assertThat(((JTable) r.get("t")).getDropMode()).isEqualTo(javax.swing.DropMode.ON_OR_INSERT);
		assertThat(((JLabel) r.get("l")).getFont().getSize()).isEqualTo(new JLabel().getFont().getSize());
		assertThat(((JButton) r.get("b")).getIcon()).isNotNull();
		assertThat(((org.javabuilders.swing.docs.examples.StarRating) r.get("stars")).getRating()).isEqualTo(4);
	}

	@Test
	void widthAndHeight() {
		needsDisplay();
		BuildResult r = build("JDialog(name=dialog, width=300, height=200):\n    - JLabel(name=l, text=x)\n");
		JDialog dialog = (JDialog) r.get("dialog");
		assertThat(dialog.getSize()).isEqualTo(new Dimension(300, 200));
		dialog.dispose();
	}
}
