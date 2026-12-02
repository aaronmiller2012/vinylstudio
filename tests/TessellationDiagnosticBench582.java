package com.halftonestudio;

/** Opt-in host comparison. Reports raw engine geometry, not prepared cut geometry. */
public final class TessellationDiagnosticBench582 {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        int w=144,h=180;int[] pixels=new int[w*h];boolean[] allowed=new boolean[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double dx=(x-w*.5)/(w*.34),dy=(y-h*.49)/(h*.42);
            allowed[y*w+x]=dx*dx+dy*dy<1;
            int v=(int)(80+140*(.5+.5*Math.cos(dx*2)*Math.cos(dy*2)));
            if(y>65&&y<76&&((x>45&&x<62)||(x>82&&x<99)))v=22;
            if(y>112&&y<118&&x>55&&x<89)v=45;
            pixels[y*w+x]=0xff000000|v<<16|v<<8|v;
        }
        int runs=0;
        for(int id=0;id<TessellationMotifEngine.PATTERN_SLOT_COUNT;id++){
            if(!TessellationMotifEngine.selectablePattern(id))continue;
            for(float width:new float[]{101.6f,203.2f,279.4f}){
                TessellationMotifEngine.Options o=new TessellationMotifEngine.Options();
                o.pattern=id;o.widthMm=width;o.allowed=allowed;o.detail=80;
                TessellationDiagnostics d=new TessellationDiagnostics();
                StyleKit.Result with=TessellationMotifEngine.generate(pixels,w,h,o,d);
                StyleKit.Result without=TessellationMotifEngine.generate(pixels,w,h,o);
                check(StyleKit.toSvg(with,false).equals(StyleKit.toSvg(without,false)),"diagnostic changed SVG");
                int count=0;for(int i=o.solidBase&&o.layerCount>=2?1:0;i<with.layers.size();i++)count+=with.layers.get(i).loops.size();
                check(count==d.contours(),"emission mismatch "+id);
                check(d.candidates()>0,"missing diagnostics "+id);
                System.out.println(id+"\t"+width+"\t"+d);runs++;
            }
        }
        check(runs==84,"incomplete 28-pattern benchmark: "+runs);
        System.out.println("COMPLETE "+runs+" paired diagnostic cases");
    }
}
