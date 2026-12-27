package com.yichede.yichederrpg.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Shared jade, bronze and spirit-conduit visual language for the six workshop machines. */
public abstract class SpiritWorkshopScreen<T extends AbstractContainerMenu> extends RpgContainerScreenBridge<T> {
    protected static final int PANEL=0xFF29433F, PANEL_DARK=0xFF0D1D1D, SLOT_BG=0xFF182C2C;
    protected SpiritWorkshopScreen(T menu,Inventory inventory,Component title,int width,int height){super(menu,inventory,title,width,height);}
    protected final void drawWorkshopBackdrop(GuiGraphics g,int x,int y){
        g.fill(x,y,x+imageWidth,y+imageHeight,0xFF142B2B);
        g.fill(x,y,x+imageWidth,y+1,0xFFB89759);g.fill(x,y,x+1,y+imageHeight,0xFFB89759);
        g.fill(x+imageWidth-1,y,x+imageWidth,y+imageHeight,PANEL_DARK);g.fill(x,y+imageHeight-1,x+imageWidth,y+imageHeight,PANEL_DARK);
        for(int side:new int[]{3,imageWidth-4}){g.fill(x+side,y+15,x+side+1,y+imageHeight-5,0xFF376B61);}
        drawFuelFlame(g,x+imageWidth-18,y+3);
    }
    protected final void drawPanel(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x,y,x+w,y+h,PANEL);g.fill(x,y,x+w,y+1,0xFF98794E);g.fill(x,y+h-1,x+w,y+h,PANEL_DARK);
        g.fill(x+2,y+2,x+5,y+5,0xFFB89759);g.fill(x+w-5,y+2,x+w-2,y+5,0xFFB89759);
    }
    protected final void drawSlot(GuiGraphics g,int x,int y){
        g.fill(x,y,x+18,y+18,0xFF8C7752);g.fill(x+1,y+1,x+17,y+17,PANEL_DARK);g.fill(x+2,y+2,x+16,y+16,SLOT_BG);
    }
    protected final void drawBar(GuiGraphics g,int x,int y,int w,int h,int fill,int color){
        g.fill(x,y,x+w,y+h,PANEL_DARK);
        int n=Math.max(0,Math.min(Math.max(0,w-2),fill));
        if(n>0)g.fill(x+1,y+1,x+1+n,y+h-1,color);
    }
    protected final void drawTank(GuiGraphics g,int x,int y,int w,int h,int fill,int color){
        g.fill(x,y,x+w,y+h,PANEL_DARK);int n=Math.max(0,Math.min(Math.max(0,h-2),fill));
        if(n>0)g.fill(x+1,y+h-1-n,x+w-1,y+h-1,color);
        for(int dy=7;dy<h-2;dy+=8)g.fill(x,y+dy,x+3,y+dy+1,0xFFB89759);
    }
    protected final void drawProgressBar(GuiGraphics g,int x,int y,int w,int h,int fill){drawBar(g,x,y,w,h,fill,0xFF65D9BE);}
    protected final void drawEnergyBar(GuiGraphics g,int x,int y,int w,int h,int fill){drawTank(g,x,y,w,h,fill,0xFF65D9BE);}
    // Retains the old call-site name, but the indicator is a faceted spirit stone, not coal fire.
    protected final void drawFuelFlame(GuiGraphics g,int x,int y){
        g.fill(x+4,y,x+7,y+2,0xFFE8FFF0);g.fill(x+2,y+2,x+9,y+8,0xFF65D9BE);
        g.fill(x+4,y+8,x+7,y+11,0xFF398E86);g.fill(x+3,y+3,x+5,y+7,0xFFC9F4DD);
        g.fill(x+1,y+11,x+10,y+13,0xFFB89759);
    }
    protected final void drawCentered(GuiGraphics g,Component text,int x,int y,int color){g.drawString(font,text,x-font.width(text)/2,y,color,false);}
    protected final void drawPlayerInventorySlots(GuiGraphics g,int x,int y){drawPlayerInventorySlots(g,x,y,3);}
    protected final void drawPlayerInventorySlots(GuiGraphics g,int x,int y,int rows){for(int r=0;r<rows;r++)for(int c=0;c<9;c++)drawSlot(g,x+c*18,y+r*18);}
    protected final void tankTooltip(GuiGraphics g,int mx,int my,int x,int y,int w,int h,Component name,int amount,int capacity){
        if(mx>=leftPos+x&&mx<leftPos+x+w&&my>=topPos+y&&my<topPos+y+h)
            g.renderTooltip(font,name.copy().append(Component.literal(": "+amount+" / "+capacity+" mB")),mx,my);
    }
}
