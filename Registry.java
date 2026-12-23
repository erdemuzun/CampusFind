import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** Local lost-and-found register. Only the UI thread changes this list. */
final class Registry {
    enum Kind { Lost, Found }
    enum Category { Electronics, Keys, Clothing, Books, Bags, Other }
    record Item(Kind kind, String name, Category category, String place, LocalDate date, boolean closed) {
        Item {
            name = clean(name);
            place = clean(place);
            Objects.requireNonNull(kind);
            Objects.requireNonNull(category);
            Objects.requireNonNull(date);
        }
        private static String clean(String text) {
            text = text.strip();
            if (text.isBlank() || text.length() > 60 || text.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Enter an item and location, each 1 to 60 characters.");
            return text;
        }
        Item toggle() { return new Item(kind,name,category,place,date,!closed); }
        // A suggestion is a lead for staff to check, never proof of ownership.
        boolean candidate(Item other) {
            return !closed && !other.closed && kind != other.kind && category == other.category;
        }
        boolean contains(String query) {
            return (name+" "+place+" "+category).toLowerCase(Locale.ROOT)
                .contains(query.strip().toLowerCase(Locale.ROOT));
        }
    }
    private final Path file;
    private List<Item> entries = List.of();
    Registry(Path file) throws IOException {
        this.file = file.toAbsolutePath();
        if (Files.notExists(this.file)) return;
        List<Item> loaded = new ArrayList<>();
        for (String line : Files.readAllLines(this.file)) {
            String[] f = line.split("\t",-1);
            if (f.length != 6 || !(f[5].equals("true") || f[5].equals("false")))
                throw new IOException("Invalid register row");
            loaded.add(new Item(Kind.valueOf(f[0]), f[1], Category.valueOf(f[2]),
                f[3], LocalDate.parse(f[4]), Boolean.parseBoolean(f[5])));
        }
        entries = List.copyOf(loaded);
    }
    List<Item> all() { return entries; }
    // A negative index appends. A null replacement removes a selected row.
    void change(int index, Item replacement) throws IOException {
        List<Item> next = new ArrayList<>(entries);
        if (index < 0) next.add(Objects.requireNonNull(replacement));
        else if (replacement == null) next.remove(index);
        else next.set(index,replacement);
        List<String> rows = new ArrayList<>();
        for (Item i : next) rows.add(String.join("\t",i.kind.name(),i.name,i.category.name(),
            i.place,i.date.toString(),Boolean.toString(i.closed)));
        // Publish only after the full replacement has been written.
        Path temp = Files.createTempFile(file.getParent(),"campus-", ".tmp");
        try {
            Files.write(temp, rows);
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
            }
            entries = List.copyOf(next);
        } finally { Files.deleteIfExists(temp); }
    }
}
