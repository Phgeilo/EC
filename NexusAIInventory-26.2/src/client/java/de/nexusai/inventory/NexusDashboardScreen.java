package de.nexusai.inventory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class NexusDashboardScreen extends Screen {
    private EditBox commandInput;
    private String response = "Bereit. Gib 'hilfe' ein, um die verfügbaren Befehle zu sehen.";

    public NexusDashboardScreen() {
        super(Component.literal("Nexus AI Inventory"));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(300, this.width - 20);
        int left = (this.width - panelWidth) / 2;
        // init() läuft auch bei Größenänderungen: Eingabe behalten
        String previousInput = commandInput == null ? "" : commandInput.getValue();

        commandInput = new EditBox(this.font, left, this.height / 2 + 28, panelWidth, 20,
                Component.literal("Befehl"));
        commandInput.setMaxLength(160);
        commandInput.setHint(Component.literal("z. B. status oder sortiere ec"));
        commandInput.setValue(previousInput);
        addRenderableWidget(commandInput);

        addRenderableWidget(Button.builder(Component.literal("Ausführen"), button -> runCommand())
                .bounds(left + panelWidth - 86, this.height / 2 + 56, 86, 20)
                .build());

        addRenderableWidget(Button.builder(Component.literal("Schließen"), button -> onClose())
                .bounds(left, this.height / 2 + 56, 86, 20)
                .build());

        setInitialFocus(commandInput);
    }

    private void runCommand() {
        String command = commandInput.getValue().trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
        if (command.isEmpty()) {
            response = "Bitte gib zuerst einen Befehl ein.";
        } else if (command.equals("hilfe") || command.equals("help")) {
            response = "Befehle: hilfe | status | sortiere ec | sortiere inventar | profil crystal, survival, building, mining, custom";
        } else if (command.equals("status")) {
            response = "Aktives Profil: " + NexusClient.config().profile().label()
                    + ". Sortiert wird nur nach Vorschau und Bestätigung.";
        } else if (command.equals("sortiere ec") || command.equals("sortiere enderchest")) {
            response = "Öffne eine Enderchest und klicke rechts daneben auf 'Nexus'.";
        } else if (command.equals("sortiere inventar")) {
            response = "Öffne dein Inventar und klicke darüber auf 'Nexus'.";
        } else if (command.startsWith("profil ")) {
            selectProfile(command.substring(7).replace(" pvp", ""));
        } else {
            response = "Befehl nicht erkannt. Tippe 'hilfe'.";
        }
    }

    private void selectProfile(String name) {
        for (SortProfile profile : SortProfile.values()) {
            String key = profile.name().toLowerCase(Locale.ROOT).replace("_pvp", "");
            if (key.equals(name)) {
                NexusClient.config().setProfile(profile);
                response = "Profil gewählt: " + profile.label();
                return;
            }
        }
        response = "Unbekanntes Profil: " + name;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation() && commandInput.isFocused()) {
            runCommand();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Den Hintergrund NICHT hier zeichnen: Minecraft tut das bereits vor extractRenderState()
        int panelWidth = Math.min(340, this.width);
        int panelHeight = 170;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE91A2230);
        graphics.fill(left, top, left + panelWidth, top + 2, 0xFF35C9FF);
        graphics.centeredText(this.font, this.title, this.width / 2, top + 14, 0xFFFFFFFF);
        graphics.text(this.font, Component.literal("CLIENT DASHBOARD  •  BUILD 0.3.0  •  MC 26.2"),
                left + 20, top + 38, 0xFF7EDFFF, true);
        graphics.textWithWordWrap(this.font, Component.literal(response),
                left + 20, top + 62, panelWidth - 40, 0xFFE7EDF5, false);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
