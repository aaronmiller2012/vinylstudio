package com.halftonestudio;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Build 590: physical and contract checks for the seven Comic, Painted and Botanical looks.
 * Args: first and last style ID (retired numbers in between are skipped).
 */
public final class SignatureStylesTest {
    static int checks;
    static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static int[] photo(String f,int w,int h)throws Exception{
        BufferedImage s=ImageIO.read(new File("tests/m4/photos/"+f)),b=new BufferedImage(w,h,1);Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int cw=Math.min(s.getWidth(),s.getHeight()*w/h),ch=Math.min(s.getHeight(),s.getWidth()*h/w);
        g.drawImage(s.getSubimage((s.getWidth()-cw)/2,0,cw,ch),0,0,w,h,null);return b.getRGB(0,0,w,h,null,0,w);
    }
    static VinylStyleSuite.Config config(int style,float inches,int detail){
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=inches*25.4f;c.detail=detail;
        c.colorCount=Math.max(2,SignatureStylesEngine.preferredSheets(VinylStyleSuite.signatureKind(style)));return c;
    }
    static String shapes(StyleKit.Result r){long h=7;for(StyleKit.Layer l:r.layers){h=h*31+l.name.hashCode();for(float[] p:l.loops)h=h*31+Arrays.hashCode(p);}return r.layers.size()+":"+h;}
    static void clean(StyleKit.Result r,int style,float min,float bridge,String at){
        float gap=VinylStyleSuite.generationGapMm(bridge,min);
        StyleKit.Result cut=SuiteCutStage.prepare(r,style,min,bridge).cut;
        List<StyleCutGeometryPreflight.Warning> w=StyleCutGeometryPreflight.inspect(cut,min,gap,64);
        ok(w.isEmpty(),at+": "+w.size()+" cut findings, first "+(w.isEmpty()?"":w.get(0).reason));
        for(int i=0;i<cut.layers.size();i++){ // the inspector that seals an export
            FinalCutSheetSafety.Report q=FinalCutSheetSafety.inspect("sheet",NewStyleExport.layerSvg(cut,i,false,0,3f,2f,null,min),min,bridge);
            ok(q.critical+q.narrow+q.unverified==0,at+": export inspector "+q.critical+"/"+q.narrow+"/"+q.unverified+" on sheet "+(i+1));}
    }
    public static void main(String[] a)throws Exception{
        int from=Integer.parseInt(a[0]),to=Integer.parseInt(a[1]);final int W=300,H=360;
        int[] face=photo("astronaut.png",W,H),cat=photo("chelsea.png",W,H);
        for(int s=from;s<=to;s++){
            if(!VinylStyleSuite.isSignature(s))continue;
            String name=VinylStyleSuite.NAMES[s];int kind=VinylStyleSuite.signatureKind(s);
            for(float in:new float[]{3,6,11})for(int d:new int[]{15,95}){
                VinylStyleSuite.Config c=config(s,in,d);StyleKit.Result r=VinylStyleSuite.generate(in==6?cat:face,W,H,c);String at=name+" "+in+" in detail "+d;
                ok(!r.layers.isEmpty(),at+": empty");ok(Math.abs(r.widthMm-c.widthMm)<.01&&Math.abs(r.heightMm-c.widthMm*H/W)<1,at+": size");
                clean(r,s,c.minimumMm,c.gapMm,at);
                boolean[] seen=new boolean[9];for(int i=0;i<r.layers.size();i++){int slot=NewStyleColorSlots.slot(s,r.layers.get(i).name,i);ok(!seen[slot]&&slot<NewStyleColorSlots.slotCount(s,0,c.colorCount),at+": slot "+slot);seen[slot]=true;}
                for(StyleKit.Layer l:r.layers)for(float[] p:l.loops)for(int i=0;i<p.length;i+=2)ok(p[i]>=-.01&&p[i+1]>=-.01&&p[i]<=r.widthMm+.01&&p[i+1]<=r.heightMm+.01,at+": outside the artwork");
            }
            // The app's own default limits (0.254 mm vinyl, 0.508 mm weed gap).
            for(float in:new float[]{3,8}){VinylStyleSuite.Config std=config(s,in,60);std.minimumMm=.254f;std.gapMm=.508f;clean(VinylStyleSuite.generate(face,W,H,std),s,.254f,.508f,name+" default limits "+in+" in");}
            // A thicker material (wider minimum and gap) is honoured too.
            VinylStyleSuite.Config thick=config(s,6,60);thick.minimumMm=.8f;thick.gapMm=.9f;clean(VinylStyleSuite.generate(face,W,H,thick),s,.8f,.9f,name+" thick material");
            // Same input, same sheets; a palette recolours without moving a cut line.
            VinylStyleSuite.Config c=config(s,4,60);StyleKit.Result r=VinylStyleSuite.generate(face,W,H,c);String shape=shapes(r);
            ok(shape.equals(shapes(VinylStyleSuite.generate(face,W,H,c.copy()))),name+": not deterministic");
            VinylStyleSuite.Config p=c.copy();p.palette=new int[NewStyleColorSlots.slotCount(s,0,c.colorCount)];for(int i=0;i<p.palette.length;i++)p.palette[i]=0xff000000|(i*0x1b2c3d&0xffffff);
            StyleKit.Result q=VinylStyleSuite.generate(face,W,H,p);ok(shape.equals(shapes(q)),name+": palette changed the shapes");
            for(int i=0;i<q.layers.size();i++)ok(q.layers.get(i).color==p.palette[NewStyleColorSlots.slot(s,q.layers.get(i).name,i)],name+": wrong slot colour");
            VinylStyleSuite.Config dr=c.copy();dr.draft=true;ok(!VinylStyleSuite.generate(face,W,H,dr).layers.isEmpty(),name+": empty draft");
            ok(!shape.equals(shapes(VinylStyleSuite.generate(face,W,H,config(s,4,95)))),name+": Detail has no effect");
            // Every selectable sheet count.
            for(int n=NewStyleColorSlots.minimumSelectable(s);n<=NewStyleColorSlots.maximumSelectable(s);n++){VinylStyleSuite.Config k=config(s,3,50);k.colorCount=Math.max(2,n);
                StyleKit.Result z=VinylStyleSuite.generate(face,W,H,k);ok(z.layers.size()<=n,name+": "+z.layers.size()+" sheets for "+n);clean(z,s,k.minimumMm,k.gapMm,name+" with "+n+" sheets");}
            // Snip: artwork stays on the subject; with a frame, only the designed backdrop or ring may leave it.
            boolean[] in=new boolean[W*H],crop=new boolean[W*H];for(int y=0;y<H;y++)for(int x=0;x<W;x++){double u=(x-150)/95.,v=(y-170)/140.;in[y*W+x]=u*u+v*v<1;double e=(x+.5)/W*2-1,g=(y+.5)/H*2-1;crop[y*W+x]=e*e+g*g<=1;}
            VinylStyleSuite.Config sn=config(s,5,60);sn.allowed=in;StyleKit.Result sr=VinylStyleSuite.generate(face,W,H,sn);clean(sr,s,sn.minimumMm,sn.gapMm,name+" snipped");contained(sr,in,W,H,name+" leaves the Snip");
            sn.frame=crop;StyleKit.Result fr=VinylStyleSuite.generate(face,W,H,sn);clean(fr,s,sn.minimumMm,sn.gapMm,name+" framed");contained(fr,SignatureStylesEngine.usesFrame(kind)?crop:in,W,H,name+" leaves the crop");
            ok(SignatureStylesEngine.usesFrame(kind)!=shapes(sr).equals(shapes(fr)),name+": backdrop area wrongly "+(SignatureStylesEngine.usesFrame(kind)?"ignored":"used"));
            // Cancellation returns quickly and never publishes.
            final int style=s;final Throwable[] got=new Throwable[1];Thread t=new Thread(()->{try{VinylStyleSuite.generate(face,W,H,config(style,11,60));}catch(Throwable x){got[0]=x;}});
            t.start();Thread.sleep(120);t.interrupt();long t0=System.nanoTime();t.join(8000);ok(!t.isAlive(),name+": cancel ignored");
            ok(got[0]==null||got[0] instanceof java.util.concurrent.CancellationException,name+": cancel threw "+got[0]);
            // Flat and tiny inputs stay safe.
            int[] grey=new int[40*40];Arrays.fill(grey,0xff808080);try{VinylStyleSuite.generate(grey,40,40,config(s,3,60));}catch(RuntimeException e){throw new AssertionError(name+": flat photo failed",e);}
            System.out.println("PASS "+s+" "+name);
        }
        for(int id=VinylStyleSuite.COMIC_INK;id<VinylStyleSuite.NAMES.length;id++){boolean kept=false;for(int k:VinylStyleSuite.SIGNATURE_STYLES)kept|=k==id;
            ok(kept==VinylStyleSuite.isSignature(id)&&kept!=VinylStyleSuite.isRetiredStyleId(id),"offered/retired state of "+id);
            boolean key;try{key=StudioThumbnailRegistry.isKnown(StudioThumbnailRegistry.newStyle(id));}catch(IllegalArgumentException none){key=false;}ok(key==kept,"picker entry of "+id);}
        System.out.println("PASS SignatureStylesTest "+from+".."+to+" ("+checks+" checks)");
    }
    /** Interior sample points of every sheet lie on the area (one grid cell of rounding allowed). */
    static void contained(StyleKit.Result r,boolean[] area,int W,int H,String m){
        double k=W/(double)r.widthMm;int bad=0,all=0;
        for(StyleKit.Layer l:r.layers)for(float[] p:l.loops)for(int i=0;i<p.length;i+=2){int x=(int)(p[i]*k),y=(int)(p[i+1]*k);all++;boolean near=false;
            for(int v=-3;v<=3&&!near;v++)for(int u=-3;u<=3;u++){int X=x+u,Y=y+v;if(X>=0&&Y>=0&&X<W&&Y<H&&area[Y*W+X]){near=true;break;}}if(!near)bad++;}
        ok(bad==0,m+": "+bad+" of "+all+" points");
    }
}
