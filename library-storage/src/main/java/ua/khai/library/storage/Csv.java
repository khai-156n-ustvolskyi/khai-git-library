package ua.khai.library.storage;

import java.util.ArrayList;
import java.util.List;

/**
 * Рядок CSV з роздільником «;». Поле, що містить «;» або лапки, береться в лапки,
 * лапки всередині подвоюються. Поле з переведенням рядка не підтримується.
 */
final class Csv {

    static final char SEP = ';';

    private Csv() {
    }

    static String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(SEP);
            }
            String f = fields[i] == null ? "" : fields[i];
            if (f.indexOf(SEP) >= 0 || f.indexOf('"') >= 0) {
                sb.append('"').append(f.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(f);
            }
        }
        return sb.toString();
    }

    /** Розбирає рядок; повертає null, якщо лапки не закрито. */
    static String[] split(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == SEP) {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (quoted) {
            return null;
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }
}
