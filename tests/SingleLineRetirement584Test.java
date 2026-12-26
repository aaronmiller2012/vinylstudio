package com.halftonestudio;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.*;

/**
 * Build 584 Single Line retirement gate (host half). Adaptive Hilbert, Gosper, Peano,
 * Wunderlich, Moore and Coil are permanently retired:
 *  - persisted enum names and curve family numbers are tombstones (never renumbered or reused);
 *  - no generator, picker thumbnail, favorite/recent or search alias can reach them;
 *  - surviving curves (Sierpinski, Meurthe) and TSP's own Hilbert start tour are unchanged
 *    from build 583 (golden SHA-256 prefixes captured from fc3f50b);
 *  - no other style was retired (counts pinned).
 * The legacy-project recovery half runs on the device (DeviceRegression
 * m584_retired_single_line_project_recovers) and as source contracts in the gate script.
 * Fails on build 583: its registry still offers single.hilbert .. single.coil.
 */
public final class SingleLineRetirement584Test {
    private static int failures=0;
    private static void ok(boolean c,String m){if(!c){failures++;System.out.println("FAIL "+m);}}
    private static void rejects(Runnable r,String m){
        try{r.run();ok(false,m+" was accepted");}catch(IllegalArgumentException|IllegalStateException expected){}
    }
    static final ContinuousLineModes.LineStyle[] RETIRED={
        ContinuousLineModes.LineStyle.ADAPTIVE_HILBERT,ContinuousLineModes.LineStyle.GOSPER,
        ContinuousLineModes.LineStyle.PEANO,ContinuousLineModes.LineStyle.WUNDERLICH,
        ContinuousLineModes.LineStyle.MOORE,ContinuousLineModes.LineStyle.COIL};
    static final String[] RETIRED_KEYS={"single.hilbert","single.gosper","single.peano",
        "single.wunderlich","single.moore","single.coil"};
    /** family depth photo vertices sha256[0..16], from build 583 (fc3f50b). */
    static final String[] SURVIVING_CURVES_583={
        "2 1 0 4 99f9954c243fdba9","2 1 1 3 e165cfdfe7a940c2","2 2 0 10 fa5ee9f3474f1416","2 2 1 12 79c5de46be198943",
        "2 3 0 28 77bc53017d87d60b","2 3 1 46 44a79944742a45bd","2 4 0 82 2368d69734acafdd","2 4 1 20 0213aff94c2ec07a",
        "2 5 0 244 66e15e9cb4ba2a61","2 5 1 311 8b46c185b2b9c832","2 6 0 730 8ebb2188f2ab57bd","2 6 1 93 01a832d2c5965269",
        "2 7 0 2188 08af46586afe6e37","2 7 1 2564 6a23c102380b06f3",
        "6 1 0 9 8038b814af79842d","6 1 1 14 67a27c9b19a03878","6 2 0 81 754544a002f82d50","6 2 1 100 6e29485754892d01",
        "6 3 0 729 9ed1f22fca431d2c","6 3 1 627 9049a9ce0cf9a3e7","6 4 0 6561 da26f78a796588e4","6 4 1 5099 8c707fc4bf6f9b79",
        "6 5 0 59049 5f7fcac71126f366","6 5 1 14612 c20e6c0c6136e336"};
    /** TSP Art (uses TspArtEngine.hilbertOrder, independent of the retired curve). */
    static final String TSP_583="14420 86e4999acf24d1f4";

    static String sha(float[] values){
        try{
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            ByteBuffer b=ByteBuffer.allocate(values.length*4);for(float f:values)b.putInt(Float.floatToIntBits(f));
            md.update(b.array());StringBuilder h=new StringBuilder();for(byte x:md.digest())h.append(String.format("%02x",x&255));
            return h.substring(0,16);
        }catch(Exception e){throw new AssertionError(e);}
    }
    static int[] gradient(){
        int[] px=new int[64*64];
        for(int y=0;y<64;y++)for(int x=0;x<64;x++){int v=(x*4+y*2)&255;px[y*64+x]=0xff000000|v<<16|v<<8|(255-v);}
        return px;
    }

    public static void main(String[] args){
        // 1. Persisted identities are tombstones: names, order and family numbers never change.
        String[] names={"SPIRAL","CONCENTRIC_RINGS","SINE_RASTER","CONTOUR_HATCH","ADAPTIVE_HILBERT","TONAL_SPIROGRAPH",
            "GOSPER","PEANO","SIERPINSKI","WUNDERLICH","MOORE","COIL","MEURTHE"};
        ContinuousLineModes.LineStyle[] values=ContinuousLineModes.LineStyle.values();
        ok(values.length==names.length,"LineStyle constant count changed");
        for(int i=0;i<Math.min(values.length,names.length);i++)ok(values[i].name().equals(names[i]),"LineStyle renumbered at "+i);
        ok(SpaceFillingCurves.GOSPER==0&&SpaceFillingCurves.PEANO==1&&SpaceFillingCurves.SIERPINSKI==2&&SpaceFillingCurves.WUNDERLICH==3
            &&SpaceFillingCurves.MOORE==4&&SpaceFillingCurves.COIL==5&&SpaceFillingCurves.MEURTHE==6,"curve family numbers changed");

        // 2. Retired styles cannot render through any engine entry point.
        android.graphics.Bitmap photo=new android.graphics.Bitmap(64,64,gradient());
        for(ContinuousLineModes.LineStyle s:RETIRED){
            ok(ContinuousLineModes.retired(s),s+" not retired");
            ok(ContinuousLineModes.curveFamily(s)<0,s+" still maps to a curve family");
            ok(!ContinuousLineModes.retiredDisplayName(s).isEmpty()&&!ContinuousLineModes.retiredDisplayName(s).contains("_"),s+" has no user-facing name");
            final ContinuousLineModes.LineStyle style=s;
            rejects(()->ContinuousLineModes.generatePath(photo,style,60),s+" generatePath");
        }
        for(int family:new int[]{SpaceFillingCurves.GOSPER,SpaceFillingCurves.PEANO,SpaceFillingCurves.WUNDERLICH,SpaceFillingCurves.MOORE,SpaceFillingCurves.COIL}){
            ok(SpaceFillingCurves.retiredFamily(family),"family "+family+" not retired");
            final SpaceFillingCurves.Options o=new SpaceFillingCurves.Options();o.family=family;o.depth=3;o.photoInfluence=0;
            rejects(()->SpaceFillingCurves.generate(o),"retired family "+family);
        }
        rejects(()->ContinuousLineModes.generatePath(photo,ContinuousLineModes.LineStyle.TONAL_SPIROGRAPH,60),"Tonal Spirograph");
        // Only the six named styles were retired.
        int retiredCount=0;for(ContinuousLineModes.LineStyle s:values)if(ContinuousLineModes.retired(s))retiredCount++;
        ok(retiredCount==6,"exactly six Single Line styles retired, found "+retiredCount);
        for(ContinuousLineModes.LineStyle s:new ContinuousLineModes.LineStyle[]{ContinuousLineModes.LineStyle.SPIRAL,
            ContinuousLineModes.LineStyle.CONCENTRIC_RINGS,ContinuousLineModes.LineStyle.SINE_RASTER,ContinuousLineModes.LineStyle.CONTOUR_HATCH,
            ContinuousLineModes.LineStyle.SIERPINSKI,ContinuousLineModes.LineStyle.MEURTHE})ok(!ContinuousLineModes.retired(s),s+" wrongly retired");

        // 3. Surviving curves are byte-identical to build 583.
        int[] px=gradient();int idx=0;
        for(int fam:new int[]{SpaceFillingCurves.SIERPINSKI,SpaceFillingCurves.MEURTHE})
            for(int d=1;d<=(fam==SpaceFillingCurves.SIERPINSKI?7:5);d++)for(int p=0;p<2;p++){
                SpaceFillingCurves.Options o=new SpaceFillingCurves.Options();o.family=fam;o.depth=d;o.width=500;o.height=420;
                if(p==1){o.pixels=px;o.imageWidth=64;o.imageHeight=64;o.circularCrop=true;o.rotationDegrees=12;o.cornerRounding=.4f;}else o.photoInfluence=0;
                SpaceFillingCurves.Result r=SpaceFillingCurves.generate(o);
                String got=fam+" "+d+" "+p+" "+r.vertices+" "+sha(r.xy);
                ok(got.equals(SURVIVING_CURVES_583[idx]),"surviving curve changed: "+got+" expected "+SURVIVING_CURVES_583[idx]);
                ok(!r.closed,"surviving curve unexpectedly closed");idx++;
            }
        ok(SpaceFillingCurves.generate(new SpaceFillingCurves.Options()).family==SpaceFillingCurves.SIERPINSKI,"default family must be a surviving curve");

        // 4. TSP Art keeps its own Hilbert start tour and is unchanged.
        float[] pts={5,5, 90,90, 10,80, 70,15, 50,50, 30,60, 85,40, 20,20};
        int[] order=TspArtEngine.hilbertOrder(pts,8,100,100);
        boolean[] seen=new boolean[8];for(int i:order){ok(i>=0&&i<8&&!seen[i],"hilbertOrder not a permutation");if(i>=0&&i<8)seen[i]=true;}
        int[] tspPx=new int[120*150];
        for(int y=0;y<150;y++)for(int x=0;x<120;x++){double dx=(x-60)/40.0,dy=(y-70)/55.0;int v=dx*dx+dy*dy<1?60+(int)(80*Math.abs(Math.sin(x*.13+y*.07))):235;tspPx[y*120+x]=0xff000000|v<<16|v<<8|v;}
        TspArtEngine.Options to=new TspArtEngine.Options();to.pointCount=600;to.lloydIterations=4;to.timeBudgetMs=400;
        StyleKit.Result tsp=TspArtEngine.generate(tspPx,120,150,to);
        ArrayList<Float> all=new ArrayList<>();
        for(StyleKit.Layer layer:tsp.layers){for(float[] loop:layer.loops)for(float f:loop)all.add(f);for(float[] line:layer.lines)for(float f:line)all.add(f);}
        float[] flat=new float[all.size()];for(int i=0;i<flat.length;i++)flat[i]=all.get(i);
        ok(flat.length>100,"TSP produced no geometry");
        String tspHash=flat.length+" "+sha(flat);
        System.out.println("TSP "+tspHash);
        ok(TSP_583.equals(tspHash),"TSP output changed: "+tspHash+" expected "+TSP_583);

        // 5. Picker thumbnails, favorites/recents and search never offer a retired style.
        ok(Arrays.equals(StudioThumbnailRegistry.SINGLE,new String[]{"single.spiral"}),"Single Line picker must offer Spiral only");
        ok(StudioThumbnailRegistry.TOP_LEVEL_COUNT==100&&StudioThumbnailRegistry.TESSELLATION_COUNT==28,"unexpected registry counts (other styles changed?)");
        ok(StudioThumbnailRegistry.allKeys().size()==StudioThumbnailRegistry.TOP_LEVEL_COUNT+StudioThumbnailRegistry.TESSELLATION_COUNT,"registry size");
        ok(StudioThumbnailRegistry.single(ContinuousLineModes.LineStyle.SPIRAL).equals("single.spiral"),"Spiral thumbnail");
        ok(StudioThumbnailRegistry.RETIRED_SINGLE.size()==6,"retired key set");
        for(String key:RETIRED_KEYS){
            ok(StudioThumbnailRegistry.RETIRED_SINGLE.contains(key),key+" not recorded as retired");
            ok(!StudioThumbnailRegistry.isKnown(key),key+" still a picker thumbnail");
            ok(!StudioThumbnailRegistry.allKeys().contains(key),key+" still listed");
        }
        for(ContinuousLineModes.LineStyle s:RETIRED){
            final ContinuousLineModes.LineStyle style=s;
            rejects(()->StudioThumbnailRegistry.single(style),s+" thumbnail");
        }
        List<String> stored=new ArrayList<>(Arrays.asList("single.moore","shape.round","single.hilbert","single.spiral","single.coil","art.tsp"));
        List<String> kept=StyleDiscovery.withoutRetired(stored,3);
        ok(kept.equals(Arrays.asList("shape.round","single.spiral","art.tsp")),"favorites/recents keep retired keys or lose slots: "+kept);
        for(String key:StudioThumbnailRegistry.allKeys()){
            String alias=StyleDiscovery.aliases(key);
            for(String word:new String[]{"hilbert","gosper","peano","wunderlich","moore","coil"})
                ok(!StyleDiscovery.matches(alias,word),"search '"+word+"' still finds "+key);
        }

        if(failures>0)throw new AssertionError(failures+" Single Line retirement failures");
        System.out.println("PASS 584 Single Line retirement: 6 tombstoned styles unreachable, survivors and TSP identical to 583, picker/favorites/search clean");
    }
}
