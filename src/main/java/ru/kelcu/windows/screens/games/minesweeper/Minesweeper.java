package ru.kelcu.windows.screens.games.minesweeper;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import ru.kelcu.windows.Windows;
import ru.kelcu.windows.screens.AbstractWindowedScreen;
import ru.kelcu.windows.screens.options.ControlPanelScreen;
import ru.kelcu.windows.utils.SoundUtils;
import ru.kelcu.windows.utils.WinColors;
import ru.kelcu.windows.utils.WindowUtils;
import ru.kelcuprum.alinlib.AlinLib;
import ru.kelcuprum.alinlib.gui.GuiUtils;
import ru.kelcuprum.alinlib.gui.components.builder.button.ButtonBuilder;
import ru.kelcuprum.alinlib.gui.components.buttons.Button;

import static ru.kelcuprum.alinlib.gui.Colors.*;

public class Minesweeper extends AbstractWindowedScreen {
    private MinesweeperBoard board;
    public Minesweeper() {
        super(Component.translatable("minedows.minesweeper"));
        Mode mode = switch (Windows.config.getNumber("minesweeper.mode", 0).intValue()){
            case 1 -> Mode.Intermediate;
            case 2 -> Mode.Expert;
            default -> Mode.Beginner;
        };
        this.board = new MinesweeperBoard(mode.width, mode.height, mode.mines, false);
    }

    public enum Mode {
        Beginner(9,9, 10),
        Intermediate(16, 16, 40),
        Expert(30, 16, 99);
        public final int width;
        public final int height;
        public final int mines;
        Mode(int width, int height, int mines){
            this.width = width;
            this.height = height;
            this.mines = mines;
        }
    }

    private final int w = 16;
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", String.format("textures/minesweeper/%s.png", board.getPhase() == MinesweeperBoard.Phase.WON ? "won" : board.getPhase() == MinesweeperBoard.Phase.LOST ? "lose" : board.getPhase() == MinesweeperBoard.Phase.READY ? "wow" : "smile")), (width/2)-10, 10, 0, 0, 20, 20, 20, 20);
        if((width/2)-10 < mouseX && mouseX < (width/2)+10 && 10 < mouseY && mouseY < 30) graphics.setTooltipForNextFrame(Component.translatable("minedows.minesweeper.reset"), mouseX, mouseY);
        int x = 10;
        int y = 40;
        for(int i = 0; i < board.getWidth(); i++){
            for(int z = 0; z< board.getHeight(); z++){
                MinesweeperBoard.Cell cell = board.getCell(i, z);

                if(cell.state != MinesweeperBoard.CellState.REVEALED) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "button"), w, w, 0, 0, x+(w*i), y+(w*z), w, w, WinColors.getWindowColors()[2]);
                else WindowUtils.welcomeToWhiteSpace(graphics, x+(w*i), y+(w*z), w, w);
                if((board.getPhase() == MinesweeperBoard.Phase.LOST || board.getPhase() == MinesweeperBoard.Phase.WON) && cell.mine){
                    graphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/minesweeper/mines.png"), x+(w*i), y+(w*z), 0, 0, w, w, w, w);
                }
                switch (cell.state){
                    case FLAGGED -> graphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/minesweeper/flag.png"), x+(w*i), y+(w*z), 0, 0, w, w, w, w);
                    case QUESTION -> graphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("windows", "textures/minesweeper/what.png"), x+(w*i), y+(w*z), 0, 0, w, w, w, w);
                }
                if(0 < cell.adjacentMines && cell.state == MinesweeperBoard.CellState.REVEALED){
                    String s = String.format("%s", cell.adjacentMines);
                    graphics.text(font, s, x+(w*i)+(w/2)- (font.width(s) / 2), y+(w*z)+((w-font.lineHeight) / 2), cell.adjacentMines == 1 ? SEADRIVE : cell.adjacentMines == 2 ? CONVICT : GROUPIE, false);
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean b = super.mouseClicked(event, doubleClick);
        if((width/2)-10 < event.x() && event.x() < (width/2)+10 && 10 < event.y() && event.y() < 30 && event.input() == InputConstants.MOUSE_BUTTON_LEFT){
            SoundUtils.click();
            board.reset();
            return true;
        }
        if(board.getPhase() == MinesweeperBoard.Phase.WON || board.getPhase() == MinesweeperBoard.Phase.LOST) return b;
        int x = 10;
        int y = 40;
        for(int i = 0; i < board.getWidth(); i++){
            for(int z = 0; z< board.getHeight(); z++){
                int x1 = x+(w*i);
                int y1 = y+(w*z);
                if(x1 < event.x() && event.x() < x1+w && y1 < event.y() && event.y() < y1+w){
                    SoundUtils.click();
                    if (event.input() == InputConstants.MOUSE_BUTTON_LEFT && board.pressCell(i, z)) board.reveal(i, z);
                    else if (event.input() == InputConstants.MOUSE_BUTTON_RIGHT) board.cycleFlag(i, z);
                    if(board.getPhase() == MinesweeperBoard.Phase.LOST)
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 0.25F));
                }
            }
        }
        return b;
    }

//    @Override
//    public boolean keyPressed(KeyEvent event) {
//        if(event.key() == InputConstants.KEY_C){
//            int i = Windows.config.getNumber("minesweeper.mode", 0).intValue();
//            i+=1;
//            if(i==Mode.values().length) i = 0;
//            Windows.config.setNumber("minesweeper.mode", i);
//            Mode mode = switch (i){
//                case 1 -> Mode.Intermediate;
//                case 2 -> Mode.Expert;
//                default -> Mode.Beginner;
//            };
//            this.board = new MinesweeperBoard(mode.width, mode.height, mode.mines, false);
//        }
//        return super.keyPressed(event);
//    }

    @Override
    public void tick() {
        board.tick();
    }

    @Override
    public Identifier icon() {
        return GuiUtils.getResourceLocation("windows", "textures/start/icons/minesweeper.png");
    }

    @Override
    public boolean resizable() {
        return false;
    }

    @Override
    public int getWindowType() {
        return 0;
    }

    @Override
    public int maxHeight() {
        return 64+(w*(board.getHeight()+1));
    }

    @Override
    public int minHeight() {
        return 64+(w*(board.getHeight()+1));
    }

    @Override
    public int minWidth() {
        return 26+(w*(board.getWidth()));
    }

    @Override
    public int maxWidth() {
        return 26+(w*(board.getWidth()));
    }

    @Override
    public int height() {
        return 50+(w*(board.getHeight()+1));
    }

    @Override
    public int width() {
        return 26+(w*(board.getWidth()));
    }
}
