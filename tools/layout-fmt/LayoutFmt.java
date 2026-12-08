///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 21+
//REPOS mavenlocal,mavencentral,jitpack=https://jitpack.io
//DEPS com.github.fedxyz.javabuilders-z:javabuilder-z-core:2.0.0
//DEPS org.slf4j:slf4j-nop:2.0.17

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.javabuilders.layout.ControlConstraint;
import org.javabuilders.layout.LayoutCell;
import org.javabuilders.layout.LayoutConstraints;
import org.javabuilders.layout.LayoutException;
import org.javabuilders.util.JBStringUtils;

/**
 * Formats the MigLayout text layouts of javabuilders-z .yml files, like a SQL formatter: every column is as wide
 * as its longest cell, with the same gap between columns, and the row constraints are aligned after the last
 * column. The layout does not change: the result is parsed again and compared with the original. See
 * docs/layout.md, "Formatting the text layout".
 * <pre>
 * jbang tools/layout-fmt/LayoutFmt.java [--gap N] [--line N] &lt; in.yml &gt; out.yml
 * jbang tools/layout-fmt/LayoutFmt.java --check [--gap N] file-or-folder...
 *
 *   --gap N    spaces between two columns (default 4)
 *   --line N   format only the layout that contains line N (1-based) of the input, e.g. the cursor line
 *   --check    do not format: report the layouts that cannot be formatted and the suspicious ones
 *              (file:line: message), exit code 1 if there are any
 * </pre>
 * As a filter it reads a .yml file, or some lines of it, and formats every {@code MigLayout: |} block in it: the
 * lines of a layout without its key are left as they are, because they may be only a part of it (formatting
 * some rows alone would move them out of the columns of the others). It never writes to stderr and always
 * exits with 0: editors put stderr in the text. A layout it cannot format is left as it is: {@code --check}
 * tells why.
 */
public class LayoutFmt {

	/** The key of a text layout: {@code - MigLayout: |} (also {@code |-}, {@code |+}, a comment) */
	private static final Pattern LAYOUT_KEY = Pattern.compile("^ *(?:- +)?MigLayout *: *\\|[-+]? *(?:#.*)?$");

	private static final int DEFAULT_GAP = 4;

	public static void main(String[] args) throws IOException {
		int gap = DEFAULT_GAP;
		boolean check = false;
		int onlyLine = 0;
		List<Path> paths = new ArrayList<>();
		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
			case "--gap" -> {
				if (++i == args.length) usage("--gap needs a value");
				try {
					gap = Integer.parseInt(args[i]);
				} catch (NumberFormatException e) {
					usage("--gap needs a number: " + args[i]);
				}
				if (gap < 1) usage("--gap must be at least 1");
			}
			case "--line" -> {
				if (++i == args.length) usage("--line needs a value");
				try {
					onlyLine = Integer.parseInt(args[i]);
				} catch (NumberFormatException e) {
					usage("--line needs a number: " + args[i]);
				}
				if (onlyLine < 1) usage("--line must be at least 1");
			}
			case "--check" -> check = true;
			case "-h", "--help" -> usage(null);
			default -> {
				if (args[i].startsWith("-")) usage("unknown option " + args[i]);
				paths.add(Path.of(args[i]));
			}
			}
		}
		if (!check) {
			if (!paths.isEmpty()) usage("files are read from stdin; to check files use --check");
			int line = onlyLine;
			Text text = Text.decode(System.in.readAllBytes());
			Text formatted = new Text(format(text.lines(), gap, null, line), text.charset());
			OutputStream out = System.out;
			out.write(formatted.encode());
			out.flush();
			return;
		}
		if (onlyLine != 0) usage("--line is for formatting, not with --check");
		List<Problem> problems = new ArrayList<>();
		if (paths.isEmpty()) {
			problems.addAll(check("<stdin>", Text.decode(System.in.readAllBytes()), gap));
		}
		for (Path path : paths) {
			List<Path> files;
			try (Stream<Path> walk = Files.walk(path)) {
				files = walk.filter(Files::isRegularFile)
						.filter(p -> p.toString().endsWith(".yml") || p.toString().endsWith(".yaml"))
						.sorted().toList();
			}
			for (Path file : files) {
				problems.addAll(check(file.toString(), Text.decode(Files.readAllBytes(file)), gap));
			}
		}
		problems.forEach(p -> System.out.println(p.file() + ":" + p.line() + ": " + p.message()));
		System.exit(problems.isEmpty() ? 0 : 1);
	}

	private static void usage(String error) {
		if (error != null) System.err.println("Error: " + error);
		System.err.println("""
				Usage: jbang LayoutFmt.java [--gap N] [--line N] < in.yml > out.yml
				       jbang LayoutFmt.java --check [--gap N] file-or-folder...
				  --gap N    spaces between two columns (default 4)
				  --line N   format only the layout that contains line N of the input
				  --check    report the layouts that cannot be formatted and the suspicious ones""");
		System.exit(error == null ? 0 : 2);
	}

	/** A problem of a layout: line is 1-based */
	public record Problem(String file, int line, String message) {
	}

	/** A line of the input, without its line ending */
	public record Line(String text, String eol) {
	}

	/** The input split in lines, with the charset it was read with */
	public record Text(List<Line> lines, Charset charset) {

		/** UTF-8 if valid, otherwise ISO-8859-1 */
		static Text decode(byte[] bytes) {
			Charset charset = StandardCharsets.UTF_8;
			String text;
			try {
				text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
						.onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
			} catch (CharacterCodingException e) {
				charset = StandardCharsets.ISO_8859_1;
				text = new String(bytes, charset);
			}
			List<Line> lines = new ArrayList<>();
			int start = 0;
			while (start < text.length()) {
				int nl = text.indexOf('\n', start);
				if (nl == -1) {
					lines.add(new Line(text.substring(start), ""));
					break;
				}
				int end = nl > start && text.charAt(nl - 1) == '\r' ? nl - 1 : nl;
				lines.add(new Line(text.substring(start, end), text.substring(end, nl + 1)));
				start = nl + 1;
			}
			return new Text(lines, charset);
		}

		byte[] encode() {
			StringBuilder sb = new StringBuilder();
			lines.forEach(l -> sb.append(l.text()).append(l.eol()));
			return sb.toString().getBytes(charset);
		}
	}

	/** The lines of a text layout: from (inclusive) to (exclusive), with the indentation removed by YAML; key is the MigLayout: | line */
	record Block(int key, int from, int to, int indent) {
	}

	/** Checks the layouts of a file: the problems that keep them from being formatted, and the suspicious ones */
	static List<Problem> check(String file, Text text, int gap) {
		List<Problem> problems = new ArrayList<>();
		format(text.lines(), gap, (line, message) -> problems.add(new Problem(file, line + 1, message)), 0);
		return problems;
	}

	interface Reporter {
		void report(int line, String message);
	}

	/**
	 * Formats all the layouts of the lines. A layout with problems is left as it is; reporter (may be null) gets
	 * them, with the suspicious things of the layouts that can be formatted. onlyLine (1-based, 0 for all): only the
	 * layout that contains this line, its key included.
	 */
	static List<Line> format(List<Line> lines, int gap, Reporter reporter, int onlyLine) {
		List<Line> result = new ArrayList<>(lines);
		for (Block block : findBlocks(lines)) {
			if (onlyLine != 0 && (onlyLine - 1 < block.key() || onlyLine - 1 >= block.to())) continue;
			List<String> content = new ArrayList<>();
			for (int i = block.from(); i < block.to(); i++) {
				String text = lines.get(i).text();
				content.add(text.length() > block.indent() ? text.substring(block.indent()) : text.strip());
			}
			List<String> formatted = formatLayout(content, gap, (line, message) -> {
				if (reporter != null) reporter.report(block.from() + line, message);
			});
			if (formatted == null) continue;
			String indent = " ".repeat(block.indent());
			for (int i = 0; i < formatted.size(); i++) {
				String text = formatted.get(i);
				Line original = lines.get(block.from() + i);
				result.set(block.from() + i, new Line(text.isEmpty() ? original.text() : indent + text,
						original.eol()));
			}
		}
		return result;
	}

	/** The text layouts in the lines: the MigLayout: | blocks */
	static List<Block> findBlocks(List<Line> lines) {
		List<Block> blocks = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			String key = lines.get(i).text();
			if (!LAYOUT_KEY.matcher(key).matches()) continue;
			int first = i + 1;
			while (first < lines.size() && lines.get(first).text().isBlank()) first++;
			if (first == lines.size() || indent(lines.get(first).text()) <= indent(key)) continue;
			int indent = indent(lines.get(first).text());
			int end = first;
			int last = first;
			while (end < lines.size()
					&& (lines.get(end).text().isBlank() || indent(lines.get(end).text()) >= indent)) {
				if (!lines.get(end).text().isBlank()) last = end;
				end++;
			}
			blocks.add(new Block(i, first, last + 1, indent));
			i = last;
		}
		return blocks;
	}

	private static int indent(String line) {
		int i = 0;
		while (i < line.length() && line.charAt(i) == ' ') i++;
		return i;
	}

	enum Kind {
		BLANK, GENERAL, HEADER, EXTRA, CELLS
	}

	/** A cell, or a constraint of the column constraints line, at its position in the line */
	record Token(int position, String text) {
	}

	/** A line of cells: the cells and the row constraint (or null) */
	record CellsLine(List<Token> cells, Token rowConstraint) {
	}

	/**
	 * Formats one layout (lines without the YAML indentation). Returns null, after reporting why, if it cannot be
	 * formatted; the result has the same number of lines.
	 */
	static List<String> formatLayout(List<String> content, int gap, Reporter reporter) {
		for (int i = 0; i < content.size(); i++) {
			if (content.get(i).indexOf('\t') >= 0) {
				reporter.report(i, "tab in the layout: the library reads it as part of a cell, use spaces");
				return null;
			}
		}
		String original = canonical(content, reporter);
		if (original == null) return null;
		Layout layout = Layout.read(content, reporter);
		if (layout == null) return null;
		layout.reportSuspicious(reporter);
		List<String> formatted = layout.render(gap);
		// the formatting must not change the layout, and formatting again must not change the text
		if (!original.equals(canonical(formatted, null))) {
			reporter.report(0, "the formatted layout would be different (a bug of the formatter): left as it is");
			return null;
		}
		Layout again = Layout.read(formatted, null);
		if (again == null || !again.render(gap).equals(formatted)) {
			reporter.report(0, "formatting twice gives a different text (a bug of the formatter): left as it is");
			return null;
		}
		return formatted;
	}

	/** The parsed layout as the library reads it, as a string to compare; null if the library refuses it */
	static String canonical(List<String> content, Reporter reporter) {
		LayoutConstraints lc;
		try {
			lc = LayoutConstraints.getParsedLayoutConstraints(String.join("\n", content) + "\n", "[]", "[]");
		} catch (RuntimeException e) { // LayoutException too
			if (reporter != null) reporter.report(0, "the library cannot read this layout: " + e.getMessage());
			return null;
		}
		StringBuilder sb = new StringBuilder();
		sb.append("general: ").append(lc.getLayoutConstraints()).append('\n');
		// the formatter changes only the spaces around the gap after a constraint: MigLayout ignores them
		sb.append("rows: ").append(lc.getRowConstraints().stream().map(c -> c.strip().replaceAll("\\s+", " "))
				.toList()).append('\n');
		sb.append("columns: ").append(lc.getColumnConstraints().stream().map(c -> c.strip().replaceAll("\\s+", " "))
				.toList()).append('\n');
		lc.getCells().stream()
				.sorted(Comparator.comparingInt(LayoutCell::getRowIndex).thenComparingInt(LayoutCell::getColumnIndex))
				.forEach(cell -> {
					sb.append("cell ").append(cell.getRowIndex()).append(',').append(cell.getColumnIndex())
							.append(' ').append(cell.getFlow()).append(':');
					for (ControlConstraint cc : cell.getControls()) {
						sb.append(" [").append(cc.getControlName()).append(' ').append(cc.getHAlign()).append(' ')
								.append(cc.getVAlign()).append(' ').append(cc.getHSpan()).append('x')
								.append(cc.getVSpan()).append(' ').append(cc.isMaxHSpan()).append(' ')
								.append(cc.isMaxVSpan()).append(' ').append(cc.getSizeGroup()).append(' ')
								.append(cc.isSizeGroupX()).append(' ').append(cc.isSizeGroupY()).append(' ')
								.append(cc.getHSize()).append(' ').append(cc.getVSize()).append(']');
					}
					sb.append('\n');
				});
		sb.append("size groups: ").append(new TreeMap<>(lc.getSizeGroups())).append('\n');
		sb.append("extra: ").append(new TreeMap<>(lc.getAdditionalControlConstraints())).append('\n');
		return sb.toString();
	}

	/**
	 * A layout read with the rules of the library: the columns are the distinct positions where a cell starts;
	 * a column gets the constraint of the column constraints line that starts at its position.
	 */
	static final class Layout {
		final List<String> content;
		final Kind[] kinds;
		final Map<Integer, CellsLine> cellsLines = new TreeMap<>();
		int headerLine = -1;
		/** The start positions of the columns, in order */
		final List<Integer> positions = new ArrayList<>();
		/** The constraint of each column in the column constraints line, or null */
		String[] header;
		/** The columns without a constraint that are covered by the column constraints line (they get []) */
		boolean[] covered;

		private Layout(List<String> content) {
			this.content = content;
			this.kinds = new Kind[content.size()];
		}

		/** Reads the layout; null, after reporting why, if it cannot be formatted */
		static Layout read(List<String> content, Reporter reporter) {
			Reporter report = reporter != null ? reporter : (line, message) -> {};
			Layout layout = new Layout(content);
			TreeSet<Integer> starts = new TreeSet<>();
			for (int i = 0; i < content.size(); i++) {
				String line = content.get(i);
				String trimmed = line.strip();
				if (trimmed.isEmpty()) {
					layout.kinds[i] = Kind.BLANK;
				} else if (trimmed.startsWith("[[") && trimmed.endsWith("]]")) {
					layout.kinds[i] = Kind.GENERAL;
				} else if (trimmed.startsWith("[")) {
					if (layout.headerLine != -1) {
						report.report(i, "a second column constraints line: the library uses only the last one");
						return null;
					}
					layout.kinds[i] = Kind.HEADER;
					layout.headerLine = i;
				} else if (trimmed.startsWith("{")) {
					layout.kinds[i] = Kind.EXTRA;
				} else {
					layout.kinds[i] = Kind.CELLS;
					CellsLine cells = readCells(line);
					layout.cellsLines.put(i, cells);
					cells.cells().forEach(c -> starts.add(c.position()));
				}
			}
			if (starts.isEmpty()) return null; // no cells: nothing to align
			layout.positions.addAll(starts);
			int columns = starts.size();
			layout.header = new String[columns];
			layout.covered = new boolean[columns];
			if (layout.headerLine != -1) {
				String line = content.get(layout.headerLine);
				for (int p = line.indexOf('['); p >= 0; ) {
					int next = line.indexOf('[', p + 1);
					String constraint = withGap(next == -1 ? line.substring(p) : line.substring(p, next));
					int column = layout.positions.indexOf(p);
					if (column == -1) {
						report.report(layout.headerLine, "the column constraint " + constraint
								+ " does not start where a column of cells starts: the library ignores it");
						return null;
					}
					layout.header[column] = constraint;
					p = next;
				}
				for (int c = 0; c < columns; c++) {
					layout.covered[c] = layout.header[c] == null && layout.positions.get(c) < line.length();
				}
			}
			return layout;
		}

		/**
		 * A row or column constraint, with the gap that may follow it ({@code [pref]  9}): the spaces before the
		 * gap become one (MigLayout ignores them)
		 */
		static String withGap(String text) {
			text = text.strip();
			int close = text.indexOf(']');
			if (close == -1 || close == text.length() - 1) return text;
			return text.substring(0, close + 1) + " " + text.substring(close + 1).strip();
		}

		/** The cells of a line, split as the library does: at spaces, except inside quotes; [ starts the row constraint */
		static CellsLine readCells(String line) {
			List<Token> cells = new ArrayList<>();
			int i = 0;
			while (i < line.length()) {
				char c = line.charAt(i);
				if (c == ' ') {
					i++;
				} else if (c == '[') {
					return new CellsLine(cells, new Token(i, withGap(line.substring(i))));
				} else {
					int end = i;
					boolean quoted = false;
					while (end < line.length() && (quoted || line.charAt(end) != ' ')) {
						if (line.charAt(end) == '"') quoted = !quoted;
						end++;
					}
					cells.add(new Token(i, line.substring(i, end)));
					i = end;
				}
			}
			return new CellsLine(cells, null);
		}

		/**
		 * Reports the cells out of line: two columns that start 1 or 2 characters apart and are never in the same
		 * line are almost always one column with some cells moved by mistake. The cells of the column with fewer
		 * cells are reported.
		 */
		void reportSuspicious(Reporter reporter) {
			for (int c = 0; c + 1 < positions.size(); c++) {
				int left = positions.get(c);
				int right = positions.get(c + 1);
				if (right - left > 2) continue;
				Map<Integer, Token> leftCells = cellsAt(left);
				Map<Integer, Token> rightCells = cellsAt(right);
				if (leftCells.keySet().stream().anyMatch(rightCells::containsKey)) continue;
				boolean rightIsOut = rightCells.size() <= leftCells.size();
				Map<Integer, Token> out = rightIsOut ? rightCells : leftCells;
				Token other = (rightIsOut ? leftCells : rightCells).values().iterator().next();
				int distance = right - left;
				String where = distance + (distance == 1 ? " character " : " characters ")
						+ (rightIsOut ? "after" : "before");
				out.forEach((line, cell) -> reporter.report(line, "the cell " + cell.text() + " starts " + where
						+ " the column of " + other.text() + ": it makes a column of its own (out of line?)"));
			}
		}

		/** The cells that start at a position, by line */
		private Map<Integer, Token> cellsAt(int position) {
			Map<Integer, Token> result = new TreeMap<>();
			cellsLines.forEach((line, cells) -> cells.cells().stream().filter(t -> t.position() == position)
					.findFirst().ifPresent(t -> result.put(line, t)));
			return result;
		}

		/** The number of columns a cell spans, as the library reads it */
		int span(Token cell, int column) {
			List<String> controls = JBStringUtils.split(cell.text(), ',');
			try {
				ControlConstraint cc = new ControlConstraint(controls.get(0));
				int span = cc.isMaxHSpan() ? positions.size() - column : cc.getHSpan();
				return Math.max(1, Math.min(span, positions.size() - column));
			} catch (LayoutException e) {
				return 1; // the library has already read it: not reached
			}
		}

		List<String> render(int gap) {
			int columns = positions.size();
			int[] widths = new int[columns];
			for (int c = 0; c < columns; c++) {
				if (header[c] != null) widths[c] = width(header[c]);
				else if (covered[c] && c > lastHeaderColumn()) widths[c] = 2; // written as []
			}
			record Spanning(int column, int span, int width) {
			}
			List<Spanning> spanning = new ArrayList<>();
			for (CellsLine line : cellsLines.values()) {
				for (Token cell : line.cells()) {
					int column = positions.indexOf(cell.position());
					int span = span(cell, column);
					if (span == 1) widths[column] = Math.max(widths[column], width(cell.text()));
					else spanning.add(new Spanning(column, span, width(cell.text())));
				}
			}
			spanning.sort(Comparator.comparingInt(Spanning::span));
			for (Spanning s : spanning) {
				int last = s.column() + s.span() - 1;
				int available = gap * (s.span() - 1);
				for (int c = s.column(); c <= last; c++) available += widths[c];
				if (s.width() > available) widths[last] += s.width() - available;
			}
			int[] starts = new int[columns];
			for (int c = 1; c < columns; c++) starts[c] = starts[c - 1] + widths[c - 1] + gap;
			int rowConstraints = starts[columns - 1] + widths[columns - 1] + gap;

			List<String> result = new ArrayList<>();
			for (int i = 0; i < content.size(); i++) {
				StringBuilder sb = new StringBuilder();
				switch (kinds[i]) {
				case BLANK -> {
				}
				case GENERAL, EXTRA -> sb.append(content.get(i).strip());
				case HEADER -> {
					int lastHeader = lastHeaderColumn();
					for (int c = 0; c < columns; c++) {
						String constraint = header[c] != null ? header[c] : covered[c] && c > lastHeader ? "[]" : null;
						if (constraint != null) pad(sb, starts[c]).append(constraint);
					}
				}
				case CELLS -> {
					CellsLine line = cellsLines.get(i);
					for (Token cell : line.cells()) {
						pad(sb, starts[positions.indexOf(cell.position())]).append(cell.text());
					}
					if (line.rowConstraint() != null) {
						pad(sb, line.cells().isEmpty() ? 0 : rowConstraints).append(line.rowConstraint().text());
					}
				}
				}
				result.add(sb.toString().stripTrailing());
			}
			return result;
		}

		private int lastHeaderColumn() {
			int last = -1;
			for (int c = 0; c < header.length; c++) if (header[c] != null) last = c;
			return last;
		}

		private static StringBuilder pad(StringBuilder sb, int position) {
			int length = sb.codePointCount(0, sb.length());
			if (length > 0 && length >= position) sb.append(' '); // never two tokens glued together
			while (sb.codePointCount(0, sb.length()) < position) sb.append(' ');
			return sb;
		}

		private static int width(String text) {
			return text.codePointCount(0, text.length());
		}
	}
}
