package com.halftonestudio;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/**
 * 586 host census for the layered-cell family (Offset Cells, Bottle Caps, Fish Scales, Layered
 * Cells) with the defaults StudioActivity.activateSpecialtyStyle applies on first selection and the
 * render-time floors of StudioActivity's specialty render (seam/gap >= export gap + 0.06 mm,
 * minimum feature >= cut minimum + 0.05 mm). Writes each layer SVG (the per-layer export sheet)
 * to <outDir>/<style>/ for SheetFindings.
 *
 * Usage: CellCensus <photo> <widthIn> <outDir> offset|caps|scales|cells ...
 */
public final class CellCensus {
    static final int[] COLORS={0xff24252c,0xff71485e,0xffb36e89,0xffe3aa9e,0xfff1d6ba,0xff7695b1,0xff694b9d,0xffd87b45};
    public static void main(String[] a) throws Exception {
        File photo=new File(a[0]);float widthMm=Float.parseFloat(a[1])*25.4f;File out=new File(a[2]);
        int[] d=new int[2];int[] px=load(photo,850,d);
        for(int k=3;k<a.length;k++){
            String kind=a[k];long t0=System.currentTimeMillis();
            LayeredCellPortraitEngine.Result r=generate(kind,px,d[0],d[1],widthMm);
            File dir=new File(out,kind);dir.mkdirs();int pieces=0;
            for(int i=0;i<r.options.layerCount;i++){
                if(r.pieceCounts[i]==0)continue;pieces+=r.pieceCounts[i];
                Files.write(new File(dir,String.format(Locale.US,"%02d-layered-cell-%06x.svg",i+1,r.options.colors[i]&0xffffff)).toPath(),r.svg(i).getBytes(StandardCharsets.UTF_8));
            }
            System.out.printf(Locale.US,"%s %.0f in: columns=%d pieces=%d %d ms%n",kind,widthMm/25.4f,r.options.columns,pieces,System.currentTimeMillis()-t0);
        }
    }
    static LayeredCellPortraitEngine.Result generate(String kind,int[] px,int w,int h,float widthMm){
        final float min=.254f,bridge=.5f;
        final float cutGapFloor=StyleCutGeometryPreflight.exportGapMm(bridge,min)+.06f;
        // activateSpecialtyStyle (isLayeredSpecialtyId): idx 19 offset, 20 caps, 21 scales.
        int columns=40;boolean solidBase=true,extraMotif=false;float photoDetail=1f,art=.94f,minFeature=.30f,seam=.06f,tessGap=.18f;
        if(kind.equals("caps")){solidBase=false;columns=36;extraMotif=true;}
        if(kind.equals("scales")){solidBase=false;columns=34;extraMotif=true;}
        boolean offset=kind.equals("offset");
        LayeredCellPortraitEngine.Options c=new LayeredCellPortraitEngine.Options();
        float layerMin=Math.max(minFeature,min+.05f),mosaicGap=Math.max(tessGap,cutGapFloor);
        boolean layerSolidBase=offset||solidBase;
        c.columns=LayeredCellReleaseProfile.safeColumns(columns,w,h,widthMm,layerMin,mosaicGap,layerSolidBase);
        c.motifDepth=3;c.family=LayeredCellPortraitEngine.AUTO;c.photoDetail=photoDetail;c.ornamentation=art;c.colors=COLORS.clone();
        c.solidBase=layerSolidBase;c.detailMotifOverlay=(kind.equals("caps")||kind.equals("scales"))&&extraMotif;
        c.layerCount=8;c.widthMm=widthMm;c.gapMm=mosaicGap;c.seamGapMm=Math.max(seam,cutGapFloor);c.minFeatureMm=layerMin;
        c.outerSpacingMm=8f;c.registration=true;c.markStyle=RegistrationMarks.CIRCLE;c.markSizeMm=2.5f;c.registrationClearanceMm=1f;
        c.minimumCutMm=min;c.circleCrop=false;c.lockOuterToLayer=-1;
        // StudioActivity: a pixel mask is built whenever the no-cut inset (settings.marginMm, default 5 mm) is > 0.
        float inset=Float.parseFloat(System.getProperty("census.insetMm","5"));
        if(inset>0){
            boolean[] allowed=new boolean[w*h];float hh=widthMm*h/(float)w;
            for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++){
                float mx=(xx+.5f)/w*widthMm,my=(yy+.5f)/h*hh;
                allowed[yy*w+xx]=mx>=inset&&my>=inset&&mx<=widthMm-inset&&my<=hh-inset;
            }
            c.allowedPixels=allowed;
        }
        return kind.equals("scales")?FishScaleMosaicEngine.generate(px,w,h,c):kind.equals("caps")?BottleCapMosaicEngine.generate(px,w,h,c):
            offset?OffsetCellPortraitEngine.generate(px,w,h,c):LayeredCellPortraitEngine.generate(px,w,h,c);
    }
    static int[] load(File f,int maxSide,int[] dims) throws Exception {
        BufferedImage src=javax.imageio.ImageIO.read(f);int w=src.getWidth(),h=src.getHeight();double s=Math.min(1,maxSide/(double)Math.max(w,h));
        int W=Math.max(2,(int)Math.round(w*s)),H=Math.max(2,(int)Math.round(h*s));
        BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(src,0,0,W,H,null);g.dispose();
        dims[0]=W;dims[1]=H;return b.getRGB(0,0,W,H,null,0,W);
    }
}
