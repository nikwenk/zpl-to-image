package io.github.nikwenk.zpltoimage.parser;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class StoredFormat {
    public final boolean inverted;
    public final List<Object> elements;

    public StoredFormat(boolean inverted, List<Object> elements) {
        this.inverted = inverted;
        this.elements = List.copyOf(elements);
    }

    public RecalledFormat toRecalledFormat() {
        RecalledFormat rf = new RecalledFormat(inverted);
        for (Object el : elements) rf.addElement(el);
        return rf;
    }

    // ------------------------------------------------------------------
    // Internal types used during template parsing

    /** A field slot in a stored template, identified by number. */
    public record StoredField(int number, FieldState field) {}

    /** Data update for a recalled field slot. */
    public record RecalledFieldData(int number, String data) {}

    /** A field slot that has been recalled and may have its data filled in. */
    public static final class RecalledField {
        public final StoredField stored;
        public String data;

        public RecalledField(StoredField stored, String data) {
            this.stored = stored;
            this.data = data;
        }
    }

    // ------------------------------------------------------------------

    public static final class RecalledFormat {
        public final boolean inverted;
        private final List<Object> elements = new ArrayList<>();
        private final Map<Integer, List<RecalledField>> fieldRefs = new HashMap<>();

        public RecalledFormat(boolean inverted) {
            this.inverted = inverted;
        }

        public boolean addElement(Object element) {
            if (element instanceof StoredField sf) {
                RecalledField rf = new RecalledField(sf, "");
                elements.add(rf);
                fieldRefs.computeIfAbsent(sf.number(), k -> new ArrayList<>()).add(rf);
            } else if (element instanceof RecalledFieldData rfd) {
                List<RecalledField> refs = fieldRefs.remove(rfd.number());
                if (refs != null) {
                    refs.forEach(r -> r.data = rfd.data());
                } else {
                    elements.add(new RecalledField(new StoredField(rfd.number(), null), rfd.data()));
                }
            } else {
                elements.add(element);
            }
            return true;
        }

        public List<Object> resolveElements() {
            List<Object> result = new ArrayList<>();
            for (Object el : elements) {
                if (el instanceof RecalledField rf) {
                    Object resolved = FieldResolver.resolve(rf.stored.field(), rf.data);
                    if (resolved != null) result.add(resolved);
                } else {
                    result.add(el);
                }
            }
            return result;
        }
    }
}
