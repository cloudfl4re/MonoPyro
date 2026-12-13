package dev.cloudfl4re.monopyro.console;

import arc.input.KeyCode;
import arc.scene.Group;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.scene.event.Touchable;
import arc.scene.ui.Image;
import arc.scene.ui.Label;
import arc.scene.ui.TextField;
import arc.util.Align;
import dev.cloudfl4re.monopyro.api.DeviceKind;
import dev.cloudfl4re.monopyro.api.Parameter;
import java.awt.Color;
import java.util.HexFormat;

import static dev.cloudfl4re.monopyro.console.ConsoleWidgets.*;
import static dev.cloudfl4re.monopyro.console.Lang.t;

final class ColorEditor {
    private static final int CARD_X = 820, CARD_Y = 48, CARD_W = 472, CARD_H = 572;
    private static final int LEFT = 836, INNER_W = 440;

    private final DeskPanel panel;
    private final ConsoleWidgets ui;
    private final Group body;
    private final DeviceKind kind;
    private final boolean smoke;
    private final ConsoleDrawables.SvWheel square = ConsoleDrawables.svWheel();
    private final ConsoleDrawables.HueStrip hueStrip = ConsoleDrawables.hueStrip();
    private final ConsoleDrawables.Box swatch = ConsoleDrawables.box(0xffffff, BORDER, 1, 6);
    private final float[] hsv = new float[3];
    private int rgb;
    private boolean automatic;
    private boolean multiple;
    private DraftInput code;
    private Label title;
    private Label infoTop;
    private Label infoBottom;

    ColorEditor(DeskPanel panel, ConsoleWidgets ui, Group body, DeviceKind kind, boolean smoke) {
        this.panel = panel;
        this.ui = ui;
        this.body = body;
        this.kind = kind;
        this.smoke = smoke;
    }

    DraftInput build() {
        surface(body, CARD_X, CARD_Y, CARD_W, CARD_H, CARD_BOX);
        String current = panel.selection.value(Parameter.COLOR, kind);
        multiple = panel.selection.varies(Parameter.COLOR);
        automatic = current.equals("random");
        int initial = automatic ? switch (kind) {
            case FLAME -> 0xff881e;
            case FIREWORK -> 0xffd170;
            case SMOKE -> 0xffffff;
        } : Integer.parseInt(current, 16);
        read(initial);

        title = ui.text(body, titleText(), LEFT, 588, 300, 22, .94f, INK, Align.left);

        ui.button(body, t(smoke ? "white_smoke" : "color_auto"), LEFT, 550, 218, 28,
                () -> panel.change(() -> panel.selection.patch.putString("color", "random"), Dashboard.Section.INSPECTOR),
                () -> automatic && !multiple, () -> !panel.busy, false, false);
        ui.button(body, t(smoke ? "uplight" : "color"), LEFT + 222, 550, 218, 28,
                this::pick,
                () -> !automatic || multiple, () -> !panel.busy, false, false);

        Image sv = surface(body, LEFT, 316, INNER_W, 222, square);
        Image hue = surface(body, LEFT, 282, INNER_W, 22, hueStrip);
        wire(sv, (px, py) -> {
            hsv[1] = Math.clamp(px / INNER_W, 0f, 1f);
            hsv[2] = Math.clamp(py / 222f, 0f, 1f);
        });
        wire(hue, (px, py) -> hsv[0] = Math.clamp(px / INNER_W, 0f, .99999f));

        surface(body, LEFT, 238, 30, 30, swatch);
        TextField hexField = ui.field(body, multiple ? "" : hex(initial), "#RRGGBB",
                LEFT + 38, 238, 316, 30, 7, text -> applyHex(text), () -> !panel.busy);
        ui.button(body, t("apply"), LEFT + 362, 238, 78, 30,
                () -> applyHex(hexField.getText()),
                NEVER, () -> !panel.busy, false, false);
        Label error = ui.text(body, t("bad_color"), LEFT, 214, INNER_W, 18, .76f, OFF, Align.left);
        code = new DraftInput(ui.scene, hexField, error, text -> {
            String value = Parameter.COLOR.normalize(kind, text);
            if (value.equals("random")) throw new IllegalArgumentException();
            read(Integer.parseInt(value, 16));
            apply(value);
            return "#" + value;
        });

        ui.text(body, t("presets"), LEFT, 184, 200, 18, .80f, SECONDARY, Align.left);
        int[] colors = smoke
                ? new int[]{0xff477a, 0xffb64c, 0x43ffd8, 0x5492ff, 0xb357ff}
                : new int[]{0xff7b1c, 0xffcc61, 0xfff7dc, 0x67cfff, 0xcc80ff};
        for (int i = 0; i < colors.length; i++) {
            int value = colors[i];
            ui.swatchButton(body, value, LEFT + i * 89, 142, 82, 34, () -> {
                read(value);
                pick();
            }, () -> !panel.busy);
        }

        surface(body, LEFT, 62, INNER_W, 62, WELL_BOX);
        infoTop = ui.text(body, "", LEFT + 12, 96, INNER_W - 24, 20, .80f, INK, Align.left);
        infoBottom = ui.text(body, "", LEFT + 12, 72, INNER_W - 24, 18, .76f, MUTED, Align.left);
        updateSummary(false, false);
        return code;
    }

    void updateSummary(boolean pendingSave, boolean invalid) {
        if (infoTop == null) return;
        int count = panel.selection.selected().size();
        int groups = panel.selection.groupNames.size();
        String base = groups == 0 ? t("selected", count) : t("selected_groups", count, groups);
        if (invalid) base += " · " + t("invalid_short");
        else if (panel.saving() || pendingSave) base += " · " + t("saving");
        else base += " · " + t("auto_saved");
        setText(infoTop, base);
        setText(infoBottom, panel.busy ? t("readonly") : t("auto_save_tip"));
    }

    private String titleText() {
        String key = multiple ? "color_mixed" : smoke ? automatic ? "white_smoke" : "uplight" : automatic ? "color_auto" : "color";
        return t(key);
    }

    private void applyHex(String text) {
        try {
            String value = Parameter.COLOR.normalize(kind, text);
            if (value.equals("random")) throw new IllegalArgumentException();
            read(Integer.parseInt(value, 16));
            code.show("#" + value);
            apply(value);
        } catch (IllegalArgumentException invalid) {
            panel.note(t("bad_color"), true);
        }
    }

    private void wire(Image image, Point handler) {
        image.touchable = Touchable.enabled;
        image.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button) {
                if (panel.busy) return false;
                event.stop();
                ui.scene.setKeyboardFocus(null);
                ui.picking = true;
                change(x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (ui.picking) change(x, y);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, KeyCode button) {
                ui.picking = false;
            }

            private void change(float x, float y) {
                handler.move(x, y);
                pick();
            }
        });
    }

    private void pick() {
        rgb = Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]) & 0xffffff;
        paint();
        String value = hex(rgb);
        code.show(value);
        apply(value.substring(1));
    }

    private void apply(String value) {
        automatic = false;
        multiple = false;
        setText(title, titleText());
        panel.selection.patch.putString("color", value);
        panel.draft();
        ui.refresh();
    }

    private void read(int value) {
        rgb = value & 0xffffff;
        float prevHue = hsv[0];
        Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, hsv);
        if (hsv[1] < .0001f) hsv[0] = prevHue;
        paint();
    }

    private void paint() {
        square.setHsv(hsv[0], hsv[1], hsv[2]);
        hueStrip.setHue(hsv[0]);
        swatch.setBg(rgb);
    }

    private static String hex(int rgb) {
        return "#" + HexFormat.of().withUpperCase().toHexDigits(rgb, 6);
    }

    private interface Point {
        void move(float x, float y);
    }
}
