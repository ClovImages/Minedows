package ru.kelcu.windows.screens;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.mojang.realmsclient.RealmsMainScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
//#if MC >= 12110
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import oshi.SystemInfo;
import oshi.hardware.PowerSource;
import ru.kelcu.windows.Windows;
import ru.kelcu.windows.components.Action;
import ru.kelcu.windows.components.Cursor;
import ru.kelcu.windows.components.Window;
import ru.kelcu.windows.components.builders.WindowBuilder;
import ru.kelcu.windows.mods.FlashbackActions;
import ru.kelcu.windows.mods.ModMenuActions;
import ru.kelcu.windows.screens.apps.*;
import ru.kelcu.windows.screens.apps.browser.BrowserScreen;
import ru.kelcu.windows.screens.apps.for_arts.FakeAudioPlayerScreen;
import ru.kelcu.windows.screens.apps.wordpad.WordPad;
import ru.kelcu.windows.screens.components.LabelWidget;
import ru.kelcu.windows.screens.components.VerticalConfigureScrolWidget;
import ru.kelcu.windows.screens.games.minesweeper.Minesweeper;
import ru.kelcu.windows.screens.options.ControlPanelScreen;
import ru.kelcu.windows.screens.options.SoundMixerScreen;
import ru.kelcu.windows.utils.*;
import ru.kelcuprum.alinlib.AlinLib;
import ru.kelcuprum.alinlib.config.Config;
import ru.kelcuprum.alinlib.gui.Colors;
import ru.kelcuprum.alinlib.gui.GuiUtils;
import ru.kelcuprum.alinlib.gui.toast.ToastBuilder;

import javax.swing.filechooser.FileSystemView;
import java.io.File;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ExecutionException;

import static ru.kelcuprum.alinlib.gui.Colors.*;
import static ru.kelcuprum.alinlib.gui.GuiUtils.interpolate;

public class DesktopScreen extends Screen {
    public static ArrayList<Window> windows = new ArrayList<>();
    public DesktopScreen() {
        super(Component.translatable("minedows.desktop"));
    }

    public boolean startMenuShowed = false;
    public static long lastClosedWindow;

    @Override
    public boolean isPauseScreen() {
        boolean b = true;
        for(Window window : windows){
            if (window.screen != null && !window.screen.isPauseScreen()) {
                b = false;
                break;
            }
        }
        return b;
    }

    VerticalConfigureScrolWidget verticalConfigureScrolWidget;
    int xWindows;
    @Override
    protected void init() {
        int x = 7, y = 7;
        for(Action action : getLabelActions()){
                Config config = new Config(Windows.config.getJsonObject(action.title.toString(), new JsonObject()));
                if (config.getBoolean("enable", true)) {
                    LabelWidget label = new LabelWidget(config.getNumber("x", x).intValue(), config.getNumber("y", y).intValue(), 40,
                            action);
                    label.setConfig(action.title.toString(), config);
                    label.setDefaultPosition(x, y);
                    if (!Windows.config.getBoolean("LABEL.CUSTOM_POS", false)) label.setPosition(x, y);
                    if (label.getY() + label.getHeight() > height - taskbarSize) {
//                        if (label.getY() == y) {
                            y = 7;
                            x += label.getWidth() + 7;
//                        }
                        label.setPosition(x, y);
                    }
                    addRenderableWidget(label);
                    y += (label.getHeight() + 7);
                }
        }
        if(Windows.isModMenuInstalled()){
            ArrayList<ModMenuActions.ModInfo> mods = ModMenuActions.getMods();
            for(ModMenuActions.ModInfo mod : mods){
                Config config = new Config(Windows.config.getJsonObject(mod.id(), new JsonObject()));
                if(config.getBoolean("enable", !mod.isLibrary())) {
                    LabelWidget label = new LabelWidget(config.getNumber("x", x).intValue(), config.getNumber("y", y).intValue(), 40,
                            new Action(Action.Type.OPEN_SCREEN, Component.literal(mod.name()), mod.icon(), mod.screen()));
                    label.setConfig(mod.id(), config);
                    label.setDefaultPosition(x, y);
                    if(!Windows.config.getBoolean("LABEL.CUSTOM_POS", false)) label.setPosition(x, y);
                    if (label.getY() + label.getHeight() > height - taskbarSize) {
                        if (label.getY() == y) {
                            y = 7;
                            x += label.getWidth() + 7;
                        }
                        label.setPosition(x, y);
                    }
                    addRenderableWidget(label);
                    y += (label.getHeight() + 7);
                }
            }
        }
        if(verticalConfigureScrolWidget == null){
            verticalConfigureScrolWidget = new VerticalConfigureScrolWidget(xWindowTask, height, width-taskbarSize-xWindowTask-((2 + 8 + font.width(AlinLib.localization.getParsedText("{time}")))), 3, Component.empty(), (scroller) -> {
                scroller.innerHeight = 0;
                for (Window widget : taskbarWindow) {
                    int xAdditional = 0;
                    if(widget.icon != null) xAdditional=15;
                    if(taskbarWindow.indexOf(widget) == 0) {
                        xWindows = xWindowTask + (int) (scroller.innerHeight - scroller.scrollAmount());
                    }
                    Component title = widget.screen.getTitle().equals(Component.empty()) ? Component.literal(String.format("%s.exe", widget.screen.getClass().getSimpleName())) : widget.screen.getTitle();
                    scroller.innerHeight += (2 + 8 + xAdditional + font.width(title) + 2);
                }
                scroller.innerHeight -=8;
            });
        } else {
            verticalConfigureScrolWidget.innerHeight = 0;
            verticalConfigureScrolWidget.setScrollAmount(0);
            verticalConfigureScrolWidget.setWidth(width-taskbarSize-xWindowTask-4-((2 + 8 + font.width(AlinLib.localization.getParsedText("{time}")))));
            verticalConfigureScrolWidget.setPosition(xWindowTask, height);
        }
        for(Window window : windows){
            if(window.maximize){
                window.setSize(width, height-taskbarSize);
                window.screen.resize((int) window.width - 6, (int) window.height - 22);
            } else {
                if(window.isResizable() && (height < window.height || width < window.width)){
                    int wi = 0;
                    int he = 0;
                    if(height < window.height) he = (int) (height*0.75);
                    else he = (int) window.height;
                    if(width < window.width) wi = (int) (width*0.75);
                    else wi = (int) window.width;
                    window.setSize(wi, he);
                    window.screen.resize(wi-6, he-19);
                }
                if(window.x < 0 || window.y < 0 || window.x > width || window.y > height-taskbarSize){
                    window.setPosition(0, 0);
                }
            }
        }
    }
    public static ArrayList<Action> getTaskbarActions(){
        float sound = Minecraft.getInstance().options.getFinalSoundSourceVolume(SoundSource.MASTER);
        ArrayList<Action> actions = new ArrayList<>();
        actions.add(new Action(() -> {
            for(Window window : windows){
                if(window.screen instanceof SoundMixerScreen){
                    windows.getLast().active = false;
                    windows.remove(window);
                    window.active = true;
                    windows.addLast(window);
                    return;
                }
            }
            addWindow(new WindowBuilder().setSize(460, 200).setPosition(Minecraft.getInstance().gui.screen().width-460, Minecraft.getInstance().gui.screen().height-220).setIcon(GuiUtils.getResourceLocation("windows", "textures/sound_mixer/main.png")).setResizable(false).setScreen(new SoundMixerScreen()).build());
        }, Component.translatable("minedows.start.volume", (int) (sound * 100) +"%"), WinColors.getLightIcon(String.format("textures/start/volume_%s",
                sound == 0 ? "muted" : sound <= 0.1 ? "low" : sound <= 0.8 ? "ok" : "max"))));
        if(FabricLoader.getInstance().isModLoaded("flashback")){
            actions.addAll(FlashbackActions.getActions());
        }
        SystemInfo si = new SystemInfo();
        if(si.getHardware().getPowerSources() != null && !si.getHardware().getPowerSources().isEmpty()){
            for(PowerSource ps : si.getHardware().getPowerSources()){
                if(ps.getCurrentCapacity() == 0 || ps.getMaxCapacity() == 0) continue;
                double p = ps.getCurrentCapacity() / (double) ps.getMaxCapacity();
                actions.add(new Action(() -> Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CAT_AMBIENT_BABY.value(), 1f, 1f)), Component.translatable("minedows.start.battery", String.format("%.1f%%", p * 100), ps.isCharging() ? Component.translatable("minedows.start.battery.charging") : Component.empty()), Identifier.fromNamespaceAndPath("windows", String.format("textures/start/battery_%s%s.png",
                        p == 0 ? "low" : p <= 0.3 ? "ok" : p <= 0.8 ? "very_ok" : "max", ps.isCharging() ? "_c" : ""))));
            }
        }
        return actions;
    }

    public static ArrayList<Action> getLabelActions(){
        ArrayList<Action> apps = new ArrayList<>();
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.paint"), GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png")).setScreen(new PaintScreen())));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.calc"), GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png")).setResizable(false).setSize(206, 165).setScreen(new CalcScreen())));
        if(FabricLoader.getInstance().isModLoaded("rinku")) apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.browser"), GuiUtils.getResourceLocation("windows", "textures/browser/icon.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/browser/icon.png")).setScreen(new BrowserScreen())));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.control"), GuiUtils.getResourceLocation("windows", "textures/start/icons/computer_gear.png"), new WindowBuilder().setSize(325, 240).setScreen(new ControlPanelScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/computer_gear.png"))));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.notepad"), GuiUtils.getResourceLocation("windows", "textures/start/icons/notepad.png"), new WindowBuilder().setSize(325, 240).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/notepad.png")).setScreen(new NotepadScreen())));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.explorer"), GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"), new WindowBuilder().setScreen(new ExplorerScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"))));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.minesweeper"), GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png"), new WindowBuilder().setScreen(new Minesweeper()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png"))));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.wordpad"), GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"), new WindowBuilder().setScreen(new WordPad()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"))));
        apps.add(new Action(() ->
            addWindow(new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/minecraft.png"))
                    .setScreen(Minecraft.getInstance().level != null ? new PauseScreen(true) : new TitleScreen()).build()),
                Component.literal("Minecraft Menu"), GuiUtils.getResourceLocation("windows", "textures/start/icons/minecraft.png")));
        apps.addAll(ModManager.getActions(false));
        if(!Windows.config.getString("explorer_links", String.format("%s%sDesktop", System.getProperty("user.home"), File.separator)).isBlank()){
            String d = Windows.config.getString("explorer_links", String.format("%s%sDesktop", System.getProperty("user.home"), File.separator));
            File file = new File(d);
            if(file.exists() && file.isDirectory()){
                for(File f : file.listFiles()){
                    if(f.getName().toLowerCase().endsWith(".lnk")){
                        String n = fsv.getSystemDisplayName(f);
                        if(n.endsWith(".lnk")) n = n.substring(0, n.length()-4);
                        apps.add(new Action(() -> Blaze3D.openPath(f.toPath()),
                                Component.literal(n), ExplorerScreen.getIcon(f)));
                    }
                }
            }
        }
        return apps;
    }

    private static FileSystemView fsv = FileSystemView.getFileSystemView();

    public static ArrayList<Window> taskbarWindow = new ArrayList<>();
    public static void addWindow(Window window){
        for(Window sWindows : windows){
            if(sWindows.x == window.x) window.x+=5;
            if(sWindows.y== window.y) window.y+=5;
        }
        if(window.visible && !windows.isEmpty()) {
            window.active = true;
            windows.getLast().active = false;
        }
        window.screen.init((int) window.width - 6, (int) window.height - 22);
        windows.add(window);
        taskbarWindow.add(window);
    }

    public static void removeWindow(Window window){
        if(windows.contains(window)) {
            lastClosedWindow = System.currentTimeMillis();
            window.screen.removed();
            windows.remove(window);
            taskbarWindow.remove(window);
            window.screen.onClose();
        }
    }

    Component startComponent = Component.translatable("minedows.start");

    public Perlin2D perlin = new Perlin2D(0L);
    int xPerlin = 0;
    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Background
        if(minecraft.level != null) super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
        else {
            switch(Windows.config.getNumber("WALLPAPER.TYPE", 3).intValue()){
                case 1 -> guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("minedows", "perlin"), 0, 0, 0, 0, width, height, width, height);
                case 2 -> {
                    extractPanorama(guiGraphics, partialTick);
                    guiGraphics.fill(0, 0, width, height, 0x5F000000);
                }
                case 3, 4 -> {
                    int x = 0;
                    int y = 0;
                    double scale;
                    scale = (double) WallpaperUtil.width / width;
                    int ww = (int) (WallpaperUtil.width / scale);
                    int wh = (int) (WallpaperUtil.height / scale);
                    if(wh < height){
                        scale = (double) WallpaperUtil.height / height;
                        ww = (int) (WallpaperUtil.width / scale);
                        wh = height;
                    }
                    x = (ww-width) / 2;
                    y = (wh-height) / 2;
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WallpaperUtil.location, 0, 0, x, y, ww, wh, ww, wh);
                }
                default -> guiGraphics.fill(0, 0, width, height, Windows.config.getNumber("WALLPAPER.COLOR", 0xFF177f96).intValue());
            }
//            int SEED = 0;
//            double FREQUENCY = 1.0 / 24.0;
//            for(int xd = 0; xd<width;xd+=6){
//                for(int yd = 0; yd<height;yd+=6){
//                    float value = perlin.getNoise((xd+xPerlin) / 100f, yd / 100f, 8, 0.2f) + .5f;
//                    int color = value > 0.5 ? 0xFF000000 : 0xFFFFFFFF;
//                    guiGraphics.fill(xd, yd, xd+6, yd+6, color);
//                }
//            }
//            xPerlin++;
//
        }
    }

    public int taskbarSize = 20;
    int startMenuWidth = 150;
    int startMenuHeight = 150;
    // TODO: Windows XP Style
    public HashMap<String, ArrayList<Action>> getAppsActionMainMenu(){
        HashMap<String, ArrayList<Action>> links = new HashMap<>();
        if(minecraft == null) return links;
        ArrayList<Action> apps = new ArrayList<>();
        if (Windows.isModMenuInstalled() || Windows.isCatalogueInstalled()) {
            apps.add(new Action(Action.Type.OPEN_SCREEN, (Windows.isModMenuInstalled() ? ModMenuActions.getModText() : Windows.isCatalogueInstalled() ? Component.translatable("catalogue.gui.mod_list") : Component.empty()), GuiUtils.getResourceLocation("windows", "textures/start/icons/cmd.png"), ModMenuActions.getScreen()));
        }
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.minesweeper"), GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png"), new WindowBuilder().setScreen(new Minesweeper()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png"))));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.paint"), GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png")).setScreen(new PaintScreen())));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.calc"), GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png")).setResizable(false).setSize(206, 165).setScreen(new CalcScreen())));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.explorer"), GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"), new WindowBuilder().setScreen(new ExplorerScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"))));
        if (FabricLoader.getInstance().isModLoaded("rinku"))
            apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.browser"), GuiUtils.getResourceLocation("windows", "textures/browser/icon.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/browser/icon.png")).setScreen(new BrowserScreen())));
        apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.wordpad"), GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"), new WindowBuilder().setScreen(new WordPad()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"))));
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.debug"), GuiUtils.getResourceLocation("windows", "textures/start/icons/debug.png"), new DebugScreen()));
        }
        apps.addAll(ModManager.getActions(true));
        links.put("0", apps);
        if (Windows.config.getBoolean("enable_art_programms", false)) {
            ArrayList<Action> art = new ArrayList<>();
            art.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.audio_player"), GuiUtils.getResourceLocation("windows", "textures/start/icons/media_player.png"), new WindowBuilder().setScreen(new FakeAudioPlayerScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/media_player.png"))));
            links.put("1", art);
        }
        return links;
    }
    public HashMap<String, ArrayList<Action>> getActionsMainMenu(){
        HashMap<String, ArrayList<Action>> links = new HashMap<>();
        if(minecraft == null) return links;

        if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            ArrayList<Action> system = new ArrayList<>();
            system.add(new Action(Action.Type.STOP_GAME, Component.translatable("minedows.start.stop"), GuiUtils.getResourceLocation("windows", "textures/start/icons/shutdown.png")));
            if (Minecraft.getInstance().level != null) {
                system.add(new Action(Action.Type.DISCONNECT, Component.translatable("minedows.start.disconnect"), GuiUtils.getResourceLocation("windows", "textures/start/icons/key_world.png")));
                system.add(new Action(Action.Type.UNPAUSE_GAME, Component.translatable("minedows.start.resume"), GuiUtils.getResourceLocation("windows", "textures/start/icons/pwgoodstore.png")));
            }
            links.put("0", system);
            ArrayList<Action> config = new ArrayList<>();
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("options.accessibility"), GuiUtils.getResourceLocation("windows", "textures/start/icons/accessibility.png"), new AccessibilityOptionsScreen(null, minecraft.options)));
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("options.language"), GuiUtils.getResourceLocation("windows", "textures/start/icons/language.png"), new LanguageSelectScreen(null, minecraft.options, minecraft.getLanguageManager())));
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("menu.options"), GuiUtils.getResourceLocation("windows", "textures/start/icons/options.png"), new OptionsScreen(null, minecraft.options)));
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.control"), GuiUtils.getResourceLocation("windows", "textures/start/icons/computer_gear.png"), new WindowBuilder().setSize(325, 240).setScreen(new ControlPanelScreen())));
            links.put("1", config);
            ArrayList<Action> title = new ArrayList<>();
            if (Minecraft.getInstance().level != null) {
                title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("gui.stats"), GuiUtils.getResourceLocation("windows", "textures/start/icons/stats.png"), new StatsScreen(null, Minecraft.getInstance().player.getStats())));
                title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("gui.advancements"), GuiUtils.getResourceLocation("windows", "textures/start/icons/advancements.png"), new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements(), null)));
                if(this.minecraft.hasSingleplayerServer() && !this.minecraft.getSingleplayerServer().isPublished())
                    title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("options.worldOptions.title"), GuiUtils.getResourceLocation("windows", "textures/start/icons/world_network.png"), new WorldOptionsScreen(null, minecraft.level)));
            } else {
                if(Minecraft.getInstance().allowsRealms()) title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("menu.online"), GuiUtils.getResourceLocation("windows", "textures/start/icons/realms.png"), new RealmsMainScreen(null)));
                if(Minecraft.getInstance().allowsMultiplayer()) title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("multiplayer.title"), GuiUtils.getResourceLocation("windows", "textures/start/icons/world_network.png"), new JoinMultiplayerScreen(null)));
                title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("title.singleplayer"), GuiUtils.getResourceLocation("windows", "textures/start/icons/world.png"), new SelectWorldScreen(null)));
            }
            links.put("2", title);
            ArrayList<Action> apps = new ArrayList<>();
            if (Windows.isModMenuInstalled() || Windows.isCatalogueInstalled()) {
                apps.add(new Action(Action.Type.OPEN_SCREEN, (Windows.isModMenuInstalled() ? ModMenuActions.getModText() : Windows.isCatalogueInstalled() ? Component.translatable("catalogue.gui.mod_list") : Component.empty()), GuiUtils.getResourceLocation("windows", "textures/start/icons/cmd.png"), ModMenuActions.getScreen()));
            }
            apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.paint"), GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/paint.png")).setScreen(new PaintScreen())));
            apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.calc"), GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/calc.png")).setResizable(false).setSize(206, 165).setScreen(new CalcScreen())));
            apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.explorer"), GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"), new WindowBuilder().setScreen(new ExplorerScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/folder.png"))));
            if (FabricLoader.getInstance().isModLoaded("rinku"))
                apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.browser"), GuiUtils.getResourceLocation("windows", "textures/browser/icon.png"), new WindowBuilder().setIcon(GuiUtils.getResourceLocation("windows", "textures/browser/icon.png")).setScreen(new BrowserScreen())));
            apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.wordpad"), GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"), new WindowBuilder().setScreen(new WordPad()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/wordpad.png"))));
            if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
                apps.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.start.debug"), GuiUtils.getResourceLocation("windows", "textures/start/icons/debug.png"), new DebugScreen()));
            }
            apps.addAll(ModManager.getActions(true));
            links.put("3", apps);
            if (Windows.config.getBoolean("enable_art_programms", false)) {
                ArrayList<Action> art = new ArrayList<>();
                art.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.audio_player"), GuiUtils.getResourceLocation("windows", "textures/start/icons/media_player.png"), new WindowBuilder().setScreen(new FakeAudioPlayerScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/media_player.png"))));
                links.put("4", art);
            }
        } else {
            ArrayList<Action> config = new ArrayList<>();
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("options.accessibility"), GuiUtils.getResourceLocation("windows", "textures/start/icons/accessibility.png"), new AccessibilityOptionsScreen(null, minecraft.options)));
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("options.language"), GuiUtils.getResourceLocation("windows", "textures/start/icons/language.png"), new LanguageSelectScreen(null, minecraft.options, minecraft.getLanguageManager())));
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("menu.options"), GuiUtils.getResourceLocation("windows", "textures/start/icons/options.png"), new OptionsScreen(null, minecraft.options)));
            config.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("minedows.control"), GuiUtils.getResourceLocation("windows", "textures/start/icons/computer_gear.png"), new WindowBuilder().setSize(325, 240).setScreen(new ControlPanelScreen())));
            links.put("0", config);
            ArrayList<Action> title = new ArrayList<>();
            if (Minecraft.getInstance().level != null) {
                title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("gui.stats"), GuiUtils.getResourceLocation("windows", "textures/start/icons/stats.png"), new StatsScreen(null, Minecraft.getInstance().player.getStats())));
                title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("gui.advancements"), GuiUtils.getResourceLocation("windows", "textures/start/icons/advancements.png"), new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements(), null)));
                if(this.minecraft.hasSingleplayerServer() && !this.minecraft.getSingleplayerServer().isPublished())
                    title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("options.worldOptions.title"), GuiUtils.getResourceLocation("windows", "textures/start/icons/world_network.png"), new WorldOptionsScreen(null, minecraft.level)));
            } else {
                if(Minecraft.getInstance().allowsRealms()) title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("menu.online"), GuiUtils.getResourceLocation("windows", "textures/start/icons/realms.png"), new RealmsMainScreen(null)));
                if(Minecraft.getInstance().allowsMultiplayer()) title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("multiplayer.title"), GuiUtils.getResourceLocation("windows", "textures/start/icons/world_network.png"), new JoinMultiplayerScreen(null)));
                title.add(new Action(Action.Type.OPEN_SCREEN, Component.translatable("title.singleplayer"), GuiUtils.getResourceLocation("windows", "textures/start/icons/world.png"), new SelectWorldScreen(null)));
            }
            links.put("1", title);
        }
        return links;
    }
    public void updateStartMenuSizes(HashMap<String, ArrayList<Action>> categories){
        startMenuWidth = startMenuHeight = 150;
        boolean isFirst = true;
        int yA = 8;
        int xA = 55;
        for(String category : categories.keySet()){
            ArrayList<Action> actions = categories.get(category);
            if(actions.isEmpty()) continue;
            if(isFirst) isFirst = false;
            else {
                yA +=8;
            }
            for(Action action : actions){
                yA += 22;
                xA = Math.max(55+font.width(action.title), xA);
            }
        }
        startMenuHeight = Math.max(150, yA);
        startMenuWidth = Math.max(150, xA);
    }
    int categoryes = 0;
    int appss = 0;
    public void updateStartMenuSizes(HashMap<String, ArrayList<Action>> categories, HashMap<String, ArrayList<Action>> apps){
        startMenuWidth = startMenuHeight = 150;
        boolean isFirst = true;
        int yA = 8;
        int yL = 8;
        int xA = 55;
        int xL = 55;
        for(String category : categories.keySet()){
            ArrayList<Action> actions = categories.get(category);
            if(actions.isEmpty()) continue;
            if(isFirst) isFirst = false;
            else {
                yA +=8;
            }
            for(Action action : actions){
                yA += 22;
                xA = Math.max(55+font.width(action.title), xA);
            }
        }
        for(String category : apps.keySet()){
            ArrayList<Action> actions = categories.get(category);
            if(actions.isEmpty()) continue;
            for(Action action : actions){
                yL += 14;
                xL = Math.max(26+font.width(action.title), xL);
            }
        }
        categoryes = xA;
        appss = xL;
        startMenuHeight = Math.max(150, Math.max(yA, yL));
        startMenuWidth = Math.max(150, xA+xL);
    }
    // -=-=-=-=-
    public int xWindowTask = 0;
    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        if(Windows.isDeveloperPreview() && !Windows.config.getBoolean("DISABLE_WARN_TEXT", false)){
            Component warn = Component.translatable("minedows.warn.development.build");
            List<FormattedCharSequence> warning = font.split(warn, width/2);
            int yG = height-11-taskbarSize-(font.lineHeight*2);
            for(FormattedCharSequence w : warning) yG -= (3 + font.lineHeight);
            String title = String.format("Minedows 2000 v%s", FabricLoader.getInstance().getModContainer("minedows").get().getMetadata().getVersion().getFriendlyString());
            String copy = "@Kel_Cleverov";
            guiGraphics.text(font, title, width-5- font.width(title), yG, -1);
            yG+=(3+font.lineHeight);
            for(FormattedCharSequence formattedCharSequence : warning) {
                guiGraphics.text(font, formattedCharSequence, width - 5 - font.width(formattedCharSequence), yG, -1);
                yG += (3 + font.lineHeight);
            }
            guiGraphics.text(font, copy, width-5- font.width(copy), yG, -1);
        }
        CursorType cursorType = null;
        // Window
        for(Renderable renderable : this.renderables) {
            renderable.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
        }
        //#if MC > 12110
        guiGraphics.extractDeferredElements(mouseX, mouseY, partialTick);
//        guiGraphics.deferredOutlines.clear();
        guiGraphics.deferredTooltip = null;
        //#endif
        for (Window window : windows) {
            if(window.visible) renderWindow(guiGraphics, window, mouseX, mouseY, partialTick);
        }
        int textY = height - taskbarSize + 4 + ((taskbarSize - 4 - font.lineHeight) / 2);
        if(!Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) textY-=1;
        // Panel
        int[] colors = WinColors.getWindowColors();
        int[] hcolors = WinColors.getHorizontalRuleColors();
        if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)){
            guiGraphics.fill(0, height - (taskbarSize), width, height, colors[2]);
            guiGraphics.fill(0, height - (taskbarSize), width, height - (taskbarSize-2), colors[0]);
            guiGraphics.fill(0, height - (taskbarSize-1), width, height - (taskbarSize-2), colors[1]);
        } else guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "taskbar"), width ,taskbarSize, 0, 0, 0, height-taskbarSize, width, taskbarSize, colors[2]);
        // -=-=-=- Left elements

        if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            if (2 < mouseX && mouseX < 2 + 8 + (taskbarSize - 4) + font.width(startComponent) && height - (taskbarSize - 3) < mouseY && mouseY < height - 1) {
                cursorType = CursorTypes.POINTING_HAND;
                WindowUtils.renderRevertPanel(guiGraphics, 2, height - (taskbarSize - 3), 2 + 8 + (taskbarSize - 4) + font.width(startComponent), height - 1);
            } else
                WindowUtils.renderPanel(guiGraphics, 2, height - (taskbarSize - 3), 2 + 8 + (taskbarSize - 4) + font.width(startComponent), height - 1);

            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "icon.png"), 7,  height-(taskbarSize-6), 0, 0, taskbarSize-10, taskbarSize-10, taskbarSize-10, taskbarSize-10);
            guiGraphics.text(font, startComponent, (taskbarSize-4) + 6, textY, WinColors.getTextColorWithMainColor(), false);
        } else {
            int startSize = 2 + 8 + (taskbarSize - 4) + font.width(startComponent) + 8;
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "start_button"), startSize ,taskbarSize, 0, 0, 0, height-taskbarSize, startSize, taskbarSize);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "icon.png"), 6,  height-(taskbarSize-4), 0, 0, taskbarSize-8, taskbarSize-8, taskbarSize-8, taskbarSize-8);
            guiGraphics.text(font, startComponent, (taskbarSize-4) + 6, textY, 0xFFFFFFFF, false);
        }

        if(startMenuShowed){
            HashMap<String, ArrayList<Action>> categories = getActionsMainMenu();
            if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
                updateStartMenuSizes(categories);
            } else {
                updateStartMenuSizes(categories, getAppsActionMainMenu());
            }
            int y = height - (taskbarSize-3) - startMenuHeight;
            if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)){
                WindowUtils.renderPanel(guiGraphics, 0, y, startMenuWidth, y+startMenuHeight);
                guiGraphics.fillGradient(3, y+3, 18, y-3+startMenuHeight, WinColors.getStartMenuGradient()[0], WinColors.getStartMenuGradient()[1]);
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/start/logo.png"), 3, y-111+startMenuHeight, 0, 0, 15, 108, 15, 108);
            } else {
                int wincolor = WinColors.getWindowColors()[0];
                y -= 64;
                guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "frame"), startMenuWidth, startMenuHeight+61, 0, 0, 0, y, startMenuWidth, startMenuHeight+61, wincolor);

                try {
                    guiGraphics.outline(4, y+6, 22, 22, WinColors.getTextColorWithMainColor());
                    PlayerFaceExtractor.extractRenderState(guiGraphics, DefaultPlayerSkin.get(Minecraft.getInstance().getGameProfile()).body().texturePath(), 5, y+7, 20, true, false, -1);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                guiGraphics.text(font, minecraft.getGameProfile().name(), 32, y+9+(20-font.lineHeight)/2, WinColors.getTextColorWithMainColor(), false);
                y+= 34;
                guiGraphics.fill(0, y, appss, y+startMenuHeight, 0xFFFFFFFF);
                guiGraphics.fill(appss, y, appss+categoryes, y+startMenuHeight, 0xFFccdef3);
                // -=-=-=-=-=-
                int yb = height - (taskbarSize) - 21;
                int xb = startMenuWidth-22;
                boolean bl = xb < mouseX && mouseX < xb+14 && yb < mouseY && mouseY < yb+14;
                guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), 14, 14, 0, 0, xb, yb, 14, 14, bl ? SELFISH : GROUPIE);
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/start/icons/menu/shutdown.png"), xb+1, yb+1, 0, 0, 12, 12, 12, 12);
                if(bl) guiGraphics.setTooltipForNextFrame(Component.translatable("minedows.start.stop"), mouseX, mouseY);
                xb -= 18;
                bl = xb < mouseX && mouseX < xb+14 && yb < mouseY && mouseY < yb+14;
                if (Minecraft.getInstance().level != null) {
                    guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), 14, 14, 0, 0, xb, yb, 14, 14, bl ? CONVICT : SEABIRD);
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/start/icons/menu/logoff.png"), xb+1, yb+1, 0, 0, 12, 12, 12, 12);
                    if(bl) guiGraphics.setTooltipForNextFrame(Component.translatable("minedows.start.disconnect"), mouseX, mouseY);
                    xb -= 18;
                    bl = xb < mouseX && mouseX < xb+14 && yb < mouseY && mouseY < yb+14;
                    guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), 14, 14, 0, 0, xb, yb, 14, 14, bl ? CPM_GREEN : SEADRIVE);
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/start/icons/menu/login.png"), xb+1, yb+1, 0, 0, 12, 12, 12, 12);
                    if(bl) guiGraphics.setTooltipForNextFrame(Component.translatable("minedows.start.resume"), mouseX, mouseY);
                }
            }
            boolean isFirst = true;
            int yA = y+startMenuHeight-3;
            int yAp = y+startMenuHeight-3;

            if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
                for (String category : categories.keySet()) {
                    ArrayList<Action> actions = categories.get(category);
                    if (actions.isEmpty()) continue;
                    if (isFirst) isFirst = false;
                    else {
                        yA -= 5;
                        guiGraphics.fill(20, yA, startMenuWidth - 4, yA + 2, hcolors[0]);
                        guiGraphics.fill(20, yA, startMenuWidth - 4, yA + 1, hcolors[1]);
                        yA -= 3;
                    }
                    for (Action action : actions) {
                        yA -= 22;
                        boolean focused = 20 < mouseX && mouseX < startMenuWidth - 4 && yA < mouseY && mouseY < yA + 20;
                        if (focused) cursorType = CursorTypes.POINTING_HAND;
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, action.icon, 23, yA, 0, 0, 20, 20, 20, 20, -1);
                        guiGraphics.text(font, Component.empty().append(action.title).withStyle(Style.EMPTY.withUnderlined(focused)), 48, yA + (10 - (font.lineHeight / 2)), WinColors.getTextColorWithMainColor(), false);
                    }
                }
            } else {
                HashMap<String, ArrayList<Action>> apps = getAppsActionMainMenu();
                for (String category : apps.keySet()) {
                    ArrayList<Action> actions = apps.get(category);
                    if (actions.isEmpty()) continue;
                    for (Action action : actions) {
                        yAp -= 14;
                        boolean focused = 3 < mouseX && mouseX < 3 + appss - 4 && yAp < mouseY && mouseY < yAp + 12;
                        if (focused) cursorType = CursorTypes.POINTING_HAND;
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, action.icon, 3, yAp, 0, 0, 12, 12, 12, 12, -1);
                        guiGraphics.text(font, Component.empty().append(action.title).withStyle(Style.EMPTY.withUnderlined(focused)), 20, yAp + (6 - (font.lineHeight / 2)), ControlPanelScreen.nothingStyle.getTextColor(true), false);
                    }
                }
                for (String category : categories.keySet()) {
                    ArrayList<Action> actions = categories.get(category);
                    if (actions.isEmpty()) continue;
                    if (isFirst) isFirst = false;
                    else {
                        yA -= 5;
                        guiGraphics.fill(5+appss, yA, startMenuWidth - 4, yA + 2, 0x1E1E1E1E);
                        guiGraphics.fill(5+appss, yA, startMenuWidth - 4, yA + 1, 0x1E1E1E1E);
                        yA -= 3;
                    }
                    for (Action action : actions) {
                        yA -= 22;
                        boolean focused = (5+appss) < mouseX && mouseX < startMenuWidth - 4 && yA < mouseY && mouseY < yA + 20;
                        if (focused) cursorType = CursorTypes.POINTING_HAND;
                        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, action.icon, 8+appss, yA, 0, 0, 20, 20, 20, 20, -1);
                        guiGraphics.text(font, Component.empty().append(action.title).withStyle(Style.EMPTY.withUnderlined(focused)), 32+appss, yA + (10 - (font.lineHeight / 2)), ControlPanelScreen.nothingStyle.getTextColor(true), false);
                    }
                }
            }
        }

        int x = 2 + 8 + (taskbarSize-4) + font.width(startComponent) + 4;
        int y = height - taskbarSize + 5;

        if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            guiGraphics.fill(x, y, x + 2, height - 3, hcolors[0]);
            guiGraphics.fill(x, y, x + 1, height - 3, hcolors[1]);
            x += 4;
            guiGraphics.fill(x, y, x + 2, height - 3, hcolors[0]);
            guiGraphics.fill(x, y, x + 1, height - 3, hcolors[1]);
            x += 6;
        } else x+=10;
        xWindowTask = x;
        verticalConfigureScrolWidget.setWidth(width-(taskbarSize*getTaskbarActions().size())-xWindowTask-4-((2 + 8 + font.width(AlinLib.localization.getParsedText("{time}")))));
        verticalConfigureScrolWidget.setPosition(xWindowTask, height);
        int xW = xWindows;
        guiGraphics.enableScissor(xWindowTask, height-startMenuHeight, xWindowTask+verticalConfigureScrolWidget.getWidth(), height);
        int buttonY = height-taskbarSize+3;
        int buttonW = taskbarSize - 4;

        if(!Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            buttonY = height-taskbarSize+2;
        }
        for(Window window : taskbarWindow) {
            Component title = window.screen.getTitle().equals(Component.empty()) ? Component.literal(String.format("%s.exe", window.screen.getClass().getSimpleName())) : window.screen.getTitle();
            String text = title.getString();
            if (text.length() > 24) title = Component.literal(text.substring(0, 24) + "...");
            int xAdditional = window.icon == null ? 0 : 15;
            boolean focused = (xW < mouseX && mouseX < (xW + 2 + 8 + xAdditional + font.width(title)) && height - taskbarSize + 3 < mouseY && mouseY < height - 1);

            if (Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
                if (focused || window.active) {
                    if (focused) cursorType = CursorTypes.POINTING_HAND;
                    WindowUtils.renderRevertPanel(guiGraphics, xW, buttonY, xW + 2 + 8 + xAdditional + font.width(title), buttonY + buttonW);
                } else
                    WindowUtils.renderPanel(guiGraphics, xW, buttonY, xW + 2 + 8 + xAdditional + font.width(title), buttonY + buttonW);
            } else {
                int bw = 2 + 8 + xAdditional + font.width(title);
                guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), bw, buttonW, 0, 0, xW, buttonY, bw, buttonW, (focused || window.active) ? WinColors.getWindowColors()[1] : WinColors.getWindowColors()[0]);
            }
            if(window.icon != null){
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, window.icon, xW+5, textY, 0, 0, 10, 10, 10, 10, -1);
                xW+=15;
            }
            guiGraphics.text(font, title, xW+5, textY, WinColors.getTextColorWithMainColor(), false);
            xW+= (2 + 8 + font.width(title) + 2);
        }
        guiGraphics.disableScissor();
        int xA = xWindowTask+verticalConfigureScrolWidget.getWidth()+5+(taskbarSize*Math.max(0, getTaskbarActions().size()-1));
        int xAAAAA = xA - (taskbarSize*Math.max(0, getTaskbarActions().size()-1));
        if(!Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "taskbar_waaa"), width-xAAAAA+6 ,taskbarSize, 0, 0, xAAAAA-6, height-taskbarSize, width-xAAAAA+6, taskbarSize, colors[0]);
        }
        for(Action action : getTaskbarActions()){
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, action.icon, xA, height-taskbarSize+4, 0 ,0, 14, 14, 14, 14, -1);
            if(xA < mouseX && mouseX < xA+14 && height-taskbarSize+4 < mouseY && mouseY < height-taskbarSize+18)
                guiGraphics.setTooltipForNextFrame(action.title, mouseX, mouseY);
            xA-=taskbarSize;
        }
//        float sound = Minecraft.getInstance().options.getFinalSoundSourceVolume(SoundSource.MASTER);
//        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WinColors.getLightIcon(String.format("textures/start/volume_%s",
//                sound == 0 ? "muted" : sound <= 0.1 ? "low" : sound <= 0.8 ? "ok" : "max")), xWindowTask+verticalConfigureScrolWidget.getWidth()+1, height-taskbarSize+4, 0 ,0, 14, 14, 14, 14);
        // -=-=-=- Right Elements
        String time = AlinLib.localization.getParsedText("{time}");
        if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            guiGraphics.fill(width - 2, height - (taskbarSize - 3), width - (2 + 9 + font.width(time)), height - 1, colors[3]);
            guiGraphics.fill(width - 2, height - (taskbarSize - 4), width - (1 + 9 + font.width(time)), height - 1, colors[0]);
            guiGraphics.fill(width - 3, height - (taskbarSize - 4), width - (1 + 9 + font.width(time)), height - 2, colors[2]);
        }
        guiGraphics.text(font, time, width - 6 - font.width(time), textY+1, WinColors.getTextColorWithMainColor(), false);
        if(cursorType != null) guiGraphics.requestCursor(cursorType);

        if(Windows.isStoppedShitGame){
            guiGraphics.fill(0, 0, width, height, 0x7F000000);
        }
    }

    static int buttonSize = 10;
    static int buttonY = 5;
    public static Window currentRenderedWindow;
    public static void renderWindow(GuiGraphicsExtractor guiGraphics, Window window, int mouseX, int mouseY, float tick) {
        int x = (int) window.x;
        int y = (int) window.y;
        int width = (int) window.width;
        int height = (int) window.height;
        int mouseXforScreen = mouseX-(x+3);
        int mouseYforScreen = mouseY-(y+19);
        if(!window.active) mouseXforScreen = mouseYforScreen = -20;
        currentRenderedWindow = window;
        // TODO: Добавить проверку классической темы
        int buttonsSizes = 0;
        if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            buttonSize = 10;
            buttonY = 5;
            WindowUtils.renderPanel(guiGraphics, x, y, x + width, y + height);
            if (window.isResizable() && !window.maximize) {
                guiGraphics.fill(x + width - 4, y + height - 4, x + width - 3, y + height - 3, 0xFF1e1e1e);
                guiGraphics.fill(x + width - 4, y + height - 6, x + width - 3, y + height - 5, 0xFF1e1e1e);
                guiGraphics.fill(x + width - 4, y + height - 8, x + width - 3, y + height - 7, 0xFF1e1e1e);

                guiGraphics.fill(x + width - 5, y + height - 5, x + width - 4, y + height - 4, 0xFF1e1e1e);
                guiGraphics.fill(x + width - 5, y + height - 7, x + width - 4, y + height - 6, 0xFF1e1e1e);


                guiGraphics.fill(x + width - 6, y + height - 4, x + width - 5, y + height - 3, 0xFF1e1e1e);
                guiGraphics.fill(x + width - 6, y + height - 6, x + width - 5, y + height - 5, 0xFF1e1e1e);


                guiGraphics.fill(x + width - 7, y + height - 5, x + width - 6, y + height - 4, 0xFF1e1e1e);

                guiGraphics.fill(x + width - 8, y + height - 4, x + width - 7, y + height - 3, 0xFF1e1e1e);
            }
            //
            int[] colors = WinColors.getTitleGradientColors();
            if (!window.active) colors = new int[]{getGrayColor(colors[0]), getGrayColor(colors[1])};
            for (int i = 0; i < width - 6; i++) {
                guiGraphics.fill(x + 3 + i, y + 3, x + 4 + i, y + 17, interpolate(colors[0], colors[1], (float) i / (width - 6)));
            }
            int xb = x + width - 5 - buttonSize;

            if (window.getButtons() < 2) {
                WindowUtils.renderPanel(guiGraphics, xb, y + buttonY, xb + buttonSize, y + buttonY + buttonSize);
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WinColors.getLightIcon("textures/window/close"), xb, y + 5, 0, 0, buttonSize, buttonSize, buttonSize, buttonSize);
                if (xb < mouseX && mouseX < xb + buttonSize && y + buttonY < mouseY && mouseY < y + buttonY + buttonSize)
                    guiGraphics.fill(xb, y + buttonY, xb + buttonSize, y + buttonY + buttonSize, BLACK_ALPHA);
                buttonsSizes += buttonSize + 2;
                xb -= (2 + buttonSize);
                if (window.getButtons() == 0 && window.isResizable()) {
                    WindowUtils.renderPanel(guiGraphics, xb, y + buttonY, xb + buttonSize, y + buttonY + buttonSize);
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WinColors.getLightIcon(window.maximize ? "textures/window/window" : "textures/window/maximaze"), xb, y + 5, 0, 0, buttonSize, buttonSize, buttonSize, buttonSize);
                    if (xb < mouseX && mouseX < xb + buttonSize && y + buttonY < mouseY && mouseY < y + buttonY + buttonSize)
                        guiGraphics.fill(xb, y + buttonY, xb + buttonSize, y + buttonY + buttonSize, BLACK_ALPHA);
                    xb -= buttonSize;
                    buttonsSizes += buttonSize + 2;
                    WindowUtils.renderPanel(guiGraphics, xb, y + buttonY, xb + buttonSize, y + buttonY + buttonSize);
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WinColors.getLightIcon("textures/window/mini"), xb, y + 5, 0, 0, buttonSize, buttonSize, buttonSize, buttonSize);
                    if (xb < mouseX && mouseX < xb + buttonSize && y + buttonY < mouseY && mouseY < y + buttonY + buttonSize)
                        guiGraphics.fill(xb, y + buttonY, xb + buttonSize, y + buttonY + buttonSize, BLACK_ALPHA);
                    buttonsSizes += buttonSize + 2;
                }
            }
        } else {
            buttonSize = 12;
            buttonY = 4;
            int xb = x + width - 5 - buttonSize;
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "frame"), width, height, 0, 0, x+1, y+1, width, height, 0x2E000000);
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "frame"), width, height, 0, 0, x+2, y+2, width, height, 0x1E000000);
            int wincolor = WinColors.getWindowColors()[0];
            double p = window.active ? 1 : 1.275;
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "frame"), width, height, 0, 0, x, y, width, height, Math.min(ARGB.color(ARGB.alpha(wincolor), (int) (Math.min(ARGB.red(wincolor)*p, 255)), (int) (Math.min(ARGB.green(wincolor)*p, 255)), (int) (Math.min(ARGB.blue(wincolor)*p, 255))), 0xFFFFFFFF));
            if (window.getButtons() < 2) {
                boolean b1 = xb < mouseX && mouseX < xb + buttonSize && y + buttonY < mouseY && mouseY < y + buttonY + buttonSize;
                guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), buttonSize, buttonSize, 0, 0, xb, y + buttonY, buttonSize, buttonSize, b1 ? SELFISH : GROUPIE);
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/window/close_l.png"), xb, y + buttonY, 0, 0, buttonSize, buttonSize, buttonSize, buttonSize);
                buttonsSizes += buttonSize + 2;
                xb -= (2 + buttonSize);
                if (window.getButtons() == 0 && window.isResizable()) {
                    boolean b2 = xb < mouseX && mouseX < xb + buttonSize && y + buttonY < mouseY && mouseY < y + buttonY + buttonSize;
                    guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), buttonSize, buttonSize, 0, 0, xb, y + buttonY, buttonSize, buttonSize, Math.min(WinColors.getWindowColors()[2] + (b2 ? 0x001E1E1E : 0), 0xFFFFFFFF));
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WinColors.getLightIcon(window.maximize ? "textures/window/window" : "textures/window/maximaze"), xb, y + buttonY, 0, 0, buttonSize, buttonSize, buttonSize, buttonSize);
                    xb -= (2 + buttonSize);
                    buttonsSizes += buttonSize + 2;

                    boolean b3 = xb < mouseX && mouseX < xb + buttonSize && y + buttonY < mouseY && mouseY < y + buttonY + buttonSize;
                    guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), buttonSize, buttonSize, 0, 0, xb, y + buttonY, buttonSize, buttonSize, Math.min(WinColors.getWindowColors()[2] + (b3 ? 0x001E1E1E : 0), 0xFFFFFFFF));
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, WinColors.getLightIcon("textures/window/mini"), xb, y + buttonY, 0, 0, buttonSize, buttonSize, buttonSize, buttonSize);
                    buttonsSizes += buttonSize + 2;
                }
            }
        }
        //
        int xTitle = 0;
        if(window.icon != null){
            xTitle+=15;
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, window.icon, x+6, y+5, 0, 0, 10, 10, 10, 10);
        }
        int maxTitleWidth = width - xTitle - buttonsSizes-10;
        String title = window.screen.getTitle().getString();
        if(title.isEmpty()) title = window.screen.getClass().getSimpleName()+".exe";
        if(Minecraft.getInstance().font.width(title) > maxTitleWidth){
            title = Minecraft.getInstance().font.substrByWidth(Component.literal(title), maxTitleWidth - (Minecraft.getInstance().font.width("..."))).getString()+"...";
        }
        guiGraphics.text(Minecraft.getInstance().font, title, x +xTitle+ 6, y + 6, 0xFFFFFFFF, false);
        guiGraphics.pose().pushMatrix();
        guiGraphics.enableScissor(x+3, y+(buttonY*2+buttonSize), x+width-3, y+height-3);
        guiGraphics.pose().translate(x+3, y+19);
//        window.screen.renderWithTooltip(guiGraphics, mouseXforScreen, mouseYforScreen, tick);
        guiGraphics.nextStratum();
        window.screen.extractBackground(guiGraphics, mouseXforScreen, mouseYforScreen, tick);
        guiGraphics.nextStratum();
        window.screen.extractRenderState(guiGraphics, mouseXforScreen, mouseYforScreen, tick);
        //#if MC >= 12110
//        if (!guiGraphics.deferredOutlines.isEmpty()) {
//            guiGraphics.nextStratum();
//
//            for(GuiGraphicsExtractor.OutlineBox outlineBox : guiGraphics.deferredOutlines) {
//                outlineBox.render(guiGraphics);
//            }
//
//            guiGraphics.deferredOutlines.clear();
//        }
        //#endif
        guiGraphics.disableScissor();
        //#if MC < 12110
        //$$guiGraphics.renderDeferredTooltip();
        //#else
        if (guiGraphics.deferredTooltip != null) {
            guiGraphics.nextStratum();
            guiGraphics.deferredTooltip.run();
            guiGraphics.deferredTooltip = null;
        }
        guiGraphics.extractDeferredElements(mouseXforScreen, mouseYforScreen, tick);
        //#endif
        guiGraphics.pose().translate(-x-3, -y-19);
        guiGraphics.pose().popMatrix();
//        guiGraphics.drawString(Minecraft.getInstance().font, String.format("moved = %s", window.isDragging), x, y-12, -1);
        if((x+width-14 < mouseX && mouseX < x+width+6
        && y+height-14 < mouseY && mouseY < y+height+6 && window.isResizable() && !window.maximize) || window.isResized) Cursor.setDragging(guiGraphics);
        else Cursor.reset(guiGraphics);
        currentRenderedWindow = null;
    }

    public static int getGrayColor(int color){
        int r = ARGB.red(color);
        int g = ARGB.green(color);
        int b = ARGB.blue(color);
        int a = (r+g+b) / 3;
        return ARGB.color(ARGB.alpha(color), a, a, a);
    }

    @Override
    public void mouseMoved(double d, double e) {
        for(Window window : DesktopScreen.windows){
            if(window.isDragging || window.isResized) break;
            if(window.active && window.visible) {
                window.screen.mouseMoved(d-(window.x+3), e-(window.y+19));
            }
        }
        super.mouseMoved(d, e);
    }

    @Override
    //#if MC < 12110
    //$$public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    //#else
    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double dragX, double dragY) {
        double mouseX = mouseButtonEvent.x();
        double mouseY = mouseButtonEvent.y();
        int button = mouseButtonEvent.button();
    //#endif
        if(!windows.isEmpty()){
            Window window = windows.getLast();
            if(window.isScreenDragging){
                int x = (int) window.x;
                int y = (int) window.y;
                window.screen.mouseDragged(
                        //#if MC < 12110
                        //$$mouseX-(x+3), mouseY-(y+19), button
                        //#else
                        new MouseButtonEvent(mouseX-(x+3), mouseY-(y+(buttonY*2+buttonSize)), mouseButtonEvent.buttonInfo())
                        //#endif
                        , dragX, dragY);
                return true;
            } else if(window.isDragging) {
                window.setPosition(window.x + dragX, window.y + dragY);
                return true;
            } else if(window.isResized){
                window.setSize(window.width+dragX, window.height+dragY);
                window.screen.resize((int) window.width - 6, (int) window.height - 22);
                return true;
            }
        }
        for(int i = windows.size()-1; i>=0; i--){
            Window window = windows.get(i);
            if(!window.active || !window.visible) continue;
            if(window.x < mouseX && mouseX < window.x+window.width && window.y < mouseY && mouseY < window.y+window.height && !window.isDragging && !window.isResized){
                boolean ret;
                if(mouseY < window.y+(buttonY*2+buttonSize) && !window.maximize){
                    window.setDragging(true);
                    window.setPosition(window.x+dragX, window.y+dragY);
                    ret = true;
                } else if(window.isResizable() && !window.maximize
                        && window.x+window.width-14 < mouseX && mouseX < window.x + window.width+6
                && window.y+window.height-14 < mouseY && mouseY < window.y + window.height+6){
                    window.setResized(true);
                    window.setSize(window.width+dragX, window.height+dragY);
                    window.screen.resize((int) window.width - 6, (int) window.height - 3 - (buttonY*2+buttonSize));
                    ret = true;
                } else {
                    window.setScreenDragging(true);
                    int x = (int) window.x;
                    int y = (int) window.y;
//                    AlinLib.LOG.log("drag %s | x:%s  y: %s dx: %s dy: %s", window.screen.getTitle().getString(), mouseX, mouseY, dragX, dragY);
                    ret = window.screen.mouseDragged(
                            //#if MC < 12110
                            //$$mouseX-(x+3), mouseY-(y+19), button
                            //#else
                            new MouseButtonEvent(mouseX-(x+3), mouseY-(y+(buttonY*2+buttonSize)), mouseButtonEvent.buttonInfo())
                            //#endif
                            , dragX, dragY);
                }
                windows.getLast().active = false;
                window.active = true;
                windows.remove(i);
                windows.addLast(window);
                return ret;
            }
        }
        //#if MC < 12110
        //$$return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        //#else
        return super.mouseDragged(mouseButtonEvent, dragX, dragY);
        //#endif

    }
    @Override
    public void onFilesDrop(List<Path> list) {
        for(Window window : DesktopScreen.windows){
            if(window.active && window.visible) {
                window.screen.onFilesDrop(list);
            }
        }
    }

    @Override

    //#if MC < 12110
    //$$public boolean keyPressed(int i, int j, int k) {
    //#else
    public boolean keyPressed(KeyEvent keyEvent) {
        int i = keyEvent.key();
        int j = keyEvent.keycode();
        int k = keyEvent.modifiers();
        //#endif
        if(minecraft.hasControlDown()){
            if(i == InputConstants.KEY_R)
                addWindow(new WindowBuilder().setScreen(new RunScreen()).setIcon(GuiUtils.getResourceLocation("windows", "textures/start/icons/run.png")).setPosition(0, height-taskbarSize-130).setSize(300, 130).setResizable(false).setButtons(1).build());
        }
        if(windows.isEmpty()) return super.keyPressed(
                //#if MC < 12110
                //$$i, j, k
                //#else
                keyEvent
                //#endif
        );
        else for(Window window : DesktopScreen.windows){
            if(window.active && window.visible) {
                if(i == InputConstants.KEY_P &&
                        //#if MC >= 12110
                        keyEvent.
                        //#endif
                        hasControlDown()){
                  window.changePin();
                  String title = window.screen.getTitle().getString();
                  if(title.isEmpty()) title = window.screen.getClass().getSimpleName()+".exe";
                  new ToastBuilder().setTitle(Component.literal(title)).setMessage(Component.translatable(String.format("minedows.window.%s", window.pinned ? "pinned" : "unpinned"))).setStyle(Windows.minedowsStyle).buildAndShow();
                } else if(window.y < 0 && i == InputConstants.KEY_TAB) {
                    window.setPosition(0, 0);
                    return true;
                } else return window.screen.keyPressed(
                        //#if MC < 12110
                        //$$i, j, k
                        //#else
                        keyEvent
                        //#endif
                );
            }
        }
        return super.keyPressed(
                //#if MC < 12110
                //$$i, j, k
                //#else
                keyEvent
                //#endif
        );
    }


    @Override

    //#if MC < 12110
    //$$public boolean keyReleased(int i, int j, int k) {
    //#else
    public boolean keyReleased(KeyEvent keyEvent) {
        //#endif
        if(windows.isEmpty()) return super.keyReleased(
                //#if MC < 12110
                //$$i, j, k
                //#else
                keyEvent
                //#endif
                );
        else for(Window window : DesktopScreen.windows){
            if(window.active && window.visible) {
                return window.screen.keyReleased(
                        //#if MC < 12110
                        //$$i, j, k
                        //#else
                        keyEvent
                        //#endif
                );
            }
        }
        return super.keyReleased(
                //#if MC < 12110
                //$$i, j, k
                //#else
                keyEvent
                //#endif
        );
    }


    @Override
    //#if MC < 12110
    //$$public boolean charTyped(char c, int i) {
    //#else
    public boolean charTyped(CharacterEvent characterEvent) {
        //#endif
        if(windows.isEmpty()) return super.charTyped(
                //#if MC < 12110
                //$$c, i
                //#else
                characterEvent
                //#endif
        );
        else for(Window window : DesktopScreen.windows){
            if(window.active && window.visible) {
                return window.screen.charTyped(
                        //#if MC < 12110
                        //$$c, i
                        //#else
                        characterEvent
                        //#endif
                );
            }
        }
        return super.charTyped(
                //#if MC < 12110
                //$$c, i
                //#else
                characterEvent
                //#endif
        );
    }

    @Override
    public boolean isMouseOver(double d, double e) {
        boolean ret = false;
        for(int i = windows.size()-1; i>=0; i--){
            Window window = windows.get(i);
            if(window.x < d && d < window.x+window.width && window.y < e && e < window.y+window.height && window.visible){
                int x = (int) window.x;
                int y = (int) window.y;
                ret = window.screen.isMouseOver(d-(x+3), e-(y+19));
                if(ret) break;
            }
        }
        return ret || super.isMouseOver(d, e);
    }

    @Override
    //#if MC < 12110
    //$$public boolean mouseReleased(double d, double e, int j) {
    //#else
    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        double d = mouseButtonEvent.x();
        double e = mouseButtonEvent.y();
        int j = mouseButtonEvent.button();
        //#endif
        for(int i = windows.size()-1; i>=0; i--){
            Window window = windows.get(i);
            if (j == InputConstants.MOUSE_BUTTON_LEFT) {
                if(window.isDragging) window.setDragging(false);
                else if(window.isResized) window.setResized(false);
                else if(window.isScreenDragging) window.setScreenDragging(false);
            } else if(window.isDragging || window.isResized || window.isScreenDragging) break;
            if(window.x < d && d < window.x+window.width && window.y < e && e < window.y+window.height && window.visible && window.active){
                int x = (int) window.x;
                int y = (int) window.y;
                window.screen.mouseReleased(
                        //#if MC < 12110
                        //$$d-(x+3), e-(y+19), j
                        //#else
                        new MouseButtonEvent(d-(x+3), e-(y+19), mouseButtonEvent.buttonInfo())
                        //#endif
                        );
            }
        }
        //#if MC < 12110
        //$$return super.mouseReleased(d, e, j);
        //#else
        return super.mouseReleased(mouseButtonEvent);
        //#endif
    }

    @Override
    public boolean mouseScrolled(double d, double e, double f, double g) {
        if(height-taskbarSize < e && e < height){
            boolean v =  verticalConfigureScrolWidget.mouseScrolled(d, e, f, g);
            AlinLib.LOG.log("v: %s | x: %s", v, xWindows);
            return v;
        } else {
            for (int i = windows.size() - 1; i >= 0; i--) {
                Window window = windows.get(i);
                if(window.isDragging || window.isResized || window.isScreenDragging) continue;
                if (window.x < d && d < window.x + window.width && window.y < e && e < window.y + window.height && window.visible) {
                    int x = (int) window.x;
                    int y = (int) window.y;
//                AlinLib.LOG.log("click %s | x:%s  y: %s", window.screen.getTitle().getString(), d, e);
                    return window.screen.mouseScrolled(d - (x + 3), e - (y + 19), f, g);
                }
            }
        }
        return super.mouseScrolled(d, e, f, g);
    }

    @Override
    public boolean mouseClicked(
                                //#if MC < 12110
                                //$$double d, double e, int j
                                //#else
                                MouseButtonEvent mouseButtonEvent, boolean b
                                //#endif
    ) {
        //#if MC >= 12110
        double d = mouseButtonEvent.x();
        double e = mouseButtonEvent.y();
        int j = mouseButtonEvent.button();
        //#endif
        int xStartB = 2;
        int yStartB = height-(taskbarSize-3);
        int wStartB = 8 + (taskbarSize-4) + font.width(startComponent);
        int hStartB = taskbarSize-4;

        if(!Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
            xStartB = 0;
            yStartB = height-taskbarSize;
            wStartB = wStartB+2+8;
            hStartB = taskbarSize;
        }

        if(xStartB < d && d < xStartB+wStartB && yStartB < e && e < yStartB+hStartB && j == InputConstants.MOUSE_BUTTON_LEFT){
            if(Windows.config.getString("WALLPAPER.FILE", "").equals("fluffy_forever") && Windows.config.getNumber("WALLPAPER.TYPE", 3).intValue() == 3)
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CAT_AMBIENT_BABY.value(), 1f, 1f));
            this.startMenuShowed = !startMenuShowed;
            if(!windows.isEmpty()) windows.getLast().active = false;
            SoundUtils.click();
            return false;
        } else if(xWindowTask < d && d < xWindowTask+verticalConfigureScrolWidget.getWidth() && height-taskbarSize < e && e < height){
            int xW = xWindows;
            for(Window window : taskbarWindow){
                Component title = window.screen.getTitle().equals(Component.empty()) ? Component.literal(String.format("%s.exe", window.screen.getClass().getSimpleName())) : window.screen.getTitle();
                int xAdditional = window.icon == null ? 0 : 15;
                if((xW < d && d < (xW+2 + xAdditional + 8 + font.width(title)) && height-taskbarSize+3 < e && e < height-1)){
                    if(window.active) {
                        window.visible = !window.visible;
                        if(!window.visible) {
                            windows.removeIf(window1 -> window1.uuid == window.uuid);
                            windows.addFirst(window);
                        }
                    } else {
                        for(Window window1 : windows) {
                            window1.active = false;
                        }
                        window.visible = true;

                        windows.removeIf(window1 -> window1.uuid == window.uuid);
                        windows.addLast(window);
                    }
                    SoundUtils.click();
                    window.active = !window.active;
                    if(windows.getLast().visible) windows.getLast().active = true;
                    return true;
                }
                xW+= (2 + 8 + xAdditional + font.width(title) + 2);
            }
        } else {
            int xA = xWindowTask+verticalConfigureScrolWidget.getWidth()+5+(taskbarSize*Math.max(0, getTaskbarActions().size()-1));
            for(Action action : getTaskbarActions()){
                if(xA < d && d < xA+14 && height-taskbarSize+4 < e && e < height-taskbarSize+18) {
                    SoundUtils.click();
                    Windows.executeAction(action);
                    return true;
                }
                xA-=taskbarSize;
            }
        }
        int ex = Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false) ? 0 : 30;
        int yS = height - (taskbarSize-3) - startMenuHeight - ex;
        if(startMenuShowed && 0 < d && d < startMenuWidth && yS < e && e < yS+startMenuHeight+ex){
            HashMap<String, ArrayList<Action>> categories = getActionsMainMenu();
            HashMap<String, ArrayList<Action>> apps = getAppsActionMainMenu();
            if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
                updateStartMenuSizes(categories);
            } else {
                updateStartMenuSizes(categories, apps);
            }
            int y = height - (taskbarSize-3) - startMenuHeight;

            if(Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false)) {
                int x = 20;
                boolean isFirst = true;
                int yA = y + startMenuHeight - 3;
                for (String category : categories.keySet()) {
                    ArrayList<Action> actions = categories.get(category);
                    if (actions.isEmpty()) continue;
                    if (isFirst) isFirst = false;
                    else {
                        yA -= 8;
                    }
                    for (Action action : actions) {
                        yA -= 22;
                        if (x < d && d < startMenuWidth - 4 && yA < e && e < yA + 20) {
                            SoundUtils.click();
                            startMenuShowed = false;
                            Windows.executeAction(action);
                            return true;
                        }
                    }
                }
            } else {
                int xa = 3;
                int x =(5+appss);
                boolean isFirst = true;
                int yA = y + startMenuHeight - 33;
                int yAp = y + startMenuHeight - 33;
                for (String category : apps.keySet()) {
                    ArrayList<Action> actions = apps.get(category);
                    if (actions.isEmpty()) continue;
                    for (Action action : actions) {
                        yAp -= 14;
                        if (xa < d && d < xa+appss - 4 && yAp < e && e < yAp + 12) {
                            SoundUtils.click();
                            startMenuShowed = false;
                            Windows.executeAction(action);
                            return true;
                        }
                    }
                }
                for (String category : categories.keySet()) {
                    ArrayList<Action> actions = categories.get(category);
                    if (actions.isEmpty()) continue;
                    if (isFirst) isFirst = false;
                    else {
                        yA -= 8;
                    }
                    for (Action action : actions) {
                        yA -= 22;
                        if (x < d && d < x+categoryes - 4 && yA < e && e < yA + 20) {
                            SoundUtils.click();
                            startMenuShowed = false;
                            Windows.executeAction(action);
                            return true;
                        }
                    }
                }
                int yb = height - (taskbarSize) - 21;
                int xb = startMenuWidth-22;
                boolean bl = xb < d && d < xb+14 && yb < e && e < yb+14;
                if(bl) {
                    SoundUtils.click();
                    startMenuShowed = false;
                    Minecraft.getInstance().stop();
                    return true;
                }
                xb -= 18;
                bl = xb < d && d < xb+14 && yb < e && e < yb+14;
                if (Minecraft.getInstance().level != null) {
                    if(bl) {
                        SoundUtils.click();
                        startMenuShowed = false;
                        Minecraft.getInstance().getReportingContext().draftReportHandled(Minecraft.getInstance(), Minecraft.getInstance().gui.screen(), () -> Minecraft.getInstance().disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
                        return true;
                    }
                    xb -= 18;
                    bl = xb < d && d < xb+14 && yb < e && e < yb+14;
                    if(bl) {
                        SoundUtils.click();
                        startMenuShowed = false;
                        Minecraft.getInstance().gui.setScreen(null);
                        return true;
                    }
                }
            }
        } else startMenuShowed = false;
        for(int i = windows.size()-1; i>=0; i--){
            Window window = windows.get(i);
            if(window.x < d && d < window.x+window.width && window.y < e && e < window.y+window.height && window.visible){
                int x = (int) window.x;
                int y = (int) window.y;
                int width = (int) window.width;
                windows.getLast().active = false;
                window.active = true;
                if(window.getButtons() < 2 && j == InputConstants.MOUSE_BUTTON_LEFT){
                    int xb = x+width-5-buttonSize;
                    if(xb < d && d < xb+buttonSize && y+buttonY < e && e < y+5+buttonSize) {
                        removeWindow(window);
                        if(!windows.isEmpty() && windows.getLast().visible) windows.getLast().active = true;
                        SoundUtils.click();
                        return true;
                    }
                    xb -= (2+buttonSize);
                    if(window.getButtons() == 0 && window.isResizable()){
                        if(xb < d && d < xb+buttonSize && y+buttonY < e && e < y+5+buttonSize) {
                            window.changeMax(this.width, this.height-taskbarSize);
                            window.screen.resize((int) window.width - 6, (int) window.height - 22);
                            SoundUtils.click();
                            return true;
                        }
                        xb -= ((Windows.config.getBoolean("ENABLE_CLASSIC_STYLE", false) ? 0 : 2) + buttonSize);
                        if(xb < d && d < xb+buttonSize && y+buttonY < e && e < y+5+buttonSize){
                            windows.remove(i);
                            window.visible = false;
                            window.active = false;
                            windows.addFirst(window);
                            SoundUtils.click();
                            return true;
                        }
                    }
                }
                windows.remove(i);
                windows.addLast(window);
//                AlinLib.LOG.log("click %s | x:%s  y: %s", window.screen.getTitle().getString(), d, e);
                return window.screen.mouseClicked(
                        //#if MC < 12110
                        //$$d-(x+3), e-(y+19), j
                        //#else
                        new MouseButtonEvent(d-(x+3), e-(y+19), mouseButtonEvent.buttonInfo()), b
                        //#endif
                        );
            }
        }
        if(!windows.isEmpty()) windows.getLast().active = false;
        return super.mouseClicked(
                //#if MC < 12110
                //$$d, e, j
                //#else
                mouseButtonEvent, b
                //#endif
        );
    }

    @Override
    public void tick() {
        super.tick();
        verticalConfigureScrolWidget.onScroll.accept(verticalConfigureScrolWidget);
        try {
            for(Window window : windows){
                if(window.screen instanceof StatsScreen) ((StatsScreen) window.screen).onStatsUpdated();
                window.screen.tick();
            }
        } catch (Exception ex){
            ex.printStackTrace();
        }
    }

    @Override
    public void onClose() {
        if(minecraft.level != null) minecraft.gui.setScreen(null);
    }
}
