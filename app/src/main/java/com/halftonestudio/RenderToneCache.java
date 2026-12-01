package com.halftonestudio;

import java.lang.ref.WeakReference;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.function.Supplier;

/** Bounded immutable lighting results shared by Prepare and standard geometry.
 * Keys compare the exact effective inputs, not a rolling hash. Source arrays
 * are immutable editor snapshots; a weak identity key does not retain old photos.
 * The returned arrays are read-only by contract, just as the original pixels are.
 */
final class RenderToneCache {
    static final long DEFAULT_BYTES=16L*1024*1024;
    private final RenderPreparationCache<Key,int[]> entries;
    RenderToneCache(){this(DEFAULT_BYTES);}
    RenderToneCache(long budget){entries=new RenderPreparationCache<>(2,budget,a->4L*a.length);}
    private static final class Key {
        final WeakReference<int[]> source;
        final int identity,w,h;
        final long revision;
        final boolean draft;
        final String lighting;
        Key(int[] input,int w,int h,long revision,boolean draft,VinylEngine.Settings s){
            source=new WeakReference<>(input);
            identity=System.identityHashCode(input);
            this.w=w;this.h=h;this.revision=revision;this.draft=draft;
            StringBuilder b=new StringBuilder(96);
            b.append(s.levelsBlack).append('|').append(s.levelsWhite)
             .append('|').append(Float.floatToIntBits(s.exposureStops))
             .append('|').append(Float.floatToIntBits(s.photoContrast))
             .append('|').append(Float.floatToIntBits(s.levelsGamma))
             .append('|').append(Float.floatToIntBits(s.levelsShadows))
             .append('|').append(Float.floatToIntBits(s.levelsHighlights))
             .append('|').append(Float.floatToIntBits(s.edgePriority));
            if(s.snips!=null)for(SnipMask.Operation op:s.snips.operations()){
                b.append('|').append(op.kind).append(':').append(op.xy.length);
                for(float coordinate:op.xy)b.append(',').append(Float.floatToIntBits(coordinate));
            }
            lighting=b.toString();
        }
        @Override public int hashCode(){return Objects.hash(identity,w,h,revision,draft,lighting);}
        @Override public boolean equals(Object o){
            if(this==o)return true;
            if(!(o instanceof Key))return false;
            Key k=(Key)o;
            int[] owner=source.get();
            return owner!=null&&owner==k.source.get()&&w==k.w&&h==k.h&&revision==k.revision
                &&draft==k.draft&&lighting.equals(k.lighting);
        }
    }
    int[] prepare(int[] input,int w,int h,long revision,boolean draft,VinylEngine.Settings s){
        return prepare(input,w,h,revision,draft,s,()->TiledImageLevels.apply(input,w,h,s));
    }
    // The supplier overload also supports a deterministic in-flight invalidation test.
    int[] prepare(int[] input,int w,int h,long revision,boolean draft,VinylEngine.Settings s,Supplier<int[]> work){
        if(input==null||w<1||h<1||(long)w*h!=input.length)throw new IllegalArgumentException("Invalid lighting input");
        if(Thread.currentThread().isInterrupted())throw new CancellationException("Stale lighting");
        if(ImageLevels.isNeutral(s))return input;
        final long ticket=entries.generation();
        Key key=new Key(input,w,h,revision,draft,s);
        int[] hit=entries.get(key);
        if(hit!=null)return hit;
        int[] result=work.get();
        if(Thread.currentThread().isInterrupted())throw new CancellationException("Stale lighting");
        if(result==null||result.length!=input.length)throw new IllegalStateException("Invalid lighting result");
        entries.putIfCurrent(ticket,key,result);
        return result;
    }
    void clear(){entries.clear();}
    long retainedBytes(){return entries.retainedBytes();}
    int size(){return entries.size();}
}
