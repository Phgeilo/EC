package de.nexusai.inventory;

import net.minecraft.client.gui.GuiGraphics;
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
            response = "Befehle: hilfe | status | profil <crystal|survival|building|mining|custom> | shulker an/aus | shulker phase <1-6> | shulker status | abbrechen";
        } else if (command.equals("status")) {
            response = "Aktives Profil: " + NexusClient.config().profile().label()
                    + ". Shulker-Automatik: " + (NexusClient.config().shulkerAutomation() ? "an" : "aus")
                    + ". " + NexusShulkerRunner.status();
        } else if (command.equals("sortiere ec") || command.equals("sortiere enderchest")) {
            response = "Öffne eine Enderchest und klicke rechts daneben auf 'Nexus'.";
        } else if (command.equals("sortiere inventar")) {
            response = "Öffne dein Inventar und klicke darüber auf 'Nexus'.";
        } else if (command.equals("shulker an") || command.equals("shulker aus")) {
            NexusClient.config().setShulkerAutomation(command.endsWith("an"));
            response = "Shulker-Automatik: " + (command.endsWith("an") ? "an" : "aus")
                    + ". Start über 'Shulker' in der Endertruhe.";
        } else if (command.startsWith("shulker phase ")) {
            try {
                NexusClient.config().setShulkerPhaseLimit(Integer.parseInt(command.substring(14)));
                response = "Phasen-Limit: " + NexusClient.config().shulkerPhaseLimit() + " von 6.";
            } catch (NumberFormatException e) {
                response = "Bitte eine Zahl von 1 bis 6 angeben.";
            }
        } else if (command.equals("shulker status")) {
            response = NexusShulkerRunner.status();
        } else if (command.equals("abbrechen")) {
            NexusShulkerRunner.cancel();
            response = NexusShulkerRunner.running() ? "Abbruch angefordert." : "Es läuft nichts.";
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // renderBackground() NICHT hier aufrufen: Minecraft tut das bereits vor render()
        int panelWidth = Math.min(340, this.width);
        int panelHeight = 170;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE91A2230);
        graphics.fill(left, top, left + panelWidth, top + 2, 0xFF35C9FF);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 14, 0xFFFFFFFF);
        graphics.drawString(this.font, Component.literal("CLIENT DASHBOARD  •  BUILD 0.4.0"),
                left + 20, top + 38, 0xFF7EDFFF);
        graphics.drawWordWrap(this.font, Component.literal(response),
                left + 20, top + 62, panelWidth - 40, 0xFFE7EDF5, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
