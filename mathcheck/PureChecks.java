import dev.voidclient.config.ConfigManager;
import dev.voidclient.config.Configurable;
import dev.voidclient.config.KeyRules;
import dev.voidclient.math.Anim;
import dev.voidclient.math.Geometry;
import dev.voidclient.math.Rotations;
import dev.voidclient.setting.*;

import java.nio.file.*;
import java.util.*;

/** Plain-Java checks for the code that does not touch Minecraft. Run with mathcheck/run.sh. */
public class PureChecks {
    static int passed;

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        passed++;
    }

    static boolean near(double a, double b) {
        return Math.abs(a - b) < 1.0e-3;
    }

    static final class Fake implements Configurable {
        final String id;
        boolean enabled;
        int key = KeyRules.NONE;
        boolean toggle = true;
        final BoolSetting flag = new BoolSetting("Flag", false);
        final NumberSetting number = new NumberSetting("Number", 3.0, 2, 6, 0.1);
        final ModeSetting mode = new ModeSetting("Mode", "A", "A", "B");
        final ColorSetting color = new ColorSetting("Color", 0x8B5CF6);

        Fake(String id) {
            this.id = id;
        }

        public String id() { return id; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean value) { enabled = value; }
        public int key() { return key; }
        public void setKey(int value) { key = value; }
        public List<Setting<?>> settings() { return List.of(flag, number, mode, color); }
        public boolean toggleable() { return toggle; }
    }

    public static void main(String[] args) throws Exception {
        // yaw 0 = +Z, -90 = +X, 90 = -X; positive pitch looks down
        check(near(Rotations.lookAt(0, 0, 0, 0, 0, 1).yaw(), 0), "south");
        check(near(Rotations.lookAt(0, 0, 0, 1, 0, 0).yaw(), -90), "east");
        check(near(Rotations.lookAt(0, 0, 0, -1, 0, 0).yaw(), 90), "west");
        check(near(Rotations.lookAt(0, 0, 0, 0, -1, 1).pitch(), 45), "down is positive");
        check(near(Rotations.wrapDegrees(540), -180), "wrap");
        for (double[] t : new double[][]{{3, 2, 5}, {-4, -1, 2}, {1, 0, -7}}) {
            Rotations.Rotation r = Rotations.lookAt(0, 0, 0, t[0], t[1], t[2]);
            double[] d = Rotations.direction(r.yaw(), r.pitch());
            double len = Math.sqrt(t[0] * t[0] + t[1] * t[1] + t[2] * t[2]);
            check(near(d[0], t[0] / len) && near(d[1], t[1] / len) && near(d[2], t[2] / len), "lookAt/direction agree");
        }
        Rotations.Rotation step = Rotations.step(170, 0, new Rotations.Rotation(-170, 0), 5);
        check(near(step.yaw(), 175), "turns the short way across 180");
        check(near(Rotations.step(725, 0, new Rotations.Rotation(10, 0), 90).yaw(), 730), "yaw stays continuous");

        double[] min = {-0.3, 0, 2.7};
        double[] max = {0.3, 1.8, 3.3};
        double[] eye = {0, 1.62, 0};
        check(Geometry.rayHitsBox(eye, new double[]{0, 0, 1}, 3, min, max), "ray hits");
        check(!Geometry.rayHitsBox(eye, new double[]{0, 0, 1}, 2.5, min, max), "too short");
        check(!Geometry.rayHitsBox(eye, new double[]{0, 0, -1}, 6, min, max), "behind");
        check(near(Geometry.distanceToBox(0, 1, 0, -0.3, 0, 2.7, 0.3, 1.8, 3.3), 2.7), "box distance");
        check(Anim.approach(0, 1, 12, 10) == 1.0F, "animation settles");

        NumberSetting n = new NumberSetting("n", 3, 2, 6, 0.1);
        n.set(100);
        check(n.get() == 6.0, "clamp high");
        n.set(Double.NaN);
        check(n.get() == 6.0, "NaN ignored");
        ColorSetting c = new ColorSetting("c", 0x8B5CF6);
        check(c.rgb() == 0x8B5CF6, "color round trip");
        check(c.argb(1.0F) == 0xFF8B5CF6, "argb");

        // keybind rules
        Fake gui = new Fake("gui");
        gui.toggle = false;
        gui.key = 344;
        Fake a = new Fake("a");
        Fake b = new Fake("b");
        List<Fake> all = List.of(a, b, gui);
        KeyRules.assign(all, a, 82, gui, 344);
        KeyRules.Result moved = KeyRules.assign(all, b, 82, gui, 344);
        check(a.key == KeyRules.NONE && b.key == 82 && moved.unbound().equals(List.of("a")), "duplicate moves");
        check(!KeyRules.assign(all, a, 344, gui, 344).accepted() && gui.key == 344, "module cannot take menu key");
        KeyRules.assign(all, gui, KeyRules.NONE, gui, 344);
        check(gui.key == 344, "menu key cannot be cleared");
        KeyRules.assign(all, gui, 82, gui, 344);
        check(gui.key == 82 && b.key == KeyRules.NONE, "menu may take a module key");
        a.key = 70;
        b.key = 70;
        gui.key = KeyRules.NONE;
        KeyRules.sanitize(all, gui, 344);
        check(gui.key == 344 && a.key == 70 && b.key == KeyRules.NONE, "sanitize");

        // persistence
        Path dir = Files.createTempDirectory("vc");
        Path file = dir.resolve("voidclient.json");
        Fake saved = new Fake("aura");
        saved.enabled = true;
        saved.key = 82;
        saved.flag.toggle();
        saved.number.set(4.5);
        saved.mode.set("B");
        saved.color.setRgb(0x22D3EE);
        List<String> warnings = new ArrayList<>();
        new ConfigManager(file, List.of(saved), warnings::add).save();
        Fake loaded = new Fake("aura");
        new ConfigManager(file, List.of(loaded), warnings::add).load();
        check(loaded.enabled && loaded.key == 82 && loaded.flag.on() && loaded.number.get() == 4.5
                && loaded.mode.is("B") && loaded.color.rgb() == 0x22D3EE && warnings.isEmpty(), "save and load");

        Files.writeString(file, "{\"modules\":{\"aura\":{\"enabled\":\"yes\",\"key\":99999,\"settings\":{\"Number\":\"x\",\"Mode\":\"Z\",\"Color\":\"red\",\"Flag\":true}}}}");
        Fake partial = new Fake("aura");
        new ConfigManager(file, List.of(partial), warnings::add).load();
        check(!partial.enabled && partial.key == KeyRules.NONE && partial.flag.on()
                && partial.number.get() == 3.0 && partial.mode.is("A") && partial.color.rgb() == 0x8B5CF6, "bad values fall back one by one");

        for (String junk : new String[]{"{not json", "", "[1,2]", "{\"modules\":5}"}) {
            Files.writeString(file, junk);
            Fake fresh = new Fake("aura");
            new ConfigManager(file, List.of(fresh), warnings::add).load();
            check(!fresh.enabled && !Files.exists(file), "corrupt file quarantined: " + junk);
            Thread.sleep(2);
        }
        try (var listing = Files.list(dir)) {
            check(listing.filter(p -> p.toString().contains(".corrupt-")).count() == 4, "backups kept");
        }
        System.out.println("pure checks passed: " + passed);
    }
}
