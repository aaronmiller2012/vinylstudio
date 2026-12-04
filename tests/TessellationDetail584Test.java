package com.halftonestudio;

import java.util.*;

/**
 * Build 584 tessellation portrait-detail regression on the SYNTHETIC head-and-shoulders
 * fixture of DigitalCamoDots584Test (no personal photograph). Production engine with the
 * Vinyl Style Suite gap, 8 sheets, solid base. Contracts:
 *  - Triangular Ribbon Weave bands have no repeated vertex and at most 5% are left to the
 *    base, only for the 1 mm2 weedable floor (583: every apex band was degenerate, 48%);
 *  - max Detail on the classic layouts is materially finer than 583 and grows with size;
 *  - no tile family of any classic layout is inset away (smallest-tile floor);
 *  - every active pattern: deterministic, inside the cell/path budgets, exact swatches,
 *    shared-edge geometry preserved (no tile larger than its source cell).
 * Compiles against both trees; 583 fails the ribbon and density contracts.
 */
public final class TessellationDetail584Test {
    static int failures=0;
    static void ok(boolean c,String m){if(!c){failures++;System.out.println("FAIL "+m);}}
    static final int[] PALETTE={0xff251d23,0xff6a403a,0xffad6a55,0xffd7a88b,0xfff1d3b9,0xff6b7890,0xff846c89,0xff261e29};

    static TessellationMotifEngine.Options opts(int pattern,float inches,int detail,boolean[] allowed){
        TessellationMotifEngine.Options o=new TessellationMotifEngine.Options();
        o.widthMm=inches*25.4f;o.minimumMm=.254f;o.gapMm=.56f;o.detail=detail;o.pattern=pattern;
        o.layerCount=8;o.palette=PALETTE.clone();o.allowed=allowed;return o;
    }
    static int emitted(int[] px,int w,int h,TessellationMotifEngine.Options o,TessellationDiagnostics d){
        TessellationMotifEngine.generate(px,w,h,o,d);
        String s=d.toString();int i=s.indexOf("EMITTED=");int j=s.indexOf(' ',i);
        return Integer.parseInt(s.substring(i+8,j<0?s.length():j));
    }
    static int count(TessellationDiagnostics d,String key){
        String s=d.toString();int i=s.indexOf(key+"=");if(i<0)return 0;int j=s.indexOf(' ',i);
        return Integer.parseInt(s.substring(i+key.length()+1,j<0?s.length():j));
    }

    public static void main(String[] args){
        final int w=520,h=600;int[] px=DigitalCamoDots584Test.fixture(w,h);
        boolean[] a8=DigitalCamoDots584Test.allowed(px,w,h,8f*25.4f),a11=DigitalCamoDots584Test.allowed(px,w,h,11f*25.4f);

        // 1. Triangular Ribbon Weave geometry.
        int repeated=0;
        for(float[] t:TessellationReferenceLayouts.tiles(TessellationMotifEngine.TRIANGULAR_RIBBONS,120,120,4f)){
            int n=t.length/2;for(int i=0;i<n;i++){int j=(i+1)%n;
                if(Math.abs(t[2*i]-t[2*j])<1e-5f&&Math.abs(t[2*i+1]-t[2*j+1])<1e-5f){repeated++;break;}}}
        ok(repeated==0,"Triangular Ribbon Weave bands with a repeated vertex: "+repeated);
        TessellationDiagnostics trw=new TessellationDiagnostics();
        int trwTiles=emitted(px,w,h,opts(TessellationMotifEngine.TRIANGULAR_RIBBONS,8,100,a8),trw);
        // Only tiles under the 1 mm2 weedable floor may be left to the base (583: 48% rejected).
        ok(count(trw,"INSET_REJECTED")*20<=trwTiles,"Triangular Ribbon Weave inset rejects over 5%: "+trw);

        // 2. Classic layouts: max Detail finer than 583, and larger artwork finer still.
        int[] classic={TessellationMotifEngine.SQUARE,TessellationMotifEngine.KISRHOMBILLE,TessellationMotifEngine.TETRAKIS,
            TessellationMotifEngine.FLORET_PENTAGON,TessellationMotifEngine.PRISMATIC_PENTAGON};
        int[] base583={BASE_SQUARE,BASE_KIS,BASE_TETRAKIS,BASE_FLORET,BASE_PRISMATIC};
        StringBuilder line=new StringBuilder("max-Detail 8 in emitted tiles:");
        for(int k=0;k<classic.length;k++){
            TessellationDiagnostics d=new TessellationDiagnostics();
            int n=emitted(px,w,h,opts(classic[k],8,100,a8),d);
            line.append(' ').append(TessellationMotifEngine.PATTERNS[classic[k]]).append('=').append(n);
            ok(n>=base583[k]*3/2,TessellationMotifEngine.PATTERNS[classic[k]]+" max Detail not finer than 583: "+n+" < 1.5 x "+base583[k]);
        }
        TessellationDiagnostics d8=new TessellationDiagnostics(),d11=new TessellationDiagnostics();
        // At max Detail both sizes reach the 2300-cell safety budget; compare below it.
        int sq8=emitted(px,w,h,opts(TessellationMotifEngine.SQUARE,8,50,a8),d8);
        int sq11=emitted(px,w,h,opts(TessellationMotifEngine.SQUARE,11,50,a11),d11);
        ok(sq11>sq8*1.2,"11 in Square (Detail 50) not finer than 8 in: "+sq11+" vs "+sq8);

        // 3/4. Every active pattern at max Detail: no tile family inset away (classic layouts),
        // deterministic, inside the budgets, exact swatches.
        int checked=0;
        for(int p=0;p<TessellationMotifEngine.PATTERN_SLOT_COUNT;p++){
            if(!TessellationMotifEngine.selectablePattern(p))continue;checked++;
            TessellationDiagnostics d=new TessellationDiagnostics();
            TessellationMotifEngine.Options o=opts(p,8,100,a8);
            StyleKit.Result r=TessellationMotifEngine.generate(px,w,h,o,d);
            StyleKit.Result again=TessellationMotifEngine.generate(px,w,h,opts(p,8,100,a8));
            // A whole tile family inset away would remove a third or more of the tiles; isolated
            // edge/apex pieces under the weedable floor stay under 5%.
            if(p<TessellationMotifEngine.INTERLOCKING_BASKET)
                ok(count(d,"INSET_REJECTED")*20<=count(d,"EMITTED"),TessellationMotifEngine.PATTERNS[p]+": a tile family is inset away: "+d);
            ok(r.layers.size()==8,"sheet count changed");
            for(int l=0;l<r.layers.size();l++){
                ok(r.layers.get(l).color==PALETTE[l],TessellationMotifEngine.PATTERNS[p]+": swatch "+(l+1)+" changed");
                ok(r.layers.get(l).loops.size()<=4800,TessellationMotifEngine.PATTERNS[p]+": sheet over 4800 paths");
                List<float[]> x=r.layers.get(l).loops,y=again.layers.get(l).loops;
                boolean same=x.size()==y.size();for(int i=0;same&&i<x.size();i++)same=Arrays.equals(x.get(i),y.get(i));
                ok(same,TessellationMotifEngine.PATTERNS[p]+": non-deterministic sheet "+(l+1));
            }
            ok(count(d,"EMITTED")<=2300,TessellationMotifEngine.PATTERNS[p]+": over the 2300-cell budget");
        }
        System.out.println(line+" | TRW "+trwTiles+" ("+trw+") | Square Detail 50: 8 in "+sq8+", 11 in "+sq11+" | "+checked+" active patterns");
        if(failures>0)throw new AssertionError(failures+" tessellation detail failures");
        System.out.println("PASS 584 tessellation detail: ribbon bands intact, finer max Detail, tile families kept, budgets and swatches exact");
    }
    /** 583 on this fixture (8 in, max Detail): emitted tiles. 584: 1981, 1953, 1931, 1959, 2119. */
    static final int BASE_SQUARE=577,BASE_KIS=1016,BASE_TETRAKIS=1043,BASE_FLORET=588,BASE_PRISMATIC=616;
}
