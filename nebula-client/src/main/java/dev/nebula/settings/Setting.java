package dev.nebula.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.nebula.util.Anim;

import java.util.Locale;

public abstract class Setting {
    public final String name;
    /** Drives switch / slider animation in the GUI. */
    public final Anim anim = new Anim(0, 18f);

    protected Setting(String name) {
        this.name = name;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement e);

    public static final class Bool extends Setting {
        public boolean value;

        public Bool(String name, boolean def) {
            super(name);
            value = def;
            anim.snap(def ? 1 : 0);
        }

        public void set(boolean v) {
            value = v;
            anim.set(v ? 1 : 0);
        }

        @Override
        public JsonElement save() {
            return new JsonPrimitive(value);
        }

        @Override
        public void load(JsonElement e) {
            value = e.getAsBoolean();
            anim.snap(value ? 1 : 0);
        }
    }

    public static final class Num extends Setting {
        public double value;
        public final double min, max, step;

        public Num(String name, double def, double min, double max, double step) {
            super(name);
            this.min = min;
            this.max = max;
            this.step = step;
            this.value = def;
            anim.snap(norm());
        }

        public float norm() {
            return (float) ((value - min) / (max - min));
        }

        public void set(double v) {
            v = Math.max(min, Math.min(max, v));
            if (step > 0) v = min + Math.round((v - min) / step) * step;
            value = Math.max(min, Math.min(max, v));
            anim.set(norm());
        }

        public String text() {
            return step >= 1 ? String.valueOf((int) Math.round(value)) : String.format(Locale.ROOT, "%.2f", value);
        }

        @Override
        public JsonElement save() {
            return new JsonPrimitive(value);
        }

        @Override
        public void load(JsonElement e) {
            value = Math.max(min, Math.min(max, e.getAsDouble()));
            anim.snap(norm());
        }
    }

    public static final class Mode extends Setting {
        public int index;
        public final String[] modes;

        public Mode(String name, int def, String... modes) {
            super(name);
            this.modes = modes;
            this.index = def;
        }

        public String get() {
            return modes[index];
        }

        public void cycle(int dir) {
            index = (index + dir + modes.length) % modes.length;
        }

        @Override
        public JsonElement save() {
            return new JsonPrimitive(index);
        }

        @Override
        public void load(JsonElement e) {
            index = Math.max(0, Math.min(modes.length - 1, e.getAsInt()));
        }
    }
}
