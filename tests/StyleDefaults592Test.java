package com.halftonestudio;

import java.io.File;
import java.util.*;

/** Build 592: every multilayer style opens with all of its sheets in use, high Detail and a colour theme of its own. */
public final class StyleDefaults592Test {
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
    static boolean offered(int id){return !VinylStyleSuite.isRetiredStyleId(id)&&NewStyleColorSlots.multi(id)&&!VinylStyleSuite.isMaze(id)&&id!=VinylStyleSuite.POP_PANELS;}
    static int[] start(int id,int variant,int count){
        if(VinylStyleSuite.isSignature(id)){int[] design=SignatureStylesEngine.designPalette(VinylStyleSuite.signatureKind(id),count);if(design!=null)return design;}
        if(CamouflagePalette.isCamouflage(id))return CamouflagePalette.defaults(id,new int[9]);
        if(id==VinylStyleSuite.POSTER_STENCIL)return PopPosterEngine.posterPalette(0,9);
        return StyleThemes.theme(id,variant,count);
    }
    /** args: contracts | render first last */
    public static void main(String[] a)throws Exception{
        if(a[0].equals("render")){render(Integer.parseInt(a[1]),Integer.parseInt(a[2]));return;}
        Map<String,String> seen=new HashMap<>();int styles=0;
        for(int id=0;id<VinylStyleSuite.NAMES.length;id++){if(!offered(id))continue;styles++;
            int count=NewStyleColorSlots.maximumSelectable(id);
            for(int v=0;v<(id==VinylStyleSuite.TESSELLATION_MOTIF?TessellationMotifEngine.PATTERN_SLOT_COUNT:1);v++){
                if(id==VinylStyleSuite.TESSELLATION_MOTIF&&!TessellationMotifEngine.selectablePattern(v)){ok(StyleThemes.theme(id,v,8)==null,"theme for a retired layout");continue;}
                int[] c=start(id,v,count);String who=VinylStyleSuite.NAMES[id]+"/"+v;ok(c!=null&&c.length>=count,"no theme: "+who);
                Set<Integer> set=new HashSet<>();for(int i=0;i<count;i++){ok(c[i]>>>24==255,"transparent swatch: "+who);ok(set.add(c[i]),"repeated swatch: "+who+" "+i);}
                String old=seen.put(new TreeSet<>(set).toString(),who);ok(old==null,"same theme: "+old+" and "+who);}
        }
        for(int id:new int[]{6,8,9,10,19,20,21,22,23,24,25}){int[] c=StyleThemes.specialty(id);ok(c!=null&&c.length>=8,"no cell theme "+id);Set<Integer> set=new TreeSet<>();
            for(int i=0;i<8;i++){ok(c[i]>>>24==255&&set.add(c[i]),"cell swatch "+id+" "+i);}
            String old=seen.put(set.toString(),"cell "+id);ok(old==null,"same theme: "+old+" and cell "+id);}
        for(int id=0;id<VinylStyleSuite.NAMES.length;id++)if(!VinylStyleSuite.isRetiredStyleId(id))ok(PhotoStyleDefaults.forNewStyle(id,null,.254f,203.2f).detail==100,"Detail at 8 in: "+id);
        ok(PhotoStyleDefaults.cleanDetail(203.2f)==100&&PhotoStyleDefaults.cleanDetail(152.4f)==60&&Math.abs(PhotoStyleDefaults.cleanDetail(101.6f)-30)<=1&&PhotoStyleDefaults.cleanDetail(25f)==10,"size rule");
        for(int id:new int[]{VinylStyleSuite.MARQUETRY,VinylStyleSuite.FINGERPRINT,VinylStyleSuite.REDUCTION_WOODCUT,VinylStyleSuite.WOVEN_RIBBON,VinylStyleSuite.WOODGRAIN,VinylStyleSuite.TORN_COLLAGE}){
            ok(PhotoStyleDefaults.forNewStyle(id,null,.254f,152.4f).detail==60,"traced lines at 6 in: "+id);
            ok(PhotoStyleDefaults.forNewStyle(id,null,.508f,203.2f).detail<=31,"traced lines with a wide minimum: "+id);}
        for(int v:new int[]{8,9,26,29,34,35})ok(TessellationMotifEngine.retiredPattern(v)&&TessellationMotifEngine.selectablePattern(NewStyleVariantPolicy.restore(VinylStyleSuite.TESSELLATION_MOTIF,v)),"retired layout "+v);
        tones();
        System.out.println("PASS StyleDefaults592Test: "+styles+" multilayer styles, "+seen.size()+" different themes");
    }
    static void tones(){
        int[] theme=StyleThemes.theme(VinylStyleSuite.CONFETTI,0,8),pal=Arrays.copyOf(theme,8),src=new int[4000];
        for(int i=0;i<src.length;i++){int g=60+i*90/src.length;src[i]=(i<100?0:0xff000000)|g*0x10101;}
        boolean[] mask=new boolean[src.length];Arrays.fill(mask,200,src.length,true);int[] keep=src.clone(),out=ThemeTones.apply(src,mask,pal);
        ok(Arrays.equals(src,keep),"the photo was changed in place");
        double last=-1;Set<Integer> used=new HashSet<>();
        for(int i=0;i<src.length;i++){ok(out[i]>>>24==src[i]>>>24,"alpha changed");if(i<200)continue;double l=StyleKit.toLab(out[i])[0];ok(l>=last-.02*Math.max(1,Math.abs(last)),"tones out of order at "+i);last=Math.max(last,l);
            int best=0;for(int k=1;k<8;k++)if(d(out[i],pal[k])<d(out[i],pal[best]))best=k;used.add(best);}
        ok(used.size()==8,"a dull photo reaches "+used.size()+" of 8 swatches");
        int[] flat=new int[500];Arrays.fill(flat,0xff808080);ok(new HashSet<Integer>(toList(ThemeTones.apply(flat,null,pal))).size()==1,"a flat photo stays flat");
        ok(ThemeTones.apply(new int[20],null,pal).length==20,"empty photo");
    }
    static List<Integer> toList(int[] a){List<Integer> l=new ArrayList<>();for(int v:a)l.add(v);return l;}
    static double d(int a,int b){double s=0;for(int k=0;k<=16;k+=8){int q=(a>>k&255)-(b>>k&255);s+=q*q;}return s;}
    /** Each sheet must show: at least 0.2 % of the artwork at the first-selection settings. */
    static void render(int from,int to)throws Exception{
        for(int id=from;id<=to;id++){if(!offered(id))continue;
            int count=NewStyleColorSlots.maximumSelectable(id);
            for(String photo:new String[]{"astronaut.png","chelsea.png"}){
                int[] size=new int[2],px=StainedGlass586Test.load(new File("tests/m4/photos",photo),700,size);
                VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=id;c.widthMm=203.2f;c.minimumMm=.254f;c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);
                PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(id,null,.254f,c.widthMm);c.detail=init.detail;c.weightMm=init.weightMm;c.leadMm=init.leadMm;
                c.colorCount=count;c.variant=id==VinylStyleSuite.TEXT?2:0;int[] theme=start(id,c.variant,count);c.palette=NewStyleColorSlots.fixedPalette(id,c.variant,count,Arrays.copyOf(theme,9));c.leadColor=theme[0];c.themeTones=true;
                StyleKit.Result r=VinylStyleSuite.generate(px,size[0],size[1],c);
                if(id==VinylStyleSuite.TEXT){System.out.println("  "+VinylStyleSuite.NAMES[id]+": "+r.layers.size()+" sheets (word cut-outs share a solid base)");continue;}
                // The first sheet of Pop Art Comic is the backdrop behind a cut-out subject; a full photo has none.
                int expected=NewStyleColorSlots.slotCount(id,c.variant,count)-(id==VinylStyleSuite.COMIC_POP_ART?1:0);
                ok(r.layers.size()==expected,VinylStyleSuite.NAMES[id]+" "+photo+": "+r.layers.size()+" sheets instead of "+expected);
                // Themed comic tones are split differently from 590, so their sheets are inspected here as well.
                if(VinylStyleSuite.isSignature(id)&&id<VinylStyleSuite.WASH_BLOOM){StyleKit.Result cut=SuiteCutStage.prepare(r,id,.254f,.5f).cut;
                    int found=StyleCutGeometryPreflight.inspect(cut,.254f,c.gapMm,64).size();ok(found==0,VinylStyleSuite.NAMES[id]+" "+photo+": "+found+" cut findings");}
                double[] share=visible(r);StringBuilder b=new StringBuilder();for(double s:share)b.append(String.format(Locale.US," %.1f",100*s));
                System.out.println("  "+VinylStyleSuite.NAMES[id]+" "+photo+":"+b);
                for(int i=0;i<share.length;i++)ok(share[i]>=.002,VinylStyleSuite.NAMES[id]+" "+photo+": sheet "+(i+1)+" shows only "+b);
            }}
    }
    /** Share of the artwork on which each sheet is the uppermost one. */
    static double[] visible(StyleKit.Result r){
        final int W=700,H=Math.max(1,Math.round(W*r.heightMm/r.widthMm));int[] top=new int[W*H];Arrays.fill(top,-1);
        for(int k=0;k<r.layers.size();k++){java.awt.image.BufferedImage im=new java.awt.image.BufferedImage(W,H,java.awt.image.BufferedImage.TYPE_BYTE_GRAY);java.awt.Graphics2D g=im.createGraphics();
            java.awt.geom.Path2D.Float p=new java.awt.geom.Path2D.Float(java.awt.geom.Path2D.WIND_EVEN_ODD);float s=W/r.widthMm;
            for(float[] l:r.layers.get(k).loops){p.moveTo(l[0]*s,l[1]*s);for(int i=2;i<l.length;i+=2)p.lineTo(l[i]*s,l[i+1]*s);p.closePath();}
            g.setColor(java.awt.Color.WHITE);g.fill(p);g.dispose();byte[] d=((java.awt.image.DataBufferByte)im.getRaster().getDataBuffer()).getData();for(int i=0;i<d.length;i++)if(d[i]!=0)top[i]=k;}
        double[] n=new double[r.layers.size()];for(int t:top)if(t>=0)n[t]++;for(int i=0;i<n.length;i++)n[i]/=W*H;return n;
    }
}
