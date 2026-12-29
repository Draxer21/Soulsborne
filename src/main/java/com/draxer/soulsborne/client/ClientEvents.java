package com.draxer.soulsborne.client;
import com.draxer.soulsborne.core.HudState;
import com.draxer.soulsborne.network.Packets;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;
@EventBusSubscriber(modid="soulsborne",value=Dist.CLIENT)
public final class ClientEvents {
    private static final KeyMapping.Category CATEGORY=new KeyMapping.Category(Identifier.fromNamespaceAndPath("soulsborne","controls"));
    private static KeyMapping dodge,estus,hud;
    private static HudState state;
    private static boolean visible=true;
    private static int age=100;
    private static Object connection;
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){
        e.registerCategory(CATEGORY);
        dodge=key("dodge",GLFW.GLFW_KEY_R);estus=key("estus",GLFW.GLFW_KEY_G);hud=key("hud",GLFW.GLFW_KEY_H);
        e.register(dodge);e.register(estus);e.register(hud);
    }
    private static KeyMapping key(String name,int code){return new KeyMapping("key.soulsborne."+name,KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,code,CATEGORY);}
    @SubscribeEvent public static void packets(RegisterClientPayloadHandlersEvent event) {
        event.register(Packets.Status.TYPE, (payload, context) -> {
            state = payload.state();
            age = 0;
            connection = Minecraft.getInstance().getConnection();
        });
        event.register(Packets.AttackMotion.TYPE, (payload, context) -> ClientWeaponMotion.receive(payload));
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();if(connection!=mc.getConnection()||mc.player==null){state=null;connection=mc.getConnection();}
        age=Math.min(100,age+1);
        if(dodge==null)return;
        boolean roll=false,drink=false,toggle=false;
        while(dodge.consumeClick())roll=true;while(estus.consumeClick())drink=true;while(hud.consumeClick())toggle=!toggle;
        if(mc.player==null||mc.gui.screen()!=null||mc.getConnection()==null||state==null||age>40)return;
        if(toggle)visible=!visible;
        var o=mc.options;
        if(roll){String dir=HudState.direction(o.keyUp.isDown(),o.keyDown.isDown(),o.keyLeft.isDown(),o.keyRight.isDown());int code=switch(dir){case "forward"->0;case "back"->1;case "left"->2;default->3;};ClientPacketDistributor.sendToServer(new Packets.Action(code));}
        else if(drink)ClientPacketDistributor.sendToServer(new Packets.Action(4));
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();var s=state;if(!visible||s==null||age>40||mc.player==null||mc.gui.hud.isHidden())return;
        var g=e.getGuiGraphics();int x=8,y=8,w=132;
        bar(g,x,y,w,s.health(),s.maxHealth(),0xffb52d35);bar(g,x,y+13,w,s.focus(),s.maxFocus(),0xff397bc4);bar(g,x,y+26,w,s.stamina(),s.maxStamina(),0xff429653);
        g.text(mc.font,"HP "+Math.round(s.health())+"/"+Math.round(s.maxHealth()),x+3,y+1,0xffffffff,true);
        g.text(mc.font,"FP "+s.focus()+"/"+s.maxFocus(),x+3,y+14,0xffffffff,true);
        g.text(mc.font,"ST "+s.stamina()+"/"+s.maxStamina(),x+3,y+27,0xffffffff,true);
        g.text(mc.font,"Almas: "+s.souls()+" | Nv. "+s.level(),x,y+41,0xffe3c276,true);
        g.text(mc.font,"Estus: "+s.estus()+" | Carga: "+Math.round(100*s.weight()/s.capacity())+"%",x,y+53,0xffffffff,true);
    }
    private static void bar(GuiGraphicsExtractor g,int x,int y,int w,double v,double max,int color){g.fill(x-1,y-1,x+w+1,y+11,0xffb19a69);g.fill(x,y,x+w,y+10,0xff242329);g.fill(x,y,x+HudState.pixels(v,max,w),y+10,color);}
}
