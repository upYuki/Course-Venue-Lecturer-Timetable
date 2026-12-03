import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/*
 * Simple Babcock-style Course-Venue-Lecturer Timetable.
 * Data is stored locally in data/timetable.csv.
 */
public class Main {
    private static final String[] COLUMNS = {"Day", "Time", "Venue", "Level", "Course / Lecturer details"};
    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
    private static final String[] TIMES = {"7-7:50","8-8:50","9-9:50","10-10:50","11-11:50","12-12:50","1-2:00","2-2:50","3-3:50","4-4:50","5-5:50"};
    private final java.util.List<String[]> entries = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(18);
    private final Path dataFile = Paths.get("data", "timetable.csv");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().start());
    }

    private void start() {
        loadData();
        JFrame frame = new JFrame("Babcock Course-Venue-Lecturer Timetable");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1050, 620);
        frame.setLocationRelativeTo(null);

        JLabel heading = new JLabel("BABCOCK UNIVERSITY  |  SCHOOL OF COMPUTING", SwingConstants.CENTER);
        heading.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 20));
        JLabel sub = new JLabel("Course-Venue-Lecturer Timetable Management System", SwingConstants.CENTER);
        JPanel top = new JPanel(new GridLayout(2, 1, 4, 4));
        top.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        top.add(heading); top.add(sub);

        table.setRowHeight(48);
        table.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(4).setPreferredWidth(430);
        JScrollPane scroll = new JScrollPane(table);

        JButton add = new JButton("Add Lecture");
        JButton edit = new JButton("Edit Selected");
        JButton delete = new JButton("Delete Selected");
        JButton export = new JButton("Export to Excel");
        JButton refresh = new JButton("Show All");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add); buttons.add(edit); buttons.add(delete); buttons.add(export);
        buttons.add(new JLabel("Search:")); buttons.add(search); buttons.add(refresh);

        add.addActionListener(e -> addEntry());
        edit.addActionListener(e -> editEntry());
        delete.addActionListener(e -> deleteEntry());
        export.addActionListener(e -> exportExcel());
        refresh.addActionListener(e -> { search.setText(""); showEntries(""); });
        search.addActionListener(e -> showEntries(search.getText()));

        frame.add(top, BorderLayout.NORTH);
        frame.add(scroll, BorderLayout.CENTER);
        frame.add(buttons, BorderLayout.SOUTH);
        showEntries("");
        frame.setVisible(true);
    }

    private void loadData() {
        try {
            Files.createDirectories(dataFile.getParent());
            if (!Files.exists(dataFile)) {
                Files.write(dataFile, "day,time,venue,level,details_base64\n".getBytes(StandardCharsets.UTF_8));
            }
            java.util.List<String> lines = Files.readAllLines(dataFile, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String[] p = lines.get(i).split(",", -1);
                if (p.length == 5) {
                    String details = new String(Base64.getDecoder().decode(p[4]), StandardCharsets.UTF_8);
                    entries.add(new String[]{p[0], p[1], p[2], p[3], details});
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Could not load timetable: " + ex.getMessage());
        }
    }

    private void saveData() {
        try (BufferedWriter out = Files.newBufferedWriter(dataFile, StandardCharsets.UTF_8)) {
            out.write("day,time,venue,level,details_base64\n");
            for (String[] r : entries) {
                out.write(String.join(",", r[0], r[1], r[2], r[3],
                    Base64.getEncoder().encodeToString(r[4].getBytes(StandardCharsets.UTF_8))));
                out.newLine();
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "Could not save data: " + ex.getMessage());
        }
    }

    private void showEntries(String query) {
        model.setRowCount(0);
        String q = query.toLowerCase();
        for (String[] r : entries) {
            String all = String.join(" ", r).toLowerCase();
            if (all.contains(q)) model.addRow(r);
        }
    }

    private void addEntry() {
        String[] r = lectureDialog(null);
        if (r != null) {
            if (hasConflict(r, -1)) return;
            entries.add(r); saveData(); showEntries(search.getText());
        }
    }

    private void editEntry() {
        int view = table.getSelectedRow();
        if (view < 0) { message("Select a lecture first."); return; }
        int index = table.convertRowIndexToModel(view);
        String[] old = (String[]) model.getDataVector().get(index).toArray(new String[0]);
        int actual = entries.indexOf(old);
        // Locate the selected entry by its visible values.
        actual = findEntry(old);
        String[] changed = lectureDialog(old);
        if (changed != null) {
            if (hasConflict(changed, actual)) return;
            entries.set(actual, changed); saveData(); showEntries(search.getText());
        }
    }

    private int findEntry(String[] target) {
        for (int i = 0; i < entries.size(); i++)
            if (Arrays.equals(entries.get(i), target)) return i;
        return -1;
    }

    private void deleteEntry() {
        int view = table.getSelectedRow();
        if (view < 0) { message("Select a lecture first."); return; }
        int index = table.convertRowIndexToModel(view);
        String[] selected = (String[]) model.getDataVector().get(index).toArray(new String[0]);
        int actual = findEntry(selected);
        if (JOptionPane.showConfirmDialog(null, "Delete this timetable entry?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            if (actual >= 0) entries.remove(actual);
            saveData(); showEntries(search.getText());
        }
    }

    private String[] lectureDialog(String[] old) {
        JComboBox<String> day = new JComboBox<>(DAYS);
        JComboBox<String> time = new JComboBox<>(TIMES);
        JTextField venue = new JTextField();
        JTextField level = new JTextField();
        JTextArea details = new JTextArea(5, 24);
        if (old != null) {
            day.setSelectedItem(old[0]); time.setSelectedItem(old[1]);
            venue.setText(old[2]); level.setText(old[3]); details.setText(old[4]);
        }
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Day")); p.add(day);
        p.add(new JLabel("Time")); p.add(time);
        p.add(new JLabel("Venue")); p.add(venue);
        p.add(new JLabel("Class / Level")); p.add(level);
        p.add(new JLabel("Course code, title, group and lecturer")); p.add(new JScrollPane(details));
        int result = JOptionPane.showConfirmDialog(null, p, old == null ? "Add Lecture" : "Edit Lecture",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return null;
        if (venue.getText().trim().isEmpty() || details.getText().trim().isEmpty()) {
            message("Venue and course/lecture details are required."); return null;
        }
        return new String[]{(String)day.getSelectedItem(), (String)time.getSelectedItem(),
                venue.getText().trim(), level.getText().trim(), details.getText().trim()};
    }

    private boolean hasConflict(String[] candidate, int ignoreIndex) {
        String lecturer = lecturerOf(candidate[4]);
        for (int i = 0; i < entries.size(); i++) {
            if (i == ignoreIndex) continue;
            String[] r = entries.get(i);
            if (r[0].equals(candidate[0]) && r[1].equals(candidate[1])) {
                if (r[2].equalsIgnoreCase(candidate[2])) {
                    message("Venue conflict: " + candidate[2] + " is already booked at that time.");
                    return true;
                }
                String otherLecturer = lecturerOf(r[4]);
                if (!lecturer.isEmpty() && lecturer.equalsIgnoreCase(otherLecturer)) {
                    message("Lecturer conflict: " + lecturer + " already has a lecture at that time.");
                    return true;
                }
            }
        }
        return false;
    }

    private String lecturerOf(String details) {
        String[] lines = details.split("\\R");
        return lines.length >= 4 ? lines[lines.length - 1].trim() : "";
    }

    private void exportExcel() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Babcock_Timetable.xlsx"));
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return;

        String[] timeSlots = {"7-7:50","8-8:50","9-9:50","10-10:50","11-11:50",
                "12-12:50","1-2:00","2-2:50","3-3:50","4-4:50","5-5:50"};

        try (Workbook book = new XSSFWorkbook()) {
            CellStyle titleStyle = book.createCellStyle();
            org.apache.poi.ss.usermodel.Font titleFont = book.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            titleStyle.setWrapText(true);

            CellStyle headerStyle = book.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = book.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            CellStyle bodyStyle = book.createCellStyle();
            bodyStyle.setWrapText(true);
            bodyStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            bodyStyle.setBorderBottom(BorderStyle.THIN);
            bodyStyle.setBorderTop(BorderStyle.THIN);
            bodyStyle.setBorderLeft(BorderStyle.THIN);
            bodyStyle.setBorderRight(BorderStyle.THIN);

            for (String day : DAYS) {
                Sheet sheet = book.createSheet(day);

                Row title = sheet.createRow(0);
                title.setHeightInPoints(54);
                Cell titleCell = title.createCell(0);
                titleCell.setCellValue("BABCOCK UNIVERSITY\nSCHOOL OF COMPUTING\nCOURSE VENUE LECTURER TIMETABLE (" + day.toUpperCase() + ")");
                titleCell.setCellStyle(titleStyle);
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 12));

                Row header = sheet.createRow(1);
                String[] headings = {"VENUE", "CLASS", "7-7:50", "8-8:50", "9-9:50",
                        "10-10:50", "11-11:50", "12-12:50", "1-2:00", "2-2:50",
                        "3-3:50", "4-4:50", "5-5:50"};
                for (int c = 0; c < headings.length; c++) {
                    Cell cell = header.createCell(c);
                    cell.setCellValue(headings[c]);
                    cell.setCellStyle(headerStyle);
                }

                // Keep venue/class order from the source timetable.
                LinkedHashMap<String, String[]> timetableRows = new LinkedHashMap<>();
                for (String[] entry : entries) {
                    if (!entry[0].equalsIgnoreCase(day)) continue;

                    String key = entry[2] + "##" + entry[3];
                    String[] lectures = timetableRows.computeIfAbsent(key, k -> new String[timeSlots.length]);
                    int slot = Arrays.asList(timeSlots).indexOf(entry[1]);
                    if (slot >= 0) {
                        if (lectures[slot] == null || lectures[slot].isEmpty())
                            lectures[slot] = entry[4];
                        else
                            lectures[slot] += "\n\n" + entry[4];
                    }
                }

                int rowNum = 2;
                for (Map.Entry<String, String[]> item : timetableRows.entrySet()) {
                    String[] key = item.getKey().split("##", -1);
                    Row row = sheet.createRow(rowNum++);
                    row.setHeightInPoints(62);

                    Cell venueCell = row.createCell(0);
                    venueCell.setCellValue(key[0]);
                    venueCell.setCellStyle(bodyStyle);

                    Cell classCell = row.createCell(1);
                    classCell.setCellValue(key[1]);
                    classCell.setCellStyle(bodyStyle);

                    for (int i = 0; i < timeSlots.length; i++) {
                        Cell cell = row.createCell(i + 2);
                        cell.setCellValue(item.getValue()[i] == null ? "" : item.getValue()[i]);
                        cell.setCellStyle(bodyStyle);
                    }
                }

                sheet.setColumnWidth(0, 20 * 256);
                sheet.setColumnWidth(1, 14 * 256);
                for (int c = 2; c < 13; c++) sheet.setColumnWidth(c, 27 * 256);
                sheet.createFreezePane(2, 2);
                sheet.getPrintSetup().setLandscape(true);
                sheet.getPrintSetup().setFitWidth((short) 1);
                sheet.getPrintSetup().setFitHeight((short) 0);
                sheet.setFitToPage(true);
            }

            try (FileOutputStream out = new FileOutputStream(chooser.getSelectedFile())) {
                book.write(out);
            }
            message("Excel timetable exported with separate weekday sheets.");
        } catch (Exception ex) {
            message("Excel export failed: " + ex.getMessage());
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(null, text);
    }
}
