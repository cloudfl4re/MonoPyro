package dev.cloudfl4re.monopyro.console;

import arc.scene.Group;
import arc.scene.ui.Label;
import arc.scene.ui.Slider;
import arc.scene.ui.TextField;
import arc.util.Align;
import dev.cloudfl4re.monopyro.api.BurstShape;
import dev.cloudfl4re.monopyro.api.DeviceKind;
import dev.cloudfl4re.monopyro.api.Parameter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static dev.cloudfl4re.monopyro.console.ConsoleWidgets.*;
import static dev.cloudfl4re.monopyro.console.Lang.t;

final class Inspector {
    private final DeskPanel panel;
    private final List<DraftInput> inputs = new ArrayList<>();
    private final EnumSet<DeviceKind> kinds = EnumSet.noneOf(DeviceKind.class);
    private DeviceKind kind;
    private Label estimateLabel;
    private ColorEditor colorEditor;
    private ConsoleDrawables.ActionButton previewBtn, fireBtn;

    Inspector(DeskPanel panel) {
        this.panel = panel;
    }

    void clear() {
        inputs.clear();
        kinds.clear();
        estimateLabel = null;
        colorEditor = null;
        previewBtn = fireBtn = null;
    }

    void build(ConsoleWidgets ui, Group body) {
        clear();
        var state = panel.selection;
        var devices = state.targets();
        surface(body, 324, 36, 980, 640, PANEL_BOX);

        if (devices.isEmpty()) {
            ui.text(body, t("pick_left"), 360, 360, 908, 28, 1.0f, SECONDARY, Align.center);
            ui.text(body, t("select_help"), 360, 326, 908, 24, .84f, MUTED, Align.center);
            return;
        }

        kind = devices.getFirst().kind();
        for (var device : devices) kinds.add(device.kind());
        boolean mixed = kinds.size() > 1;
        boolean smoke = !mixed && kind == DeviceKind.SMOKE;

        String original = devices.size() == 1 ? devices.getFirst().name() : "";
        TextField renameField = ui.field(body, original, t("rename_hint"),
                336, 632, 176, 32, 32, this::rename, () -> !panel.busy);
        ui.button(body, t("rename"), 518, 632, 68, 32,
                () -> rename(renameField.getText()),
                NEVER, () -> !panel.busy, false, false);

        String badge = (mixed ? t("mixed") : Lang.device(kind)) + " · " + t("unit_count", devices.size());
        ui.text(body, badge, 598, 636, 436, 24, .84f, SECONDARY, Align.left);

        previewBtn = ui.button(body, t("preview"), 1048, 632, 104, 32,
                () -> panel.send("preview"),
                NEVER, () -> !panel.busy && !hasInvalid(), false, false);
        fireBtn = ui.button(body, t("fire"), 1160, 632, 132, 32,
                () -> panel.send("fire"),
                NEVER, () -> !panel.busy, true, false);

        surface(body, 336, 48, 472, 572, CARD_BOX);
        ui.text(body, t("inspector"), 352, 588, 120, 22, .94f, INK, Align.left);
        estimateLabel = ui.text(body, "", 476, 588, 316, 22, .80f, SECONDARY, Align.right);

        int stepY = smoke ? 72 : 80;
        int firstY = 516;
        number(ui, body, Parameter.LENGTH, firstY);
        number(ui, body, Parameter.YAW, firstY - stepY);
        number(ui, body, Parameter.TILT, firstY - stepY * 2);
        boolean jets = kinds.stream().allMatch(Parameter.DURATION::applies);
        if (jets) number(ui, body, Parameter.DURATION, firstY - stepY * 3);
        if (smoke) {
            number(ui, body, Parameter.WIDTH, firstY - stepY * 4);
            number(ui, body, Parameter.DISSIPATION, firstY - stepY * 5);
        }
        estimate();

        if (!mixed && kind == DeviceKind.FIREWORK) {
            number(ui, body, Parameter.DIAMETER, firstY - stepY * 3);
            ui.text(body, t("shape_label"), 352, 232, 180, 20, .82f, SECONDARY, Align.left);
            String current = state.varies(Parameter.SHAPE) ? "" : state.value(Parameter.SHAPE, kind);
            var shapes = BurstShape.values();
            int gap = 6;
            int w = (440 - (shapes.length - 1) * gap) / shapes.length;
            for (int i = 0; i < shapes.length; i++) {
                var shape = shapes[i];
                ui.button(body, t("shape." + shape.id()), 352 + i * (w + gap), 194, w, 30,
                        () -> panel.change(() -> state.patch.putString("shape", shape.id()), Dashboard.Section.INSPECTOR),
                        () -> shape.id().equals(current), () -> !panel.busy, false, false);
            }
        } else if (mixed) {
            int tipY = jets ? 228 : 292;
            if (!jets) ui.text(body, t("mixed_tip"), 352, tipY, 440, 22, .80f, MUTED, Align.left);
            ui.text(body, t("shared"), 352, tipY - 26, 440, 22, .80f, MUTED, Align.left);
        } else if (!smoke) {
            ui.text(body, t("flame_tip"), 352, 220, 440, 22, .80f, MUTED, Align.left);
        }

        colorEditor = new ColorEditor(panel, ui, body, kind, smoke);
        inputs.add(colorEditor.build());
    }

    boolean hasTargets() {
        return !inputs.isEmpty();
    }

    boolean validate() {
        boolean invalid = false;
        for (int i = 0; i < inputs.size(); i++) invalid |= inputs.get(i).invalid();
        return invalid;
    }

    void syncActions(boolean pendingSave, boolean invalid) {
        if (previewBtn == null) return;
        boolean enabled = !panel.busy;
        previewBtn.setDisabled(!enabled || invalid);
        fireBtn.setDisabled(!enabled);
        if (colorEditor != null) colorEditor.updateSummary(pendingSave, invalid);
    }

    private boolean hasInvalid() {
        for (int i = 0; i < inputs.size(); i++) {
            if (inputs.get(i).invalid()) return true;
        }
        return false;
    }

    private void rename(String name) {
        if (!panel.selection.selected().isEmpty()) panel.send("rename", name);
    }

    private void number(ConsoleWidgets ui, Group body, Parameter key, int rowY) {
        var state = panel.selection;
        double min = kinds.stream().mapToDouble(key::min).max().orElseThrow();
        double max = kinds.stream().mapToDouble(key::max).min().orElseThrow();
        String raw = state.value(key, kind);
        double value = Double.parseDouble(raw);
        String low = Parameter.format(min), high = Parameter.format(max);

        ui.text(body, t("param." + key.key()), 352, rowY + 34, 196, 18, .82f, INK, Align.left);
        Label rangeLabel = ui.text(body, low + " - " + high, 552, rowY + 34, 148, 18, .76f, MUTED, Align.right);
        Label errorLabel = ui.text(body, t("range", low, high), 552, rowY + 34, 240, 18, .76f, OFF, Align.right);
        rangeLabel.visible(() -> !errorLabel.visible);

        TextField field = ui.field(body, state.varies(key) ? "" : raw, t("varies"),
                708, rowY + 2, 84, 28, 8, null, () -> !panel.busy);
        field.setAlignment(Align.center);

        var control = new NumberControl(key, ui.scene, field, errorLabel, min, max);
        control.slider = ui.slider(body, min, max, key.step, Math.clamp(value, min, max),
                352, rowY + 6, 348, control::slide, () -> !panel.busy);
        inputs.add(control.draft);
    }

    private void estimate() {
        if (estimateLabel == null) return;
        var state = panel.selection;
        String hText;
        if (state.varies(Parameter.LENGTH) || state.varies(Parameter.TILT)) {
            hText = t("height_mixed");
        } else {
            double length = Double.parseDouble(state.value(Parameter.LENGTH, kind));
            double tilt = Double.parseDouble(state.value(Parameter.TILT, kind));
            hText = t("height", Parameter.format(length * Math.cos(Math.toRadians(tilt))));
        }
        String dText;
        if (state.varies(Parameter.YAW)) {
            dText = t("direction_mixed");
        } else {
            double yaw = Double.parseDouble(state.value(Parameter.YAW, kind));
            dText = t("direction", t("dir." + Math.round(yaw / 45) % 8));
        }
        setText(estimateLabel, hText + " · " + dText);
    }

    private final class NumberControl {
        private final Parameter key;
        private final DraftInput draft;
        private Slider slider;

        NumberControl(Parameter key, arc.scene.Scene scene, TextField field, Label error, double min, double max) {
            this.key = key;
            draft = new DraftInput(scene, field, error, raw -> {
                String normalized = key.normalize(raw, min, max);
                double value = Double.parseDouble(normalized);
                slider.setValue((float) value, false);
                apply(normalized);
                return normalized;
            });
        }

        void slide(double value) {
            var raw = Parameter.format(value);
            draft.show(raw);
            apply(raw);
        }

        private void apply(String raw) {
            panel.selection.patch.putString(key.key(), raw);
            estimate();
            panel.draft();
        }
    }
}
