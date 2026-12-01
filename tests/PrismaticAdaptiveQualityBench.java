package com.halftonestudio;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Paired production-vector experiment. Both arms use identical source, palette,
 * tuning, geometry conditioning and export preparation; only adaptive sampling
 * and continuity are switched. Metrics are proxies, not physical qualification. */
public final class PrismaticAdaptiveQualityBench {
    private static final int[] STYLES={VinylStyleSuite.PRISMATIC_DIAGONAL,
        VinylStyleSuite.PRISMATIC_CONTOUR_FLOW,VinylStyleSuite.PRISMATIC_TWILL,
        VinylStyleSuite.PRISMATIC_SILK,VinylStyleSuite.PRISMATIC_BRAIDED_FLOW,
        VinylStyleSuite.PRISMATIC_CHEVRON};
    private static final float[] SIZES={4,8,11};

    public static void main(String[] args)throws Exception{
        if(args.length<1||args.length>2)throw new IllegalArgumentException("Usage: OUT_DIR [PHOTO_DIR]");
        Path out=Paths.get(args[0]);Files.createDirectories(out.resolve("img"));
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        float min=Float.parseFloat(System.getProperty("m4.min","0.8"));
        float gap=Float.parseFloat(System.getProperty("m4.bridge","0.5"));
        if(!Float.isFinite(min)||min<=0||!Float.isFinite(gap)||gap<=0)throw new IllegalArgumentException("Invalid cutting constraints");
        List<M4ArtBench.Photo> photos=new ArrayList<>();
        if(args.length==2){
            File[] fs=new File(args[1]).listFiles((d,n)->n.toLowerCase(Locale.ROOT).matches(".*[.](png|jpg|jpeg)"));
            if(fs==null||fs.length==0)throw new IllegalArgumentException("No readable photo inputs");
            Arrays.sort(fs);for(File f:fs)photos.add(M4ArtBench.load(f,850));
        }else{
            for(String name:new String[]{"syn-glasses","syn-highlights","syn-deep-shadow","syn-low-contrast"}){
                int[] dims=new int[2];int[] p=M5Fixtures.render(name,dims);
                photos.add(new M4ArtBench.Photo(name,p,dims[0],dims[1]));
            }
        }
        String fixture=System.getProperty("prismatic.fixture","");
        if(!fixture.isEmpty()){
            if(args.length==2)throw new IllegalArgumentException("Fixture filtering is for synthetic portraits only");
            photos.removeIf(p->!p.name.equals(fixture));
            if(photos.size()!=1)throw new IllegalArgumentException("Unknown fixture: "+fixture);
        }
        boolean smoke=Boolean.getBoolean("prismatic.smoke");
        List<String> rows=new ArrayList<>();rows.add("mode\t"+M4ArtBench.HEADER);
        int pairs=0;
        for(int pi=0;pi<(smoke?1:photos.size());pi++){
            M4ArtBench.Photo p=photos.get(pi);
            String photoKey=String.format(Locale.ROOT,"%03d-%s",pi,p.name.replaceAll("[^A-Za-z0-9_-]","_"));
            // Unique keys avoid overwriting duplicate basenames.
            ImageIO.write(M4ArtBench.fit(M4ArtBench.source(p,p.w,p.h),900),"png",out.resolve("img/"+photoKey+"-source.png").toFile());
            for(int si=0;si<(smoke?1:STYLES.length);si++)for(float inches:SIZES){
                int id=STYLES[si];
                M4ArtBench.Case k=new M4ArtBench.Case("suite",VinylStyleSuite.NAMES[id],M4ArtBench.SUITE,id);
                String key=photoKey+"-"+id+"-"+(int)inches+"in";
                String head=photoKey+"\t"+k.name+"\t"+k.family+"\t"+String.format(Locale.ROOT,"%.1f",inches);
                // Alternate execution order to reduce systematic warm-up bias.
                for(int pass=0;pass<2;pass++){
                    boolean adaptive=(pass+(pairs&1))%2==1;
                    String mode=adaptive?"adaptive":"legacy";
                    M4ArtBench.Render render=M4ArtBench.render(k,p,inches*25.4f,min,gap,adaptive);
                    if(render.sheets.isEmpty())throw new IllegalStateException("Empty render: "+key+" "+mode);
                    float ppmm=Math.min(6f,1400f/Math.max(render.widthMm,render.heightMm));
                    BufferedImage comp=M4ArtBench.composite(render,ppmm);
                    String metrics=M4ArtBench.metrics(render,p,comp);
                    rows.add(mode+"\t"+head+"\t"+metrics);
                    Files.write(out.resolve("metrics.tsv"),rows);
                    if(!ImageIO.write(M4ArtBench.fit(comp,900),"png",out.resolve("img/"+key+"-"+mode+".png").toFile()))
                        throw new IllegalStateException("PNG writer unavailable");
                    System.out.println(mode+" "+key+" "+metrics);
                }
                pairs++;
            }
        }
        if(rows.size()!=1+2*pairs)throw new AssertionError("Incomplete paired report");
        System.out.println("COMPLETE "+pairs+" paired comparisons; physical and human photo review remain separate");
    }
}
