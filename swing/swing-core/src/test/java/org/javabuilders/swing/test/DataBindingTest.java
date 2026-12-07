package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

import org.javabuilders.BuildResult;
import org.javabuilders.event.IBindingListener;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.test.issues.resources.BindingPanel;
import org.javabuilders.swing.test.issues.resources.Book;
import org.javabuilders.swing.test.resources.Author;
import org.javabuilders.swing.test.resources.AuthorsPanel;
import org.javabuilders.swing.test.resources.BooksPanel;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.jdesktop.beansbinding.AutoBinding.UpdateStrategy;
import org.jdesktop.beansbinding.BeanProperty;
import org.jdesktop.beansbinding.Binding;
import org.jdesktop.swingbinding.JComboBoxBinding;
import org.jdesktop.swingbinding.JListBinding;
import org.jdesktop.swingbinding.JTableBinding;
import org.jdesktop.swingbinding.SwingBindings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Data binding tests
 */
class DataBindingTest {

	private List<Book> books = new LinkedList<Book>();

	@BeforeEach
	void setup() {
		Book book1 = new Book("Charles Darwin","The Origin of Species",14.99);
		books.add(book1);
		Book book2 = new Book("Carl Sagan","Cosmos",8.99);
		books.add(book2);	
	}

	@AfterEach
	void teardown() {
		books.clear();
	}

	@Test
	void jComboBoxBeansBinding() {
		JComboBox box = new JComboBox();
	
		@SuppressWarnings("rawtypes")
		JComboBoxBinding binding = SwingBindings.createJComboBoxBinding(UpdateStrategy.READ_WRITE,
				books, box);
		binding.bind();

		assertThat(box.getItemCount()).isEqualTo(books.size());
		assertThat(box.getItemAt(0)).hasToString("Charles Darwin: The Origin of Species");
		assertThat(box.getItemAt(1)).hasToString("Carl Sagan: Cosmos");
	}


	@Test
	void jComboBoxModel() {

		BooksPanel panel = new BooksPanel();
		panel.setBooks(books);
		
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JComboBox(name=box)");
			bind();
			___("- box.model: this.books");
		}}.build(panel);
		
		JComboBox box = (JComboBox) r.get("box");
		assertThat(box).isNotNull();

		assertThat(panel.getBooks()).hasSize(books.size());
		assertThat(box.getItemCount()).isEqualTo(books.size());
		assertThat(box.getItemAt(0)).hasToString("Charles Darwin: The Origin of Species");
		assertThat(box.getItemAt(1)).hasToString("Carl Sagan: Cosmos");
	}

	@Test
	void jListBeansBinding() {
		JList list = new JList();
		
		JListBinding<Book, ?, ?> binding = SwingBindings.createJListBinding(UpdateStrategy.READ_WRITE, books, list);
		binding.bind();

		assertThat(list.getModel().getSize()).isEqualTo(books.size());
		assertThat(list.getModel().getElementAt(0)).hasToString("Charles Darwin: The Origin of Species");
		assertThat(list.getModel().getElementAt(1)).hasToString("Carl Sagan: Cosmos");

	}

	@Test
	void jListModel() {

		BooksPanel panel = new BooksPanel();
		panel.setBooks(books);
		
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JList(name=list)");
			bind();
			___("- list.model: this.books");
		}}.build(panel);
		
		JList list = (JList) r.get("list");
		assertThat(list).isNotNull();

		assertThat(panel.getBooks()).hasSize(books.size());
		assertThat(list.getModel().getSize()).isEqualTo(books.size());
		assertThat(list.getModel().getElementAt(0)).hasToString("Charles Darwin: The Origin of Species");
		assertThat(list.getModel().getElementAt(1)).hasToString("Carl Sagan: Cosmos");
	}

	@Test
	@Disabled
	void jListNestedModel() {
		AuthorsPanel panel = new AuthorsPanel();
		
		JList authors = (JList) panel.result.get("authors");
		assertThat(authors).isNotNull();
		JList books = (JList) panel.result.get("books");
		assertThat(books).isNotNull();
		JTextField firstName = (JTextField) panel.result.get("firstName");
		assertThat(firstName).isNotNull();
		JTextField lastName = (JTextField) panel.result.get("lastName");
		assertThat(lastName).isNotNull();
		JTextField bookTitle = (JTextField) panel.result.get("bookTitle");
		assertThat(bookTitle).isNotNull();
		
		List<Author> list = panel.getAuthors();
		assertThat(authors.getModel().getSize()).isEqualTo(list.size());
		
		for(Author author : list) {

			authors.setSelectedValue(author, true);

			assertThat(authors.getSelectedValue()).isEqualTo(author);

			assertThat(firstName.getText()).isEqualTo(author.getFirstName());
			assertThat(lastName.getText()).isEqualTo(author.getLastName());
			
			List<Book> authorBooks = author.getBooks();
			assertThat(books.getModel().getSize()).isEqualTo(authorBooks.size());
			
			for(Book book : authorBooks) {
				books.setSelectedValue(book,true);
				assertThat(bookTitle.getText()).isEqualTo(book.getTitle());
			}
		}
	}

	@SuppressWarnings("unchecked")
	@Test
	void jTableBeansBinding() {
		BooksPanel panel = new BooksPanel();
		panel.setBooks(books);
		
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JTable(name=table)");
		}}.build(panel);

		JTable table = (JTable) r.get("table");
		assertThat(table).isNotNull();
		TableModel model = table.getModel();
		
		//create columns
		TableColumn col = new TableColumn(0);
		col.setHeaderValue("Author Column");
		table.getColumnModel().addColumn(col);
		
		@SuppressWarnings("rawtypes")
		JTableBinding bind = SwingBindings.createJTableBinding(UpdateStrategy.READ_WRITE, books, table);
		bind.addColumnBinding(0, BeanProperty.create("author")).setColumnClass(String.class).setEditable(true);
		bind.addColumnBinding(1, BeanProperty.create("title")).setColumnClass(String.class).setEditable(true);
		bind.addColumnBinding(2, BeanProperty.create("price")).setColumnClass(double.class).setEditable(true);
		bind.bind();

		assertThat(table.getRowCount()).isEqualTo(books.size());
		assertThat(table.getColumnCount()).isEqualTo(3);
		
		//check values
		for(int i = 0; i < table.getRowCount();i++) {
			Book book = books.get(i);
			assertThat(table.getValueAt(i, 0)).isEqualTo(book.getAuthor());
			assertThat(table.getValueAt(i, 1)).isEqualTo(book.getTitle());
			assertThat(table.getValueAt(i, 2)).isEqualTo(book.getPrice());
		}

		//BB overrides the default model
		assertThat(table.getModel()).isNotEqualTo(model);

		//BB overrides the table column
		assertThat(table.getColumnModel().getColumn(0).getHeaderValue()).isNotEqualTo("Author Column");
		
	}

	@Test
	@Disabled
	void jTableModel() {
		BooksPanel panel = new BooksPanel();
		panel.setBooks(books);
		
		@SuppressWarnings("unused")
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JTable(name=list)");
			bind();
			___("- list.model: this.books(author,title,price)");
		}}.build(panel);
		
	}

	@SuppressWarnings("unchecked")
	@Test
	void pojoBinding() throws Exception {
		
		@SuppressWarnings("rawtypes")
		IBindingListener listener = null;
		
		final AtomicInteger counter = new AtomicInteger(0);
		
		try {
		
			listener = new IBindingListener<Binding<? extends Object,? extends Object,? extends Object,? extends Object>>() {
				@Override
				public void bindingCreated(BuildResult result,
						Binding<? extends Object, ? extends Object, ? extends Object, ? extends Object> binding) {
					counter.incrementAndGet();
				}
			};
			
			SwingJavaBuilder.getConfig().addBindingListener(
					new IBindingListener<Binding<? extends Object,? extends Object,? extends Object,? extends Object>>() {
				@Override
				public void bindingCreated(BuildResult result,
						Binding<? extends Object, ? extends Object, ? extends Object, ? extends Object> binding) {
					counter.incrementAndGet();
				}
			});
			
			BindingPanel p = new BindingPanel();
			
			//test from UI to POJO
			p.author.setText("Charles Darwin");
			assertThat(p.getBook().getAuthor()).isEqualTo("Charles Darwin");
			p.title.setText("The Origin of Species");
			assertThat(p.getBook().getTitle()).isEqualTo("The Origin of Species");
			p.price.setText("12.99");
			assertThat(p.getBook().getPrice()).isCloseTo(12.99, within((double) 0));
			
			//test from POJO to UI - need to sleep after each setter to give events time to fire
			//asynchronously
			p.getBook().setAuthor("Carl Sagan");
			Thread.sleep(100);
			assertThat(p.author.getText()).isEqualTo("Carl Sagan");
			p.getBook().setTitle("Cosmos");
			Thread.sleep(100);
			assertThat(p.title.getText()).isEqualTo("Cosmos");
			p.getBook().setPrice(5.99);
			Thread.sleep(100);
			assertThat(p.price.getText()).isEqualTo("5.99");
			
			//change whole book in one shot
			Book book = new Book("Stanislaw Lem","Przygody pilota Pirxa",9.99);
			p.setBook(book);
			Thread.sleep(100);
			assertThat(p.author.getText()).isEqualTo("Stanislaw Lem");
			assertThat(p.title.getText()).isEqualTo("Przygody pilota Pirxa");
			assertThat(p.price.getText()).isEqualTo("9.99");

			//test from UI to POJO with synthetic BBB properties (issue 139)
			//since ON_FOCUS_LOST was not triggered, value should not have been updated
			p.author139.setText("Charles Darwin");
			assertThat(p.getBook().getAuthor()).isEqualTo("Stanislaw Lem");

			//assert binding listeners were fired
			assertThat(counter.get()).as("Binding listeners were not fired").isEqualTo(4);
			
		} finally {
			SwingJavaBuilder.getConfig().removeBindingListener(listener);
		}
		
	}
	
	
}


