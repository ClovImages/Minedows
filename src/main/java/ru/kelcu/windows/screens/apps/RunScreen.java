package ru.kelcu.windows.screens.apps;

import com.mojang.blaze3d.Blaze3D;
import it.unimi.dsi.fastutil.Hash;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import ru.kelcu.windows.Windows;
import ru.kelcu.windows.components.Action;
import ru.kelcu.windows.components.builders.WindowBuilder;
import ru.kelcu.windows.screens.DesktopScreen;
import ru.kelcu.windows.screens.apps.browser.BrowserScreen;
import ru.kelcu.windows.screens.apps.wordpad.WordPad;
import ru.kelcu.windows.screens.components.alinlib.EditBox;
import ru.kelcu.windows.screens.dialogs.DialogScreen;
import ru.kelcu.windows.screens.games.minesweeper.Minesweeper;
import ru.kelcu.windows.screens.info.WindowsVersion;
import ru.kelcu.windows.screens.options.ControlPanelScreen;
import ru.kelcu.windows.utils.SoundUtils;
import ru.kelcuprum.alinlib.gui.GuiUtils;
import ru.kelcuprum.alinlib.gui.components.builder.button.ButtonBuilder;
import ru.kelcuprum.alinlib.gui.components.builder.editbox.EditBoxBuilder;
import ru.kelcuprum.alinlib.gui.components.builder.text.TextBuilder;
import ru.kelcuprum.alinlib.gui.components.text.TextBox;

import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;

public class RunScreen extends Screen {
    public RunScreen() {
        super(Component.translatable("minedows.run"));
    }
    public EditBox e;
    @Override
    protected void init() {
        super.init();
        TextBox t = (TextBox) addRenderableWidget(new TextBuilder(Component.translatable("minedows.run.description")).setType(TextBuilder.TYPE.MESSAGE).setStyle(Windows.minedowsStyle).setPosition(40, 5).setWidth(width-50).build());
        e = addRenderableWidget(new ru.kelcu.windows.screens.components.alinlib.EditBox(new EditBoxBuilder(Component.translatable("minedows.run.open")).setStyle(Windows.minedowsStyle).setPosition(40, 15+t.getHeight()).setWidth(width-50)));

        addRenderableWidget(new ButtonBuilder(CommonComponents.GUI_CANCEL, (b) -> minecraft.gui.setScreen(null)).setStyle(Windows.minedowsStyle).setSize(50, 16).setPosition(width-60, Math.max(40+t.getHeight(), height-22)).build());
        addRenderableWidget(new ButtonBuilder(CommonComponents.GUI_OK, (b) -> execute()).setStyle(Windows.minedowsStyle).setSize(50, 16).setPosition(width-120, Math.max(40+t.getHeight(), height-22)).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/start/icons/run.png"), 10, 10, 0, 0, 20, 20, 20, 20);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if(event.isSelection()){
            execute();
            return true;
        }
        return super.keyPressed(event);
    }

    public void execute(){
        String command = e.getValue();
        if(command.isBlank()) return;
        HashMap<String, Action> commands = getCommands();
        if(commands.containsKey(command)){
            SoundUtils.click();
            onClose();
            Windows.executeAction(commands.get(command));
        } else if(FabricLoader.getInstance().isModLoaded("rinku") && (command.startsWith("http://") || command.startsWith("https://"))){
            SoundUtils.click();
            onClose();
            DesktopScreen.addWindow(new WindowBuilder().setScreen(new BrowserScreen(command)).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png")).build());
        } else if(!(command.startsWith("http://") || command.startsWith("https://")) && Path.of(command).toFile().exists()) {
            SoundUtils.click();
            onClose();
            File file = Path.of(command).toFile();
            if(file.isDirectory()){
                DesktopScreen.addWindow(new WindowBuilder().setScreen(new ExplorerScreen(command)).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png")).build());
            } else {
                Blaze3D.openPath(file.toPath());
            }
        } else {
                SoundUtils.error();
                onClose();
                DesktopScreen.addWindow(new WindowBuilder().setScreen(new DialogScreen(Component.literal(command), Component.translatable("minedows.run.error", command), GuiUtils.getResourceLocation("windows", "textures/start/icons/error.png")))
                        .setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/error.png")).build());
        }
    }
    public static HashMap<String, Action> getCommands(){
        HashMap<String, Action> actions = new HashMap<>();
        actions.put("wordpad", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.wordpad"), GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"), new WindowBuilder().setScreen(new WordPad()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"))));
        actions.put("cspaint", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.paint"), GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png")).setScreen(new PaintScreen())));
        actions.put("notepad", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.notepad"), GuiUtils.getResourceLocation("windows", "textures/start/icons/notepad.png"), new WindowBuilder().setSize(325, 240).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/notepad.png")).setScreen(new NotepadScreen())));
        actions.put("minver", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.about"), GuiUtils.getResourceLocation("windows", "textures/start/icons/500.png"), new WindowBuilder().setScreen(new WindowsVersion()).setSize(325, 220).setResizable(false).setButtons(1).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/500.png"))));
        actions.put("explorer", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.explorer"), GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"), new WindowBuilder().setScreen(new ExplorerScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"))));
        actions.put("control", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.control"), GuiUtils.getResourceLocation("windows", "textures/start/icons/computer_gear.png"), new WindowBuilder().setSize(325, 240).setScreen(new ControlPanelScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/computer_gear.png"))));
        actions.put("calc", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.calc"), GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png")).setResizable(false).setSize(206, 165).setScreen(new CalcScreen())));
        actions.put("minecraft", new Action(() ->
                DesktopScreen.addWindow(new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/minecraft.png"))
                        .setScreen(Minecraft.getInstance().level != null ? new PauseScreen(true) : new TitleScreen()).build()),
                Component.literal("Minecraft Menu"), GuiUtils.getResourceLocation("windows", "textures/start/icons/minecraft.png")));
        if(FabricLoader.getInstance().isModLoaded("rinku")) actions.put("clovium", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.browser"), GuiUtils.getResourceLocation("windows", "textures/browser/icon.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/browser/icon.png")).setScreen(new BrowserScreen())));
        actions.put("minmine", new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.minesweeper"), GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png"), new WindowBuilder().setScreen(new Minesweeper()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png"))));
        return actions;
    }
}
