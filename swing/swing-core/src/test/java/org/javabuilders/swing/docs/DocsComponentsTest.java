package org.javabuilders.swing.docs;

import static org.junit.Assert.*;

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
import org.junit.Assume;
import org.junit.Test;

/**
 * Checks the statements of docs/components.md
 */
public class DocsComponentsTest {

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
		Assume.assumeFalse("Needs a display", GraphicsEnvironment.isHeadless());
	}

	@Test
	public void frame() {
		needsDisplay();
		BuildResult r = build("JFrame(name=frame, title=Orders, size=800x400, state=max, defaultCloseOperation=exitOnClose):\n" +
			"    - JLabel(name=l, text=x)\n");
		JFrame frame = (JFrame) r.get("frame");
		assertEquals("Orders", frame.getTitle());
		assertEquals(new Dimension(800, 400), frame.getSize());
		assertEquals(Frame.MAXIMIZED_BOTH, frame.getExtendedState());
		assertEquals(WindowConstants.EXIT_ON_CLOSE, frame.getDefaultCloseOperation());
		frame.dispose();
	}

	@Test
	public void dialogPacked() {
		needsDisplay();
		BuildResult r = build("JDialog(name=dialog, title=Edit, modal=true, size=packed, defaultCloseOperation=disposeOnClose):\n" +
			"    - JLabel(name=l, text=Hello)\n");
		JDialog dialog = (JDialog) r.get("dialog");
		assertTrue(dialog.isModal());
		assertTrue(dialog.getWidth() > 0);
		assertEquals(WindowConstants.DISPOSE_ON_CLOSE, dialog.getDefaultCloseOperation());
		dialog.dispose();
	}

	@Test
	public void panelsAndContainers() {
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
		assertEquals("Customer", ((TitledBorder) ((JPanel) r.get("pnlCustomer")).getBorder()).getTitle());

		JScrollPane scroll = (JScrollPane) r.get("scroll");
		assertEquals(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, scroll.getVerticalScrollBarPolicy());
		assertEquals(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER, scroll.getHorizontalScrollBarPolicy());
		assertSame(r.get("txaNotes"), scroll.getViewport().getView());

		JSplitPane split = (JSplitPane) r.get("split");
		assertEquals(JSplitPane.VERTICAL_SPLIT, split.getOrientation());
		assertSame(r.get("top"), split.getTopComponent());
		assertSame(r.get("bottom"), split.getBottomComponent());

		JTabbedPane tabs = (JTabbedPane) r.get("tabs");
		assertEquals("General", tabs.getTitleAt(0));
		assertEquals("General data", tabs.getToolTipTextAt(0));
		assertNotNull(tabs.getIconAt(0));
		assertFalse(tabs.isEnabledAt(1));

		assertEquals("Address", ((JBSeparator) r.get("sepAddress")).getText());
	}

	@Test
	public void menusPopupAndButtonGroup() {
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
		assertEquals(2, ((JPopupMenu) r.get("popup")).getComponentCount());
		JTextArea notes = (JTextArea) r.get("txaNotes");
		MouseListener[] listeners = notes.getMouseListeners();
		assertTrue(listeners.length > new JTextArea().getMouseListeners().length);

		JMenu view = (JMenu) r.get("mnuView");
		assertEquals(4, view.getMenuComponentCount());
		assertTrue(view.getMenuComponent(2) instanceof JSeparator);

		ButtonGroup answer = (ButtonGroup) r.get("answer");
		assertEquals(2, answer.getButtonCount());
		((JRadioButton) r.get("rbNo")).setSelected(true);
		assertFalse(((JRadioButton) r.get("rbYes")).isSelected());
	}

	@Test
	public void tableColumns() {
		BuildResult r = build("JPanel:\n" +
			"    - JScrollPane(name=scroll):\n" +
			"        JTable(name=tblItems, selectionMode=singleSelection, autoResizeMode=autoResizeLastColumn):\n" +
			"            - TableColumn(name=colProduct, headerValue=Product):\n" +
			"                - JComboBox(name=cmbProduct)\n" +
			"            - TableColumn(name=colQuantity, headerValue=Quantity, preferredWidth=60)\n" +
			"            - TableColumn(name=colAmount, headerValue=Amount):\n" +
			"                - AmountRenderer(name=amountRenderer)\n");
		JTable table = (JTable) r.get("tblItems");
		assertEquals(ListSelectionModel.SINGLE_SELECTION, table.getSelectionModel().getSelectionMode());
		assertEquals(JTable.AUTO_RESIZE_LAST_COLUMN, table.getAutoResizeMode());
		assertEquals(3, table.getColumnModel().getColumnCount());
		TableColumn product = table.getColumnModel().getColumn(0);
		assertEquals("Product", product.getHeaderValue());
		assertTrue(product.getCellEditor() instanceof DefaultCellEditor);
		assertSame(r.get("cmbProduct"), ((DefaultCellEditor) product.getCellEditor()).getComponent());
		assertEquals(60, table.getColumnModel().getColumn(1).getPreferredWidth());
		assertSame(amountRenderer, table.getColumnModel().getColumn(2).getCellRenderer());
	}

	@Test
	public void desktopPane() {
		BuildResult r = build("JPanel:\n" +
			"    - JDesktopPane(name=desktop):\n" +
			"        - JInternalFrame(name=frmOrders, title=Orders, visible=true, resizable=true):\n" +
			"            - JLabel(name=lblOrders, text=Orders)\n");
		JDesktopPane desktop = (JDesktopPane) r.get("desktop");
		assertSame(r.get("frmOrders"), desktop.getAllFrames()[0]);
		assertSame(r.get("lblOrders"), ((JInternalFrame) r.get("frmOrders")).getContentPane().getComponent(0));
	}

	@Test
	public void propertyValues() {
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
		assertEquals(new Color(0x808000), l1.getBackground());
		assertEquals(new Color(0xff00ee), l1.getForeground());
		assertEquals(Font.BOLD | Font.ITALIC, l1.getFont().getStyle());
		assertEquals(14, l1.getFont().getSize());
		assertEquals("Arial", l1.getFont().getName());
		assertEquals(SwingConstants.RIGHT, l1.getHorizontalAlignment());

		JLabel l2 = (JLabel) r.get("l2");
		assertEquals(new Color(0xff00ee), l2.getForeground());
		assertEquals(Font.BOLD, l2.getFont().getStyle());
		assertEquals(new Dimension(200, 30), l2.getPreferredSize());
		assertNotNull(l2.getIcon());

		assertEquals(BevelBorder.LOWERED, ((BevelBorder) ((JPanel) r.get("p1")).getBorder()).getBevelType());
		assertEquals(EtchedBorder.RAISED, ((EtchedBorder) ((JPanel) r.get("p2")).getBorder()).getEtchType());
		assertEquals(3, ((LineBorder) ((JPanel) r.get("p3")).getBorder()).getThickness());
		LineBorder red = (LineBorder) ((JPanel) r.get("p4")).getBorder();
		assertEquals(Color.RED, red.getLineColor());
		assertEquals(2, red.getThickness());
		assertEquals(new Color(0xff00ee), ((LineBorder) ((JPanel) r.get("p5")).getBorder()).getLineColor());

		JButton b = (JButton) r.get("b");
		assertNotNull(b.getIcon());
		assertFalse(b.isEnabled());
	}

	@Test
	public void comboBoxStartsEmpty() {
		BuildResult r = build("JPanel:\n    - JComboBox(name=cmbColor)\n");
		assertEquals(0, ((JComboBox<?>) r.get("cmbColor")).getItemCount());
	}

	public static class Icons extends java.util.ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "icon.save", "/org/javabuilders/swing/docs/images/save.png" } };
		}
	}

	@Test
	public void moreValues() {
		SwingJavaBuilder.getConfig().addType("DocsStars", org.javabuilders.swing.docs.examples.StarRating.class);
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, "JPanel:\n" +
			"    - JTable(name=t, dropMode=onOrInsert)\n" +
			"    - JLabel(name=l, font=bold)\n" +
			"    - JButton(name=b, icon=icon.save)\n" +
			"    - DocsStars(name=stars, rating=4)\n", new Icons());
		assertEquals(javax.swing.DropMode.ON_OR_INSERT, ((JTable) r.get("t")).getDropMode());
		assertEquals(new JLabel().getFont().getSize(), ((JLabel) r.get("l")).getFont().getSize());
		assertNotNull(((JButton) r.get("b")).getIcon());
		assertEquals(4, ((org.javabuilders.swing.docs.examples.StarRating) r.get("stars")).getRating());
	}

	@Test
	public void widthAndHeight() {
		needsDisplay();
		BuildResult r = build("JDialog(name=dialog, width=300, height=200):\n    - JLabel(name=l, text=x)\n");
		JDialog dialog = (JDialog) r.get("dialog");
		assertEquals(new Dimension(300, 200), dialog.getSize());
		dialog.dispose();
	}
}
