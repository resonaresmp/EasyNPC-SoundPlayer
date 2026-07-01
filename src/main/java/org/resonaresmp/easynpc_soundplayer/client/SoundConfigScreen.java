package org.resonaresmp.easynpc_soundplayer.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.resonaresmp.easynpc_soundplayer.net.ModifyBindingsPacket;
import org.resonaresmp.easynpc_soundplayer.net.SoundNetwork;
import org.resonaresmp.easynpc_soundplayer.sound.SoundBinding;
import org.resonaresmp.easynpc_soundplayer.sound.SoundTrigger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

// The sound editor opened from the "Sounds" button on EasyNPC's config screen. Lists the NPC's
// bindings and offers a small form to add one (a dialog line or a trigger, plus a sound id and
// volume/pitch). All edits go to the server, which answers with the fresh list via applySync().
public class SoundConfigScreen extends Screen {

    // The screen currently open, so the server's sync packet can find it. Only one is open at a time.
    private static SoundConfigScreen instance;

    private final Screen parent;
    private final UUID npc;
    private final Component npcName;
    // The NPC's dialog lines (label -> id). Filled from the server's sync, since dialog data isn't
    // available on the client entity.
    private List<String> dialogLabels = new ArrayList<>();
    private List<UUID> dialogIds = new ArrayList<>();

    private List<SoundBinding> bindings = new ArrayList<>();

    // Add-form state, kept across rebuildWidgets().
    private SoundBinding.Kind kind;
    private int dialogIndex = 0;
    private int triggerIndex = 0;
    private String soundText = "minecraft:entity.villager.yes";
    private String volumeText = "1.0";
    private String pitchText = "1.0";
    private String status = "";

    private int scrollOffset = 0;
    private int visibleRows = 5;

    private EditBox soundBox;
    private EditBox volumeBox;
    private EditBox pitchBox;

    public SoundConfigScreen(Screen parent, UUID npc, Component npcName) {
        super(Component.translatable("easynpc_soundplayer.gui.title"));
        this.parent = parent;
        this.npc = npc;
        this.npcName = npcName;
        this.kind = SoundBinding.Kind.DIALOG;
    }

    /** Opens the editor for an NPC and asks the server for its bindings + dialog lines. */
    public static void open(Screen parent, UUID npc, Component npcName) {
        Minecraft.getInstance().setScreen(new SoundConfigScreen(parent, npc, npcName));
        SoundNetwork.sendToServer(ModifyBindingsPacket.request(npc));
    }

    /** Called from the network thread's synced work when the server sends updated data. */
    public static void applySync(UUID npc, List<SoundBinding> bindings, LinkedHashMap<String, UUID> dialogs) {
        if (instance != null && instance.npc.equals(npc) && Minecraft.getInstance().screen == instance) {
            instance.bindings = new ArrayList<>(bindings);
            instance.dialogLabels = new ArrayList<>(dialogs.keySet());
            instance.dialogIds = new ArrayList<>(dialogs.values());
            if (instance.dialogIndex >= instance.dialogLabels.size()) {
                instance.dialogIndex = 0;
            }
            instance.clampScroll();
            instance.rebuildWidgets();
        }
    }

    @Override
    protected void init() {
        instance = this;
        int cx = this.width / 2;

        // --- add form ---
        int formY = 44;
        addRenderableWidget(Button.builder(kindLabel(), b -> {
            kind = kind == SoundBinding.Kind.DIALOG ? SoundBinding.Kind.TRIGGER : SoundBinding.Kind.DIALOG;
            rebuildWidgets();
        }).bounds(cx - 155, formY, 100, 20).build());
        addRenderableWidget(Button.builder(targetLabel(), b -> {
            cycleTarget();
            rebuildWidgets();
        }).bounds(cx - 50, formY, 205, 20).build());

        int soundY = formY + 24;
        soundBox = new EditBox(this.font, cx - 155, soundY, 260, 20, Component.translatable("easynpc_soundplayer.gui.sound"));
        soundBox.setMaxLength(256);
        soundBox.setValue(soundText);
        soundBox.setResponder(s -> soundText = s);
        addRenderableWidget(soundBox);

        int rowY = soundY + 24;
        volumeBox = numberBox(cx - 121, rowY, volumeText, s -> volumeText = s);
        addRenderableWidget(volumeBox);
        pitchBox = numberBox(cx - 41, rowY, pitchText, s -> pitchText = s);
        addRenderableWidget(pitchBox);
        addRenderableWidget(Button.builder(Component.translatable("easynpc_soundplayer.gui.add"),
                b -> submit(false)).bounds(cx + 15, rowY, 65, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("easynpc_soundplayer.gui.test"),
                b -> submit(true)).bounds(cx + 85, rowY, 60, 20).build());

        // --- bindings list ---
        int listTop = rowY + 40;
        int listBottom = this.height - 40;
        visibleRows = Math.max(1, (listBottom - listTop) / 22);
        clampScroll();
        for (int row = 0; row < visibleRows; row++) {
            int idx = scrollOffset + row;
            if (idx >= bindings.size()) {
                break;
            }
            int y = listTop + row * 22;
            final int removeIndex = idx;
            addRenderableWidget(Button.builder(Component.literal("✖"),
                    b -> SoundNetwork.sendToServer(ModifyBindingsPacket.remove(npc, removeIndex)))
                    .bounds(cx + 130, y, 20, 20).build());
        }
        if (bindings.size() > visibleRows) {
            addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
                scrollOffset = Math.max(0, scrollOffset - 1);
                rebuildWidgets();
            }).bounds(cx + 155, listTop, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
                scrollOffset = Math.min(maxScroll(), scrollOffset + 1);
                rebuildWidgets();
            }).bounds(cx + 155, listTop + 22, 20, 20).build());
        }

        // --- footer ---
        addRenderableWidget(Button.builder(Component.translatable("easynpc_soundplayer.gui.clear"),
                b -> SoundNetwork.sendToServer(ModifyBindingsPacket.clear(npc)))
                .bounds(cx - 155, this.height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(cx + 55, this.height - 28, 100, 20).build());
    }

    private EditBox numberBox(int x, int y, String value, java.util.function.Consumer<String> responder) {
        EditBox box = new EditBox(this.font, x, y, 36, 20, Component.empty());
        box.setValue(value);
        box.setResponder(responder);
        return box;
    }

    private void submit(boolean test) {
        SoundBinding binding = buildBinding();
        if (binding == null) {
            return;
        }
        SoundNetwork.sendToServer(test ? ModifyBindingsPacket.test(npc, binding) : ModifyBindingsPacket.add(npc, binding));
        status = "";
    }

    // Builds a binding from the current form, or null (with a status message) if it isn't valid.
    private SoundBinding buildBinding() {
        ResourceLocation sound = ResourceLocation.tryParse(soundText.trim());
        if (sound == null) {
            status = translate("easynpc_soundplayer.gui.bad_sound");
            return null;
        }
        float volume = parseFloat(volumeText, 1.0f);
        float pitch = Math.max(0f, Math.min(2f, parseFloat(pitchText, 1.0f)));
        if (kind == SoundBinding.Kind.DIALOG) {
            if (dialogLabels.isEmpty()) {
                status = translate("easynpc_soundplayer.gui.no_dialogs");
                return null;
            }
            return SoundBinding.forDialog(dialogIds.get(dialogIndex), dialogLabels.get(dialogIndex), sound, volume, pitch);
        }
        return SoundBinding.forTrigger(SoundTrigger.values()[triggerIndex], sound, volume, pitch);
    }

    private static String translate(String key) {
        return Component.translatable(key).getString();
    }

    private static float parseFloat(String text, float fallback) {
        try {
            return Float.parseFloat(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void cycleTarget() {
        if (kind == SoundBinding.Kind.DIALOG) {
            if (!dialogLabels.isEmpty()) {
                dialogIndex = (dialogIndex + 1) % dialogLabels.size();
            }
        } else {
            triggerIndex = (triggerIndex + 1) % SoundTrigger.values().length;
        }
    }

    private Component kindLabel() {
        return Component.translatable(kind == SoundBinding.Kind.DIALOG
                ? "easynpc_soundplayer.gui.kind_dialog" : "easynpc_soundplayer.gui.kind_trigger");
    }

    private Component targetLabel() {
        if (kind == SoundBinding.Kind.DIALOG) {
            return Component.literal(dialogLabels.isEmpty()
                    ? translate("easynpc_soundplayer.gui.no_dialogs")
                    : dialogLabels.get(dialogIndex));
        }
        return Component.literal(SoundTrigger.values()[triggerIndex].name());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;

        graphics.drawCenteredString(this.font, this.title, cx, 12, 0xFFFFFF);
        graphics.drawCenteredString(this.font, this.npcName, cx, 24, 0xAAAAAA);
        if (!status.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.literal(status), cx, this.height - 42, 0xFF5555);
        }

        // "Vol" / "Pitch" labels above their boxes.
        int rowY = 44 + 48;
        graphics.drawString(this.font, Component.translatable("easynpc_soundplayer.gui.volume"), cx - 155, rowY + 6, 0xFFFFFF);
        graphics.drawString(this.font, Component.translatable("easynpc_soundplayer.gui.pitch"), cx - 75, rowY + 6, 0xFFFFFF);

        // Bindings list.
        int listTop = rowY + 40;
        graphics.drawString(this.font, Component.translatable("easynpc_soundplayer.gui.list_header", bindings.size()), cx - 155, listTop - 12, 0x55FFFF);
        for (int row = 0; row < visibleRows; row++) {
            int idx = scrollOffset + row;
            if (idx >= bindings.size()) {
                break;
            }
            int y = listTop + row * 22 + 6;
            String line = (idx + 1) + ". " + bindings.get(idx).describe();
            graphics.drawString(this.font, this.font.plainSubstrByWidth(line, 275), cx - 152, y, 0xE0E0E0);
        }
    }

    private void clampScroll() {
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll()));
    }

    private int maxScroll() {
        return Math.max(0, bindings.size() - visibleRows);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        if (instance == this) {
            instance = null;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
