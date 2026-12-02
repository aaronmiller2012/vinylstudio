package com.halftonestudio;

/**
 * ASCII is a glyph *motif* in the ordinary CMYK/spot halftone screen.
 * The screen pipeline retains ownership of color coverage, screen rotation,
 * cell positions, Snips, channel ordering and physical export. This class only
 * selects and returns safe solid cut geometry for one physical footprint.
 */
public final class AsciiScreenMotif {
    private static final char[] SIMPLE={'.','-','|','/','\\','L','T','+'};
    private final int[] counts=new int[128];
    private char lastChoice;
    private float lastArea;
    private int lastRow=Integer.MIN_VALUE;
    private char previousInRow;

    static float clamp(float v,float low,float high){return Math.max(low,Math.min(high,v));}
    private static int hash(int row,int col,int glyph){
        int v=row*0x632be5ab^col*0x9e3779b9^glyph*0x85ebca6b;
        v^=v>>>16;v*=0x7feb352d;v^=v>>>15;return v;
    }
    public char lastSymbol(){return lastChoice;}
    /** Fraction of the physical motif footprint filled by the last chosen glyph. */
    public float lastCoverage(){return lastArea;}
    /** Only accepted, in-bounds glyphs contribute to frequency balancing. */
    public void accepted(int row){
        if(lastChoice!=0&&lastChoice<counts.length){
            counts[lastChoice]++;acceptedTotal++;
            if(row!=lastRow){lastRow=row;previousInRow=0;}
            previousInRow=lastChoice;
        }
    }
    // Build once per physical screen, then reuse exact normalized contours.
    private static final class Candidate {
        final char symbol;final VinylEngine.Shape shape;final float area,minScale,horizontal,vertical,diagonal;
        final boolean letter;
        Candidate(char symbol,VinylEngine.Shape shape,float area,float minScale,boolean letter,float h,float v,float d){
            this.symbol=symbol;this.shape=shape;this.area=area;this.minScale=minScale;this.letter=letter;
            horizontal=h;vertical=v;diagonal=d;
        }
    }
    private final java.util.ArrayList<Candidate> candidates=new java.util.ArrayList<>();
    private float cachedFootprint=-1,cachedMinimum=-1;
    private int acceptedTotal;
    private void catalog(float footprint,float minimum){
        if(cachedFootprint==footprint&&cachedMinimum==minimum)return;
        candidates.clear();cachedFootprint=footprint;cachedMinimum=minimum;
        for(char c:SIMPLE){
            float low=c=='+'||c=='T'||c=='L'||c=='/'||c=='\\'?2*minimum:minimum;
            if(footprint<low)continue;
            // Simple glyphs are built with several stroke widths, not just the cut minimum.
            for(float fraction:new float[]{0f,.16f,.26f,.36f}){
                float stroke=Math.max(minimum,footprint*fraction);
                if(stroke>footprint||((c=='+'||c=='T'||c=='L'||c=='/'||c=='\\')&&2*stroke>footprint))continue;
                if(fraction>0&&stroke==minimum)continue;
                if(c=='.'&&fraction>0)continue;
                VinylEngine.Shape shape=simpleShape(c,0,0,footprint,stroke);
                float area=(float)Math.abs(StyleKit.signedArea(shape.xy))/(footprint*footprint);
                candidates.add(new Candidate(c,shape,area,minimum/stroke,false,c=='-'?1:0,c=='|'?1:0,c=='/'||c=='\\'?1:0));
            }
        }
        for(AsciiVectorGlyphs.Glyph glyph:AsciiVectorGlyphs.all()){
            CancellationCheckpoint.check();
            if(!glyph.fits(footprint,minimum))continue;
            float previous=-1;
            for(float fraction:new float[]{0f,.12f,.19f,.27f,.36f}){
                float stroke=Math.min(footprint/glyph.minScale,Math.max(minimum,footprint*fraction));
                if(stroke<minimum-1e-5f||stroke==previous)continue;
                previous=stroke;
                VinylEngine.Shape shape=AsciiVectorGlyphs.shape(glyph,0,0,footprint,stroke);
                if(shape==null)continue;
                float area=AsciiVectorGlyphs.actualArea(glyph,footprint,stroke);
                candidates.add(new Candidate(glyph.letter,shape,area,Math.min(1f,minimum/stroke),true,glyph.horizontal,glyph.vertical,glyph.diagonal));
            }
        }
    }
    /** Match the actual opaque fill area; frequency and edge direction are secondary. */
    public VinylEngine.Shape choose(float x,float y,float footprint,float coverage,float minimumMm,
            float gx,float gy,int row,int col){
        lastChoice=0;lastArea=0;
        if(!Float.isFinite(footprint)||!Float.isFinite(minimumMm)||!Float.isFinite(coverage)||
                footprint<minimumMm||minimumMm<=0||coverage<=.012f)return null;
        catalog(footprint,minimumMm);
        float desired=clamp(coverage,0,1),strength=(float)Math.hypot(gx,gy);
        Candidate winner=null;float winnerScale=0,best=Float.POSITIVE_INFINITY;
        for(Candidate c:candidates){
            if(c.area<=0)continue;
            // A full square is a last-resort shadow punctuation mark. Preserve
            // recognizable glyphs throughout highlights and midtones.
            if(c.symbol=='.'&&desired>.27f&&desired<.68f)continue;
            float low=c.symbol=='.'?minimumMm/footprint:c.minScale;
            float scale=clamp((float)Math.sqrt(desired/c.area),low,1f);
            float actual=c.area*scale*scale;
            float score=Math.abs(actual-desired);
            // Extra closed paths require additional blade starts and weeding.
            // Keep this a bounded preference, never a substitute for area matching.
            int paths=c.shape.contours==null?1:c.shape.contours.length;
            score+=.0005f*Math.min(3,paths-1);
            if(!c.letter)score+=.025f;
            if(c.symbol=='.'&&desired>=.68f)score+=.035f;
            if(strength>.02f){
                float alignment=(Math.abs(gy)*c.horizontal+Math.abs(gx)*c.vertical+
                    .55f*(Math.abs(gx)+Math.abs(gy))*c.diagonal)/(strength+.0001f);
                score-=Math.min(.012f,.012f*alignment);
            }
            score+=.024f*counts[c.symbol]/Math.max(1f,acceptedTotal);
            if(row==lastRow&&c.symbol==previousInRow)score+=.012f;
            score+=(hash(row,col,c.symbol)&255)/255f*.012f;
            if(score<best){best=score;winner=c;winnerScale=scale;}
        }
        if(winner==null)return null;
        // Do not promote every barely visible highlight to a minimum-size mark.
        // The surrounding screen carries bounded residual to a neighboring cell.
        float actual=winner.area*winnerScale*winnerScale;
        if(actual>desired*2f&&desired<.12f)return null;
        float[][] src=winner.shape.contours;
        VinylEngine.Shape result;
        if(src==null)result=VinylEngine.Shape.polygon(placed(winner.shape.xy,x,y,winnerScale));
        else{
            float[][] rings=new float[src.length][];
            for(int i=0;i<rings.length;i++)rings[i]=placed(src[i],x,y,winnerScale);
            result=VinylEngine.Shape.compound(rings);
        }
        lastChoice=winner.symbol;lastArea=actual;
        return result;
    }
    private static float[] placed(float[] src,float x,float y,float scale){
        float[] out=new float[src.length];
        for(int i=0;i<src.length;i+=2){out[i]=x+src[i]*scale;out[i+1]=y+src[i+1]*scale;}
        return out;
    }
    private static VinylEngine.Shape simpleShape(char c,float cx,float cy,float size,float min){
        float r=size*.5f,t=min*.5f;
        switch(c){
            case '.':return VinylEngine.Shape.polygon(cx-r,cy-r,cx+r,cy-r,cx+r,cy+r,cx-r,cy+r);
            case '-':return VinylEngine.Shape.polygon(cx-r,cy-t,cx+r,cy-t,cx+r,cy+t,cx-r,cy+t);
            case '|':return VinylEngine.Shape.polygon(cx-t,cy-r,cx+t,cy-r,cx+t,cy+r,cx-t,cy+r);
            case '/':case '\\':{
                // Offset the bar by +/-t along its true normal. The previous
                // fixed (+1,+1) offset was parallel to '\\', collapsing that
                // glyph into a zero-width sliver the cutter cannot use.
                float q=(r-t)*.70710678f,dx=c=='/'?q:-q;
                float ax=cx-dx,ay=cy+q,bx=cx+dx,by=cy-q;
                float len=(float)Math.hypot(bx-ax,by-ay);
                float nx=len>0?-(by-ay)/len*t:t,ny=len>0?(bx-ax)/len*t:0f;
                return VinylEngine.Shape.polygon(ax+nx,ay+ny,bx+nx,by+ny,bx-nx,by-ny,ax-nx,ay-ny);
            }
            case '+':return VinylEngine.Shape.polygon(cx-t,cy-r,cx+t,cy-r,cx+t,cy-t,cx+r,cy-t,
                        cx+r,cy+t,cx+t,cy+t,cx+t,cy+r,cx-t,cy+r,cx-t,cy+t,cx-r,cy+t,cx-r,cy-t,cx-t,cy-t);
            case 'L':return VinylEngine.Shape.polygon(cx-r,cy-r,cx-r+min,cy-r,cx-r+min,cy+r-min,
                        cx+r,cy+r-min,cx+r,cy+r,cx-r,cy+r);
            case 'T':return VinylEngine.Shape.polygon(cx-r,cy-r,cx+r,cy-r,cx+r,cy-r+min,
                        cx+t,cy-r+min,cx+t,cy+r,cx-t,cy+r,cx-t,cy-r+min,cx-r,cy-r+min);
            default:return null;
        }
    }
}
