package dev.cloudfl4re.monopyro.console;

import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.TextButton;
import arc.scene.ui.TextField;
import arc.util.Align;
import com.github.squi2rel.arc.backend.minecraft.ArcRuntime;
import dev.cloudfl4re.monopyro.api.DeviceKind;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static dev.cloudfl4re.monopyro.console.ConsoleWidgets.*;
import static dev.cloudfl4re.monopyro.console.Lang.t;

final class Dashboard {
    enum Section { FRAME, HEADER, GROUPS, DEVICES, INSPECTOR, LAYOUTS, FOOTER }

    private final DeskPanel panel;
    private final ConsoleWidgets chrome;
    private final ConsoleWidgets ui;
    private final ConsoleWidgets switcherUi;
    private final ConsoleDrawables.BatchGroup body = ConsoleDrawables.batchGroup();
    private final ConsoleDrawables.BatchGroup switcher = ConsoleDrawables.batchGroup();
    private final DeviceSidebar sidebar;
    private final Inspector inspector;
    private final LayoutList layouts;
    private final EnumSet<Section> pending = EnumSet.allOf(Section.class);
    private boolean chromeBuilt;
    private ConsoleDrawables.Box dot;
    private Label titleLabel, statusLabel, summaryLabel, footerLabel, rightFooterLabel;
    private ConsoleDrawables.ActionButton layoutsPill;
    private String lastTitle = "", lastEditor = "", lastNotice = "", lastHover = "", lastSwitcherKey = "";
    private int lastNoticeId = -1, lastTab = -1, lastSelected = -1, lastGroups = -1, lastLayoutCount = -1;
    private boolean lastDirty, lastSaving, lastInvalid, lastBusy, lastLocked, statusChanged = true;

    Dashboard(DeskPanel panel) {
        this.panel = panel;
        chrome = new ConsoleWidgets(panel.mount.scene);
        ui = new ConsoleWidgets(panel.mount.scene);
        switcherUi = new ConsoleWidgets(panel.mount.scene);
        sidebar = new DeviceSidebar(panel);
        inspector = new Inspector(panel);
        layouts = new LayoutList(panel);
        body.setTransform(false);
        body.touchable = Touchable.childrenOnly;
        switcher.setTransform(false);
    }

    void refresh(Section... sections) {
        if (sections.length == 0) pending.addAll(EnumSet.range(Section.HEADER, Section.FOOTER));
        else for (var section : sections) pending.add(section);
    }

    boolean needsBuild() {
        return !pending.isEmpty();
    }

    boolean dragging() {
        return ui.dragging();
    }

    boolean invalid() {
        return panel.selection.tab == 0 && inspector.validate();
    }

    void scrollTo(UUID id) {
        sidebar.scrollTo(id);
    }

    void build() {
        boolean rebuildChrome = !chromeBuilt || pending.contains(Section.FRAME);
        boolean rebuildBody = rebuildChrome
                || pending.contains(Section.GROUPS)
                || pending.contains(Section.DEVICES)
                || pending.contains(Section.INSPECTOR)
                || pending.contains(Section.LAYOUTS);
        pending.clear();
        if (rebuildChrome) buildChrome();
        if (rebuildBody) buildBody();
        statusChanged = true;
        update();
    }

    private void buildChrome() {
        chromeBuilt = true;
        var root = panel.mount.root;
        root.clearChildren();
        panel.mount.grip.clearChildren();
        switcher.clearChildren();
        chrome.clear();
        switcherUi.clear();
        lastSwitcherKey = "";

        surface(root, 0, 0, PanelMount.WIDTH, PanelMount.HEIGHT, ConsoleDrawables.box(BG, BORDER, 1, 16));
        surface(root, 16, 780, PanelMount.WIDTH - 32, 48, PANEL_BOX);

        add(root, panel.mount.grip, 16, 780, 214, 48);
        titleLabel = chrome.text(panel.mount.grip, headerTitle(), 16, 10, 192, 28, 1.14f, INK, Align.left);

        surface(root, 234, 792, 112, 24, CARD_BOX);
        dot = ConsoleDrawables.solid(OK, 4);
        surface(root, 244, 800, 8, 8, dot);
        statusLabel = chrome.text(root, t("ready"), 258, 794, 82, 20, .78f, SECONDARY, Align.left);

        surface(root, 354, 788, 288, 32, CARD_BOX);
        summaryLabel = chrome.text(root, "", 366, 794, 264, 20, .82f, INK, Align.left);

        add(root, switcher, 650, 788, 304, 32);

        chrome.button(root, t("layouts"), 964, 788, 78, 32,
                () -> panel.change(() -> panel.selection.tab = panel.selection.tab == 1 ? 0 : 1),
                () -> panel.selection.tab == 1, () -> !panel.busy, false, false);
        chrome.button(root, t(panel.slot == 0 ? "place" : "screen"), 1050, 788, 100, 32, () -> {
            if (panel.slot == 0) panel.place();
            else panel.send("screen");
        }, NEVER, () -> !panel.busy, false, false);
        chrome.button(root, t(panel.slot == 0 ? "close" : "hide"), 1158, 788, 86, 32,
                panel::closePanel, NEVER, ALWAYS, false, false);

        var lock = ConsoleDrawables.lockButton(panel.mount.scene.getStyle(TextButton.TextButtonStyle.class),
                RAISED, INK, BORDER, 0xffffff, STRONG, INK, DARK, 0x52525b, 1, 8, true);
        add(root, lock, 1252, 788, 40, 32).clicked(() -> {
            if (panel.slot != 0 && !panel.busy) panel.send("lock");
        });
        chrome.bind(() -> {
            lock.setActive(panel.locked);
            lock.setDisabled(panel.slot == 0 || panel.busy);
        });

        add(root, body, 0, 0, PanelMount.WIDTH, 780);

        footerLabel = chrome.text(root, "", 24, 8, 680, 20, .80f, MUTED, Align.left);
        rightFooterLabel = chrome.text(root, "", 720, 8, panel.slot == 0 ? 492 : 572, 20, .78f, MUTED, Align.right);
        if (panel.slot == 0) {
            surface(root, 1228, 8, 22, 20, ConsoleDrawables.box(CARD, STRONG, 1, 4));
            chrome.text(root, "K", 1228, 8, 22, 20, .82f, INK, Align.center);
            chrome.text(root, t("hide"), 1254, 8, 42, 20, .76f, MUTED, Align.left);
        }
    }

    private void buildBody() {
        sidebar.save();
        layouts.save();
        body.clearChildren();
        ui.clear();
        inspector.clear();
        layoutsPill = null;

        buildTabs();
        buildGroups();

        if (panel.selection.tab == 0) {
            sidebar.build(ui, body);
            inspector.build(ui, body);
        } else {
            layouts.build(ui, body);
        }
        ui.refresh();
    }

    private void buildTabs() {
        var state = panel.selection;
        var directory = panel.session.directory;
        surface(body, 16, 732, PanelMount.WIDTH - 32, 40, PANEL_BOX);

        int[] counts = new int[DeviceKind.values().length + 1];
        counts[0] = directory.devices.size();
        for (var device : directory.devices.values()) counts[device.kind().ordinal() + 1]++;
        for (int i = 0; i < counts.length; i++) {
            int filter = i;
            String label = t("filter." + i) + "  " + counts[i];
            ui.button(body, label, 24 + i * 138, 736, 132, 32, () -> panel.change(() -> {
                state.tab = 0;
                state.filter = filter;
                state.page = 0;
                sidebar.resetScroll();
            }), () -> state.tab == 0 && state.filter == filter, () -> !panel.busy, false, false);
        }

        TextField searchField = ui.field(body, state.search, t("search_hint"),
                738, 736, 226, 32, 48, text -> applySearch(text), () -> !panel.busy);
        ui.button(body, t("search"), 970, 736, 64, 32,
                () -> applySearch(searchField.getText()),
                NEVER, () -> !panel.busy, false, false);

        layoutsPill = ui.button(body, layoutsPillText(), 1044, 736, 252, 32,
                () -> panel.change(() -> state.tab = state.tab == 1 ? 0 : 1),
                () -> state.tab == 1, () -> !panel.busy, false, false);
    }

    private void applySearch(String text) {
        var state = panel.selection;
        panel.change(() -> {
            state.tab = 0;
            state.search = text.strip();
            state.page = 0;
            sidebar.resetScroll();
        });
    }

    private void buildGroups() {
        var state = panel.selection;
        var directory = panel.session.directory;
        boolean hasSelection = !state.selected().isEmpty();
        surface(body, 16, 684, PanelMount.WIDTH - 32, 40, PANEL_BOX);

        TextField groupName = ui.field(body, panel.groupField, t("group_hint"),
                24, 688, 152, 32, 24, text -> {
                    String trimmed = text.strip();
                    if (!trimmed.isEmpty() && !directory.groups.containsKey(trimmed)) {
                        panel.send("create", text);
                    }
                }, () -> !panel.busy);
        groupName.changed(() -> {
            panel.groupField = groupName.getText();
            ui.refresh();
        });

        ui.button(body, t("create"), 182, 688, 68, 32,
                () -> panel.send("create", groupName.getText()),
                NEVER, () -> !panel.busy && !groupName.getText().isBlank()
                        && !directory.groups.containsKey(groupName.getText().strip()),
                false, false);
        ui.button(body, t("join"), 256, 688, 68, 32,
                () -> panel.send("add", groupName.getText()),
                NEVER, () -> !panel.busy && hasSelection && directory.groups.containsKey(groupName.getText().strip()),
                false, false);
        ui.button(body, t("leave"), 330, 688, 68, 32,
                () -> panel.send("remove", groupName.getText()),
                NEVER, () -> !panel.busy && hasSelection && directory.groups.containsKey(groupName.getText().strip()),
                false, false);

        var names = List.copyOf(directory.groups.keySet());
        if (names.isEmpty()) {
            ui.text(body, t("no_groups"), 412, 694, 300, 20, .80f, MUTED, Align.left);
            return;
        }
        int pages = Math.max(1, (names.size() + 3) / 4);
        state.groupPage = Math.clamp(state.groupPage, 0, pages - 1);
        if (pages > 1) {
            ui.button(body, "<", 408, 688, 28, 32,
                    () -> panel.change(() -> state.groupPage--, Section.GROUPS),
                    NEVER, () -> !panel.busy && state.groupPage > 0, false, false);
            ui.button(body, ">", 1268, 688, 28, 32,
                    () -> panel.change(() -> state.groupPage++, Section.GROUPS),
                    NEVER, () -> !panel.busy && state.groupPage + 1 < pages, false, false);
        }
        int startX = pages > 1 ? 444 : 412;
        for (int i = state.groupPage * 4, j = 0; i < names.size() && j < 4; i++, j++) {
            String name = names.get(i);
            int x = startX + j * 206;
            surface(body, x, 688, 198, 32, CARD_BOX);
            String label = Lang.cut(name, 10) + "  " + directory.groups.get(name).size();
            ui.button(body, label, x + 4, 692, 152, 24, () -> {
                panel.groupField = name;
                if (state.groupNames.size() >= 64 && !state.groupNames.contains(name)) {
                    panel.note(t("group_limit"), true);
                    return;
                }
                panel.changeSelection(() -> {
                    state.tab = 0;
                    state.group(name);
                });
            }, () -> state.groupNames.contains(name), () -> !panel.busy, false, false, Align.left);
            ui.button(body, t("delete_short"), x + 160, 692, 34, 24, () -> {
                if (panel.confirm("delete_group/" + name, name)) panel.send("delete_group", name);
            }, NEVER, () -> !panel.busy, false, false);
        }
    }

    void update() {
        if (!chromeBuilt || needsBuild()) return;
        var state = panel.selection;
        boolean live = state.tab == 0;
        if (live) sidebar.update();

        boolean dirty = live && !state.patch.isEmpty();
        boolean invalid = live && inspector.validate();
        String hovered = live ? sidebar.hoveredHint() : "";
        String currentTitle = headerTitle();
        int selectedCount = state.selected().size();
        int groupCount = state.groupNames.size();
        int layoutCount = panel.session.layouts.size();
        String switcherKey = switcherKey();

        if (!statusChanged
                && dirty == lastDirty
                && invalid == lastInvalid
                && panel.saving() == lastSaving
                && panel.busy == lastBusy
                && panel.locked == lastLocked
                && state.tab == lastTab
                && selectedCount == lastSelected
                && groupCount == lastGroups
                && layoutCount == lastLayoutCount
                && panel.noticeId == lastNoticeId
                && panel.notice.equals(lastNotice)
                && panel.editor.equals(lastEditor)
                && hovered.equals(lastHover)
                && currentTitle.equals(lastTitle)
                && switcherKey.equals(lastSwitcherKey)) {
            return;
        }

        statusChanged = false;
        lastDirty = dirty;
        lastInvalid = invalid;
        lastSaving = panel.saving();
        lastBusy = panel.busy;
        lastLocked = panel.locked;
        lastTab = state.tab;
        lastSelected = selectedCount;
        lastGroups = groupCount;
        lastLayoutCount = layoutCount;
        lastNoticeId = panel.noticeId;
        lastNotice = panel.notice;
        lastEditor = panel.editor;
        lastHover = hovered;
        lastTitle = currentTitle;

        if (live) inspector.syncActions(dirty, invalid);
        setText(titleLabel, currentTitle);

        int dotColor = (panel.busy || invalid) ? OFF : (dirty || panel.saving()) ? WARN : OK;
        dot.setBg(dotColor);
        String statusText = panel.busy ? t("busy_short")
                : invalid ? t("invalid_short")
                : (panel.saving() || dirty) ? t("saving")
                : selectedCount > 0 ? t("auto_saved")
                : t("ready");
        setText(statusLabel, statusText);

        String summary = selectedCount == 0 && groupCount == 0 ? t("nothing")
                : groupCount == 0 ? t("selected", selectedCount)
                : t("selected_groups", selectedCount, groupCount);
        setText(summaryLabel, panel.busy ? t("editing", panel.editor) : summary);

        if (layoutsPill != null) {
            String pillText = layoutsPillText();
            if (!pillText.contentEquals(layoutsPill.getText())) layoutsPill.setText(pillText);
        }

        String notice = panel.notice;
        if (!notice.isEmpty()) {
            setText(footerLabel, notice);
            footerLabel.setColor(color(panel.warning ? OFF : INK));
        } else {
            String idle = !live ? t("layout_tip")
                    : panel.busy ? t("readonly")
                    : selectedCount == 0 ? t("choose")
                    : t("auto_save_tip");
            setText(footerLabel, idle);
            footerLabel.setColor(color(MUTED));
        }

        String rightHint = !hovered.isEmpty() ? hovered
                : !live ? t("layout_keep")
                : panel.busy ? t("editing", panel.editor)
                : "";
        setText(rightFooterLabel, rightHint);

        if (!switcherKey.equals(lastSwitcherKey)) {
            lastSwitcherKey = switcherKey;
            rebuildSwitcher();
        }
        switcherUi.refresh();
        chrome.refresh();
    }

    private void rebuildSwitcher() {
        var slots = panel.session.layouts;
        ArcRuntime.withScene(panel.mount.scene, () -> {
            switcher.clearChildren();
            switcherUi.clear();
            if (slots.isEmpty()) return;
            int x = 0;
            for (var entry : slots.entrySet()) {
                int slot = entry.getKey();
                switcherUi.button(switcher, "#" + slot, x, 0, 34, 32, () -> panel.change(() -> {
                    panel.selection.tab = 1;
                    panel.selection.layout = slot;
                }), () -> panel.selection.tab == 1 ? panel.selection.layout == slot : panel.slot == slot,
                        () -> !panel.busy, false, false);
                x += 37;
            }
            switcherUi.refresh();
        });
    }

    private String switcherKey() {
        var sb = new StringBuilder();
        for (int slot : panel.session.layouts.keySet()) sb.append(slot).append(',');
        sb.append('|').append(panel.selection.tab).append('|').append(panel.selection.layout).append('|').append(panel.slot);
        return sb.toString();
    }

    private String headerTitle() {
        return panel.slot == 0 ? t("console_title") : Lang.cut(panel.title, 14);
    }

    private String layoutsPillText() {
        return t("layouts") + " · " + t("usage", panel.session.layouts.size());
    }

    void dispose() {
        chrome.clear();
        ui.clear();
        switcherUi.clear();
        inspector.clear();
    }
}
