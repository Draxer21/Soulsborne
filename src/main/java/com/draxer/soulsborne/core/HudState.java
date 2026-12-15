package com.draxer.soulsborne.core;
public record HudState(float health,float maxHealth,int stamina,int maxStamina,int focus,int maxFocus,long souls,int estus,double weight,double capacity,int level) {
    public static int pixels(double value,double max,int width) {
        if(width<=0 || !Double.isFinite(value)||!Double.isFinite(max)||max<=0)return 0;
        return (int)Math.round(Math.max(0,Math.min(1,value/max))*width);
    }
    public static String direction(boolean forward,boolean back,boolean left,boolean right){
        if(forward!=back)return forward?"forward":"back";
        if(left!=right)return left?"left":"right";
        return "back";
    }
}
