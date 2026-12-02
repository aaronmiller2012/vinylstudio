package com.halftonestudio;

/** UI-only ASCII spacing floor. Never rewrites saved settings or changes render geometry. */
final class AsciiSliderLimits {
    static final float LOW=.065f,HIGH=.40f,STEP=.005f;
    private AsciiSliderLimits(){}
    static boolean applies(VinylEngine.Settings s,int selected){
        if(s.mode!=VinylEngine.CMYK&&s.mode!=VinylEngine.SPOT)return false;
        for(int i=0;i<s.layers.size();i++)if((selected<0||selected==i)&&usesAscii(s,s.layers.get(i)))return true;
        return false;
    }
    private static boolean usesAscii(VinylEngine.Settings s,VinylEngine.Layer l){
        return l.enabled&&!l.silhouetteBase&&
            (l.lineStyleOverride<0?s.pattern:l.lineStyleOverride)==VinylEngine.ASCII;
    }
    /** selected=-1 means the linked master spacing; otherwise original editor layer index. */
    static float floorIn(VinylEngine.Settings original,int selected){
        if(!applies(original,selected))return LOW;
        VinylEngine.Settings s=original.copy();
        VinylEngine.Layer target=selected<0?null:s.layers.get(selected);
        // Match the renderer's exact preset order, not a stale displayed angle.
        if(s.mode==VinylEngine.CMYK&&s.anglePreset==VinylEngine.ANGLES_PARALLEL)VinylEngine.applyAnglePreset(s);
        if(s.mode==VinylEngine.CMYK)VinylEngine.CmykExtendedStack.canonicalize(s.layers);
        if(s.anglePreset!=VinylEngine.ANGLES_CUSTOM)VinylEngine.applyAnglePreset(s);
        float floor=LOW;
        for(VinylEngine.Layer l:s.layers){
            if((target!=null&&target!=l)||!usesAscii(s,l))continue;
            double a=Math.toRadians(l.angle),ca=Math.cos(a),sa=Math.sin(a);
            float min=Math.max(.2f,s.minimumMm);
            float required=(float)AsciiScreenFootprint.suggestedSpacingIn(min,s.bridgeMm,s.shapeScale,ca,sa);
            // Float conversion can place an exact threshold just below the floor.
            if(AsciiScreenFootprint.size(VinylEngine.toMm(required),s.bridgeMm,s.shapeScale,ca,sa)<min)required+=STEP;
            floor=Math.max(floor,required);
        }
        return floor;
    }
    static boolean hasRange(float floor){return Float.isFinite(floor)&&floor<=HIGH;}
    static boolean storedOutside(float storedMm,float floor){
        return !Float.isFinite(storedMm)||VinylEngine.toInches(storedMm)<floor-.000001f||
            VinylEngine.toInches(storedMm)>HIGH+.000001f;
    }
}
