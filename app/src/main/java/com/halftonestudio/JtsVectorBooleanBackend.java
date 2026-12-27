package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.geom.util.GeometryFixer;
import org.locationtech.jts.operation.overlayng.OverlayNG;
import org.locationtech.jts.operation.overlayng.UnaryUnionNG;

/** Fixed-precision snap-rounded vector operations. The identical pure-Java
 * backend is used by Android and the mandatory NAS regression, rather than
 * comparing unrelated platform-specific floating point implementations. */
class JtsVectorBooleanBackend implements VectorBooleanEngine.Backend {
    // Binary 1/1024 mm grid is exactly representable by float across <2000mm.
    private static final PrecisionModel PM=new PrecisionModel(1024.0);
    private static final GeometryFactory FACTORY=new GeometryFactory(PM);
    private static final Geometry EMPTY=FACTORY.createPolygon();
    /** Cut conditioning runs in floating precision and is snapped to PM once at the end:
     *  fixed-precision snap rounding on every intermediate buffer/overlay dominated the
     *  allocation of final Prismatic renders (Braided Flow 11 in: 9.7 -> 5.5 GB allocated,
     *  7.4 -> 5.3 s on the host). */
    private static final GeometryFactory FLOAT_FACTORY=new GeometryFactory(new PrecisionModel());
    private static LinearRing ring(float[] xy){
        ArrayList<Coordinate> points=new ArrayList<>(xy.length/2+1);
        for(int i=0;i<xy.length;i+=2){
            CancellationCheckpoint.check();
            Coordinate p=new Coordinate(xy[i],xy[i+1]);PM.makePrecise(p);
            if(points.isEmpty()||!p.equals2D(points.get(points.size()-1)))points.add(p);
        }
        if(points.size()>1&&points.get(0).equals2D(points.get(points.size()-1)))points.remove(points.size()-1);
        if(points.size()<3)return FACTORY.createLinearRing();
        points.add(points.get(0).copy());return FACTORY.createLinearRing(points.toArray(new Coordinate[0]));
    }
    @Override public Object path(float[][] loops){
        LinearRing shell=ring(loops[0]);if(shell.isEmpty())return EMPTY;
        ArrayList<LinearRing> holes=new ArrayList<>(Math.max(0,loops.length-1));
        for(int i=1;i<loops.length;i++){LinearRing hole=ring(loops[i]);if(!hole.isEmpty())holes.add(hole);}
        Polygon p=FACTORY.createPolygon(shell,holes.toArray(new LinearRing[0]));
        return p.isValid()?p:polygonal(GeometryFixer.fix(p));
    }
    @Override public Object clipPath(float[][] contours){
        Geometry[] g=new Geometry[contours.length];
        for(int i=0;i<g.length;i++)g[i]=(Geometry)path(new float[][]{contours[i]});
        return xor(g,0,g.length);
    }
    private Geometry xor(Geometry[] g,int a,int z){
        CancellationCheckpoint.check();if(z==a)return EMPTY;if(z-a==1)return g[a];
        Arrays.sort(g,a,z,Comparator.comparingDouble(p->p.getEnvelopeInternal().getMinX()));
        int mid=a+(z-a)/2;Geometry l=xor(g,a,mid),r=xor(g,mid,z);
        if(l.isEmpty())return r;if(r.isEmpty())return l;
        // Both inputs have already been snapped onto the same grid.
        if(!l.getEnvelopeInternal().intersects(r.getEnvelopeInternal()))return append(l,r);
        return polygonal(OverlayNG.overlay(l,r,OverlayNG.SYMDIFFERENCE,PM));
    }
    @Override public Object batch(VectorBooleanEngine.Motif[] motifs,int lo,int hi){
        ArrayList<Geometry> input=new ArrayList<>(hi-lo);
        for(int i=lo;i<hi;i++){
            CancellationCheckpoint.check();Geometry p=(Geometry)path(motifs[i].loops);
            if(!p.isEmpty())input.add(p);
        }
        return input.isEmpty()?EMPTY:polygonal(UnaryUnionNG.union(input,FACTORY,PM));
    }
    @Override public Object combine(Object a,Object b,boolean disjoint){
        CancellationCheckpoint.check();Geometry l=(Geometry)a,r=(Geometry)b;
        if(l.isEmpty())return r;if(r.isEmpty())return l;
        return disjoint?append(l,r):polygonal(OverlayNG.overlay(l,r,OverlayNG.UNION,PM));
    }
    @Override public Object intersect(Object a,Object b){
        CancellationCheckpoint.check();Geometry l=(Geometry)a,r=(Geometry)b;
        if(l.isEmpty()||r.isEmpty())return EMPTY;
        Geometry result=polygonal(OverlayNG.overlay(l,r,OverlayNG.INTERSECTION,PM));
        if(!result.isValid())throw new IllegalStateException("Invalid vector Boolean sheet; reduce Detail");
        return result;
    }
    /** 596: a conditioned sheet was already trimmed to the Snip; only pieces that reach its outline are trimmed again. */
    @Override public Object intersectTrimmed(Object a,Object b){
        Geometry l=(Geometry)a,r=(Geometry)b;
        if(l.isEmpty()||r.isEmpty())return EMPTY;
        org.locationtech.jts.geom.prep.PreparedGeometry snip=org.locationtech.jts.geom.prep.PreparedGeometryFactory.prepare(r);
        ArrayList<Polygon> all=new ArrayList<>(),inside=new ArrayList<>(),edge=new ArrayList<>();collect(l,all);
        for(Polygon p:all){CancellationCheckpoint.check();(snip.covers(p)?inside:edge).add(p);}
        // Trimming only removes vinyl, so the untouched pieces stay clear of the trimmed ones.
        if(!edge.isEmpty())collect((Geometry)intersect(build(edge),r),inside);
        Geometry result=build(inside);
        // A trimmed corner can round onto an untouched neighbour when conditioning fell back to the
        // unpolished sheet. Trimming the whole sheet re-nodes both pieces.
        return result.isValid()?result:intersect(a,b);
    }
    /** Eliminate microscopic standalone cut work before clipping the Snip.
     * Filling a tiny hole can absorb a nested island; union again only when
     * something was actually changed so overlapping contours never escape. */
    @Override public Object removeMicroFragments(Object shape,float minVinylArea,float minWasteArea){
        Geometry g=(Geometry)shape;ArrayList<Polygon> polys=new ArrayList<>();collect(g,polys);
        ArrayList<Geometry> kept=new ArrayList<>(polys.size());boolean changed=false;
        for(Polygon p:polys){
            CancellationCheckpoint.check();
            if(p.getArea()<minVinylArea){changed=true;continue;}
            ArrayList<LinearRing> holes=new ArrayList<>(p.getNumInteriorRing());boolean removed=false;
            for(int i=0;i<p.getNumInteriorRing();i++){
                LinearRing h=p.getInteriorRingN(i);
                if(FACTORY.createPolygon(h).getArea()<minWasteArea){removed=true;changed=true;}else holes.add(h);
            }
            kept.add(removed?FACTORY.createPolygon(p.getExteriorRing(),holes.toArray(new LinearRing[0])):p);
        }
        if(!changed)return g;if(kept.isEmpty())return EMPTY;
        return polygonal(UnaryUnionNG.union(kept,FACTORY,PM));
    }
    /** Conditioned-path variant of {@link #removeMicroFragments}: the same polygons are dropped
     * and the same holes filled, but the whole sheet is never re-unioned. The input is a valid
     * polygonal Boolean result, so its polygons are interior-disjoint; filling a hole of P can
     * only swallow whole polygons that lie inside that hole (union(P_filled, island)==P_filled),
     * so those are dropped by an STRtree-assisted cover test and every other polygon is passed
     * through as the same immutable object. Hole areas are measured on the ring (no temporary
     * polygons). Geometry is equal to the shared implementation; vertex/ring order may differ,
     * which is why the pinned (unconditioned) path keeps the original. */
    @Override public Object removeMicroFragmentsLocal(Object shape,float minVinylArea,float minWasteArea){
        Geometry g=(Geometry)shape;ArrayList<Polygon> polys=new ArrayList<>();collect(g,polys);
        int n=polys.size();Polygon[] out=new Polygon[n];boolean changed=false;
        ArrayList<Polygon> filledHoles=null;ArrayList<Integer> filledOwner=null;
        for(int k=0;k<n;k++){
            Polygon p=polys.get(k);CancellationCheckpoint.check();
            if(p.getArea()<minVinylArea){changed=true;continue;}
            int holes=p.getNumInteriorRing();ArrayList<LinearRing> keep=null;
            for(int i=0;i<holes;i++){
                LinearRing h=p.getInteriorRingN(i);
                if(Math.abs(org.locationtech.jts.algorithm.Area.ofRing(h.getCoordinateSequence()))<minWasteArea){
                    if(keep==null){keep=new ArrayList<>(holes);for(int j=0;j<i;j++)keep.add(p.getInteriorRingN(j));}
                    if(filledHoles==null){filledHoles=new ArrayList<>();filledOwner=new ArrayList<>();}
                    filledHoles.add(p.getFactory().createPolygon(h));filledOwner.add(k);changed=true;
                }else if(keep!=null)keep.add(h);
            }
            out[k]=keep==null?p:p.getFactory().createPolygon(p.getExteriorRing(),keep.toArray(new LinearRing[0]));
        }
        if(!changed)return g;
        if(filledHoles!=null){
            org.locationtech.jts.index.strtree.STRtree index=new org.locationtech.jts.index.strtree.STRtree();
            for(int k=0;k<n;k++)if(out[k]!=null)index.insert(polys.get(k).getEnvelopeInternal(),k);
            for(int f=0;f<filledHoles.size();f++){
                Polygon hole=filledHoles.get(f);int owner=filledOwner.get(f);
                for(Object o:index.query(hole.getEnvelopeInternal())){
                    int k=(Integer)o;if(k==owner||out[k]==null)continue;
                    CancellationCheckpoint.check();
                    if(hole.covers(polys.get(k)))out[k]=null;
                }
            }
        }
        ArrayList<Polygon> kept=new ArrayList<>(n);for(Polygon p:out)if(p!=null)kept.add(p);
        return build(kept);
    }
    /** 587: the opening (by halfGap) of each candidate hole of p (EMPTY when none of it survives).
     * All candidates are opened in one buffer pass: a polygon's holes are disjoint and separated by
     * vinyl, so no gap-wide disk spans two of them and the batch opening is the union of the per-hole
     * openings (one pass instead of thousands of tiny ones). Per hole again if the batch fails. The kept
     * part sits OPEN_INSET (3 um) inside the hole outline: far below any cutter resolution. */
    static final float OPEN_INSET=.003f;
    private static Geometry[] openHoles(Polygon p,boolean[] candidate,float halfGap){
        int holes=p.getNumInteriorRing();Geometry[] res=new Geometry[holes];
        ArrayList<Polygon> hp=new ArrayList<>();ArrayList<Integer> at=new ArrayList<>();
        for(int i=0;i<holes;i++)if(candidate[i]){hp.add(p.getFactory().createPolygon(p.getInteriorRingN(i)));at.add(i);}
        if(hp.isEmpty())return res;
        try{
            Geometry all=p.getFactory().createMultiPolygon(hp.toArray(new Polygon[0]));
            // Dilating by OPEN_INSET less than the erosion keeps every opened part strictly inside its
            // hole (past the 1/1024 mm grid rounding), so no overlay is needed to clip it.
            Geometry open=polygonal(polygonal(all.buffer(-halfGap,4)).buffer(halfGap-OPEN_INSET,4));
            ArrayList<Polygon> parts=new ArrayList<>();collect(open,parts);
            org.locationtech.jts.index.strtree.STRtree index=new org.locationtech.jts.index.strtree.STRtree();
            for(int j=0;j<hp.size();j++)index.insert(hp.get(j).getEnvelopeInternal(),j);
            ArrayList<ArrayList<Polygon>> per=new ArrayList<>();for(int j=0;j<hp.size();j++)per.add(null);
            for(Polygon part:parts){
                if(part.getArea()<=0)continue;
                org.locationtech.jts.geom.Coordinate c=part.getInteriorPoint().getCoordinate();int owner=-1;
                for(Object o:index.query(new org.locationtech.jts.geom.Envelope(c))){
                    int j=(Integer)o;
                    if(org.locationtech.jts.algorithm.RayCrossingCounter.locatePointInRing(c,hp.get(j).getExteriorRing().getCoordinateSequence())
                       !=org.locationtech.jts.geom.Location.EXTERIOR){owner=j;break;}
                }
                if(owner<0)throw new IllegalStateException("opened part outside every hole");
                if(per.get(owner)==null)per.set(owner,new ArrayList<>());
                per.get(owner).add(part);
            }
            for(int j=0;j<hp.size();j++)res[at.get(j)]=per.get(j)==null?EMPTY:build(per.get(j));
        }catch(RuntimeException batch){
            if(batch instanceof java.util.concurrent.CancellationException)throw batch;
            for(int j=0;j<hp.size();j++){
                Polygon h=hp.get(j);
                res[at.get(j)]=polygonal(h.buffer(-halfGap,4).buffer(halfGap,4).intersection(h));
            }
        }
        return res;
    }
    @Override public Object fillNarrowHoles(Object shape,float halfGap){
        Geometry g=(Geometry)shape;ArrayList<Polygon> polys=new ArrayList<>();collect(g,polys);
        int n=polys.size();Polygon[] out=new Polygon[n];boolean changed=false;
        ArrayList<Polygon> filledHoles=null;ArrayList<Integer> filledOwner=null;
        java.util.HashMap<Integer,Geometry> filledCore=null; // 587: horned hole index -> its kept core
        final double maxArea=Math.PI*halfGap*halfGap*400; // a hole this large is never entirely sub-gap here
        for(int k=0;k<n;k++){
            Polygon p=polys.get(k);CancellationCheckpoint.check();
            int holes=p.getNumInteriorRing();ArrayList<LinearRing> keep=null;
            boolean[] narrowAt=new boolean[holes],candidate=new boolean[holes];
            for(int i=0;i<holes;i++){
                LinearRing h=p.getInteriorRingN(i);
                double area=Math.abs(org.locationtech.jts.algorithm.Area.ofRing(h.getCoordinateSequence()));
                if(area<maxArea){
                    // The hole lies in a strip as wide as its convex hull's minimum width (rotating
                    // calipers). Narrower than the gap: no weedable disk fits anywhere in the hole.
                    narrowAt[i]=new org.locationtech.jts.algorithm.MinimumDiameter(h).getLength()<2*halfGap;
                    candidate[i]=!narrowAt[i];
                }
            }
            // 587: a hole that is not narrow throughout can still end in horns narrower than the
            // gap (Chainmail: where a ring crosses its neighbour's hole). Keep the part of the hole
            // a gap-wide disk can reach (its opening, never larger than the hole) and fill the rest.
            Geometry[] opened=openHoles(p,candidate,halfGap);
            for(int i=0;i<holes;i++){
                LinearRing h=p.getInteriorRingN(i);
                boolean narrow=narrowAt[i];
                Polygon core=null;
                if(candidate[i]){
                    Polygon hp=p.getFactory().createPolygon(h);
                    Geometry open=opened[i];
                    // Unchanged but for the inset: the hole has no horn and keeps its exact outline.
                    double area=hp.getArea(),inset=area-h.getLength()*OPEN_INSET;
                    if(open.isEmpty())narrow=true;
                    else if(open.getArea()<inset*.999){
                        ArrayList<Polygon> parts=new ArrayList<>();collect(open,parts);
                        if(keep==null){keep=new ArrayList<>(holes);for(int j=0;j<i;j++)keep.add(p.getInteriorRingN(j));}
                        for(Polygon part:parts)if(part.getArea()>0)keep.add(p.getFactory().createLinearRing(part.getExteriorRing().getCoordinateSequence()));
                        // Its horns are filled: a piece inside the hole but clear of the core lies in one.
                        if(filledHoles==null){filledHoles=new ArrayList<>();filledOwner=new ArrayList<>();}
                        if(filledCore==null)filledCore=new java.util.HashMap<>();
                        filledCore.put(filledHoles.size(),open);filledHoles.add(hp);filledOwner.add(k);
                        changed=true;core=hp;
                    }
                }
                if(narrow){
                    if(keep==null){keep=new ArrayList<>(holes);for(int j=0;j<i;j++)keep.add(p.getInteriorRingN(j));}
                    if(filledHoles==null){filledHoles=new ArrayList<>();filledOwner=new ArrayList<>();}
                    filledHoles.add(p.getFactory().createPolygon(h));filledOwner.add(k);changed=true;
                }else if(core==null&&keep!=null)keep.add(h);
            }
            out[k]=keep==null?p:p.getFactory().createPolygon(p.getExteriorRing(),keep.toArray(new LinearRing[0]));
        }
        if(!changed)return g;
        if(filledHoles!=null){
            org.locationtech.jts.index.strtree.STRtree index=new org.locationtech.jts.index.strtree.STRtree();
            for(int k=0;k<n;k++)if(out[k]!=null)index.insert(polys.get(k).getEnvelopeInternal(),k);
            for(int f=0;f<filledHoles.size();f++){
                Polygon hole=filledHoles.get(f);int owner=filledOwner.get(f);
                for(Object o:index.query(hole.getEnvelopeInternal())){
                    int k=(Integer)o;if(k==owner||out[k]==null)continue;
                    CancellationCheckpoint.check();
                    Geometry keptCore=filledCore==null?null:filledCore.get(f);
                    if(hole.covers(polys.get(k))&&(keptCore==null||!keptCore.intersects(polys.get(k))))out[k]=null;
                }
            }
        }
        ArrayList<Polygon> kept=new ArrayList<>(n);for(Polygon p:out)if(p!=null)kept.add(p);
        return build(kept);
    }
    @Override public Object cutCondition(Object shape,Object clip,float closeR,float openR,float tolerance){
        return cutCondition(shape,clip,closeR,openR,tolerance,false);
    }
    @Override public Object cutConditionLocal(Object shape,Object clip,float closeR,float openR,float tolerance){
        return cutCondition(shape,clip,closeR,openR,tolerance,true);
    }
    private Object cutCondition(Object shape,Object clip,float closeR,float openR,float tolerance,boolean local){
        Geometry g=(Geometry)shape;if(g.isEmpty())return g;
        // Internal morphology tolerates coarser arcs than export curves: the 0.03 mm
        // radius margins absorb up to ~0.02 mm flattening, and vertices stay bounded.
        try{return condition(g,(Geometry)clip,closeR,openR,Math.max(tolerance,.018f),local);}
        catch(RuntimeException topology){
            if(topology instanceof java.util.concurrent.CancellationException)throw topology;
            CONDITION_FALLBACKS.incrementAndGet();
            // Never fail an artwork because the optional polish failed: keep the
            // exact Boolean sheet. Export inspection still reports any finding.
            if(!g.getPrecisionModel().isFloating())return g;
            try{return snapped(g);}
            catch(RuntimeException unsnappable){
                if(unsnappable instanceof java.util.concurrent.CancellationException)throw unsnappable;
                return polygonal(UnaryUnionNG.union(java.util.Collections.singletonList(g),FACTORY,PM)); // full snap-rounding
            }
        }
    }
    private Geometry condition(Geometry g,Geometry clip,float closeR,float openR,float tolerance,boolean local){
        CancellationCheckpoint.check();
        g=FLOAT_FACTORY.createGeometry(g);clip=FLOAT_FACTORY.createGeometry(clip);
        Geometry out=g;
        if(closeR>0){
            out=buffer(buffer(out,closeR,tolerance),-closeR,tolerance);
            // Closing is extensive: re-impose the Snip, including its holes.
            out=overlay(out,clip,OverlayNG.INTERSECTION);
        }
        CancellationCheckpoint.check();
        if(openR>0&&!out.isEmpty())out=buffer(buffer(out,-openR,tolerance),openR,tolerance);
        // Convex ends that nearly touch cannot be bridged at cut width (the bridge
        // would be a sliver, which the opening just removed again). Separate them
        // instead: waste channels narrower than 2*closeR are the parts of a band
        // around the vinyl that a closeR disk cannot enter; carve vinyl back from them.
        if(closeR>0&&!out.isEmpty()){
            CancellationCheckpoint.check();
            // The probe is slightly smaller than the closing radius, so concave
            // corners the closing already rounded (radius closeR) are not "thin".
            // A closing fills exactly the waste a probe disk cannot enter.
            float probe=Math.max(tolerance,closeR-.025f);
            // A carve can move the narrowest point of a saddle sideways, so separation
            // repeats (at most 3 passes). Later passes only examine the pieces next to the
            // previous carve: carving removes vinyl, so a new sub-gap channel can only
            // appear between pieces the carve reached.
            if(local){
            // 596: buffering the whole sheet for this took most of the conditioning time although only a few
            // spots are ever thin. A channel is thin exactly where the probe disk, laid against the outline
            // from the waste side, runs into another part of the outline, so ask that first (cheap) and
            // buffer only the neighbourhood of those spots.
            ProbeCells core=ProbeCells.blocked(out,probe,2*closeR);
            for(int pass=0;pass<3&&!core.isEmpty();pass++){
                CancellationCheckpoint.check();
                Geometry window=core.grown(1).geometry(),region=overlay(out,window,OverlayNG.INTERSECTION);
                if(region.isEmpty())break;
                Geometry filled=buffer(buffer(region,probe,tolerance),-probe,tolerance);
                // Discard only arc-flattening slivers (thinner than the tolerance), judged by
                // thickness, not area: a near-touch where two ribbons meet corner to corner
                // leaves a tiny-area saddle that is still a sub-gap channel and must be carved.
                Geometry thin=removeSlivers(core.touching(overlay(filled,region,OverlayNG.DIFFERENCE)),tolerance*.5);
                if(thin.isEmpty())break;
                Geometry carve=buffer(thin,closeR,tolerance);
                out=overlay(out,carve,OverlayNG.DIFFERENCE);
                if(openR>0&&!out.isEmpty())out=reopenNear(out,carve,openR,tolerance);
                core=ProbeCells.blocked(out,probe,2*closeR);
            }
            }else{
            Geometry region=out;
            for(int pass=0;pass<3&&!region.isEmpty();pass++){
                CancellationCheckpoint.check();
                Geometry filled=buffer(buffer(region,probe,tolerance),-probe,tolerance);
                // Discard only arc-flattening slivers (thinner than the tolerance), judged by
                // thickness, not area: a near-touch where two ribbons meet corner to corner
                // leaves a tiny-area saddle that is still a sub-gap channel and must be carved.
                Geometry thin=removeSlivers(overlay(filled,region,OverlayNG.DIFFERENCE),tolerance*.5);
                if(thin.isEmpty())break;
                Geometry carve=buffer(thin,closeR,tolerance);
                out=overlay(out,carve,OverlayNG.DIFFERENCE);
                if(openR>0&&!out.isEmpty())out=reopenNear(out,carve,openR,tolerance);
                region=near(out,carve,2*closeR+openR+tolerance);
            }
            }
        }
        if(out.isEmpty())return EMPTY;
        // One snap to the export grid; snapping can create self-touching rings, so
        // validate after it, then hand back a geometry of the fixed-precision factory.
        return snapped(out);
    }
    private static Geometry snapped(Geometry g){
        // Rounding each vertex is enough almost always; re-node the sheet only when that made an outline touch itself.
        Geometry quick=polygonal(org.locationtech.jts.precision.GeometryPrecisionReducer.reducePointwise(g,PM));
        if(!quick.isEmpty()&&quick.isValid())return polygonal(FACTORY.createGeometry(quick));
        g=FACTORY.createGeometry(org.locationtech.jts.precision.GeometryPrecisionReducer.reduce(g,PM));
        if(!g.isValid())g=polygonal(GeometryFixer.fix(g));
        return polygonal(g);
    }
    private static final JtsVectorBooleanBackend UNSNAPPED=new JtsVectorBooleanBackend(){
        @Override public VectorBooleanEngine.Backend unsnapped(){return this;}
        @Override public Object path(float[][] loops){return FLOAT_FACTORY.createGeometry((Geometry)super.path(loops));}
        @Override public Object batch(VectorBooleanEngine.Motif[] motifs,int lo,int hi){
            ArrayList<Geometry> input=new ArrayList<>(hi-lo);
            for(int i=lo;i<hi;i++){
                CancellationCheckpoint.check();Geometry p=(Geometry)path(motifs[i].loops);
                if(!p.isEmpty())input.add(p);
            }
            return input.isEmpty()?EMPTY:polygonal(org.locationtech.jts.operation.overlayng.OverlayNGRobust.union(input,FLOAT_FACTORY));
        }
        @Override public Object combine(Object a,Object b,boolean disjoint){
            CancellationCheckpoint.check();Geometry l=(Geometry)a,r=(Geometry)b;
            if(l.isEmpty())return r;if(r.isEmpty())return l;
            return disjoint?append(l,r):polygonal(org.locationtech.jts.operation.overlayng.OverlayNGRobust.overlay(l,r,OverlayNG.UNION));
        }
        @Override public Object intersect(Object a,Object b){
            CancellationCheckpoint.check();Geometry l=(Geometry)a,r=FLOAT_FACTORY.createGeometry((Geometry)b);
            if(l.isEmpty()||r.isEmpty())return EMPTY;
            return polygonal(org.locationtech.jts.operation.overlayng.OverlayNGRobust.overlay(l,r,OverlayNG.INTERSECTION));
        }
    };
    @Override public VectorBooleanEngine.Backend unsnapped(){return UNSNAPPED;}
    /** Only the warning-centred core is replaced. Halo supplies the neighbouring
     * geometry needed by buffering; the final intersection protects Snip holes.
     * A single batch of masks avoids buffering the entire large sheet per defect. */
    @Override public ArrayList<float[]> localizedCondition(Object shape,Object clip,java.util.List<float[]> raw,
            java.util.List<float[]> windows,float closeR,float openR,float tolerance){
        if(windows.isEmpty())return null;
        Geometry source=(Geometry)shape,snip=(Geometry)clip;
        // Closing/opening plus up to three carving iterations can propagate beyond
        // one radius. Use a conservative halo; the full-sheet inspector remains authoritative.
        double halo=8.0*(closeR+openR)+.1;
        ArrayList<Geometry> cores=new ArrayList<>(),halos=new ArrayList<>();
        for(float[] r:windows){
            CancellationCheckpoint.check();
            org.locationtech.jts.geom.Envelope core=new org.locationtech.jts.geom.Envelope(r[0],r[2],r[1],r[3]);
            org.locationtech.jts.geom.Envelope expanded=new org.locationtech.jts.geom.Envelope(core);expanded.expandBy(halo);
            cores.add(FACTORY.toGeometry(core));halos.add(FACTORY.toGeometry(expanded));
        }
        Geometry core=polygonal(UnaryUnionNG.union(cores,FACTORY,PM));
        Geometry region=polygonal(UnaryUnionNG.union(halos,FACTORY,PM));
        if(region.getArea()>.30*snip.getEnvelopeInternal().getArea())return null;
        Geometry local=intersectGeometry(source,region);
        if(local.isEmpty()||local.getNumPoints()>60000)return null;
        Geometry localClip=intersectGeometry(snip,region);
        Geometry fixed=condition(local,localClip,closeR,openR,Math.max(tolerance,.018f),false);
        CancellationCheckpoint.check();
        Geometry patch=intersectGeometry(fixed,core);
        Geometry outside=overlay(source,core,OverlayNG.DIFFERENCE);
        Geometry combined=outside.isEmpty()?patch:patch.isEmpty()?outside:overlay(outside,patch,OverlayNG.UNION);
        combined=intersectGeometry(combined,snip);
        if(!combined.isValid())return null;
        return contours(combined);
    }
    private static Geometry intersectGeometry(Geometry a,Geometry b){
        return a.isEmpty()||b.isEmpty()?EMPTY:overlay(a,b,OverlayNG.INTERSECTION);
    }
    /** Re-opens only the pieces the carve touched. Opening is idempotent and acts on each
     *  disjoint piece separately, so pieces the carve cannot have reached are already open;
     *  re-buffering the whole sheet repeated two full-sheet buffers for a few local changes. */
    private static Geometry reopenNear(Geometry out,Geometry carve,float openR,float tolerance){
        ArrayList<Polygon> keep=new ArrayList<>(),touched=new ArrayList<>();
        split(out,carve,openR+tolerance,touched,keep);
        if(touched.isEmpty())return out;
        CancellationCheckpoint.check();
        collect(buffer(buffer(build(touched),-openR,tolerance),openR,tolerance),keep);
        return build(keep);
    }
    /** Coarse grid cells marking where a sheet has to be probed for sub-gap channels. */
    private static final class ProbeCells {
        final double size;final java.util.HashSet<Long> cells=new java.util.HashSet<>();
        ProbeCells(double size){this.size=size;}
        boolean isEmpty(){return cells.isEmpty();}
        private static long key(long x,long y){return (x<<32)^(y&0xffffffffL);}
        private void mark(double x0,double y0,double x1,double y1){
            for(long y=(long)Math.floor(y0/size);y<=(long)Math.floor(y1/size);y++)
                for(long x=(long)Math.floor(x0/size);x<=(long)Math.floor(x1/size);x++)cells.add(key(x,y));
        }
        /** Contact depth that still counts as free: below the inspector's reach, above arc-flattening noise. */
        static final double SLACK=.008;
        /** Cells around every outline spot where a disk of radius {@code r} touching it from the waste side does not fit. */
        static ProbeCells blocked(Geometry g,double r,double size){
            ProbeCells out=new ProbeCells(size);OutlineIndex index=new OutlineIndex(g,r);
            ArrayList<Polygon> all=new ArrayList<>();collect(g,all);
            for(Polygon p:all){
                CancellationCheckpoint.check();
                out.blocked(p.getExteriorRing(),false,index,r);
                for(int i=0;i<p.getNumInteriorRing();i++)out.blocked(p.getInteriorRingN(i),true,index,r);
            }
            return out;
        }
        private void blocked(LinearRing line,boolean hole,OutlineIndex index,double r){
            Coordinate[] ring=line.getCoordinates();
            // Waste lies outside a shell and inside a hole.
            double side=org.locationtech.jts.algorithm.Area.ofRingSigned(ring)>0==hole?-1:1; // positive area = clockwise
            for(int i=1;i<ring.length;i++){
                if((i&255)==0)CancellationCheckpoint.check();
                double dx=ring[i].x-ring[i-1].x,dy=ring[i].y-ring[i-1].y,len=Math.sqrt(dx*dx+dy*dy);
                if(len==0)continue;
                double nx=-dy/len*side,ny=dx/len*side;
                int n=Math.max(1,(int)Math.ceil(len/(r*.4)));
                for(int k=0;k<n;k++){
                    double t=(k+.5)/n,x=ring[i-1].x+dx*t,y=ring[i-1].y+dy*t;
                    if(index.within(x+nx*r,y+ny*r,r-SLACK))mark(x-size,y-size,x+size,y+size);
                }
            }
        }
        ProbeCells grown(int by){
            ProbeCells out=new ProbeCells(size);
            for(long c:cells)for(int dy=-by;dy<=by;dy++)for(int dx=-by;dx<=by;dx++)out.cells.add(key((c>>32)+dx,(int)c+dy));
            return out;
        }
        /** The marked cells as rectangles, one per horizontal run, merged. */
        Geometry geometry(){
            java.util.TreeMap<Integer,java.util.TreeSet<Integer>> rows=new java.util.TreeMap<>();
            for(long c:cells)rows.computeIfAbsent((int)c,k->new java.util.TreeSet<>()).add((int)(c>>32));
            ArrayList<Geometry> runs=new ArrayList<>();
            for(java.util.Map.Entry<Integer,java.util.TreeSet<Integer>> row:rows.entrySet()){
                Integer from=null,last=null;
                for(Integer x:row.getValue()){
                    if(last!=null&&x!=last+1){runs.add(run(from,last,row.getKey()));from=null;}
                    if(from==null)from=x;last=x;
                }
                runs.add(run(from,last,row.getKey()));
            }
            return polygonal(UnaryUnionNG.union(runs,FLOAT_FACTORY,FLOAT_FACTORY.getPrecisionModel()));
        }
        private Geometry run(int x0,int x1,int y){
            return FLOAT_FACTORY.toGeometry(new org.locationtech.jts.geom.Envelope(x0*size,(x1+1)*size,y*size,(y+1)*size));
        }
        /** Drops the pieces that lie in the halo only: there the cut window edge is not a real outline. */
        Geometry touching(Geometry g){
            ArrayList<Polygon> all=new ArrayList<>(),keep=new ArrayList<>();collect(g,all);
            for(Polygon p:all)for(Coordinate c:p.getExteriorRing().getCoordinates())
                if(cells.contains(key((long)Math.floor(c.x/size),(long)Math.floor(c.y/size)))){keep.add(p);break;}
            return build(keep);
        }
    }
    /** Outline segments on a coarse grid, for "is the outline within reach of this point" questions. */
    private static final class OutlineIndex {
        static final double CELL=.4;
        private final int x0,y0,nx,ny;private final int[] head;
        private int[] next=new int[4096],segment=new int[4096];private int links;
        private double[] xy=new double[8192];private int segments;private final double pad;
        /** Answers {@link #within} for any reach up to {@code pad}. */
        OutlineIndex(Geometry g,double pad){
            this.pad=pad;org.locationtech.jts.geom.Envelope e=g.getEnvelopeInternal();
            x0=(int)Math.floor((e.getMinX()-pad)/CELL);y0=(int)Math.floor((e.getMinY()-pad)/CELL);
            nx=(int)Math.floor((e.getMaxX()+pad)/CELL)-x0+1;ny=(int)Math.floor((e.getMaxY()+pad)/CELL)-y0+1;
            head=new int[Math.multiplyExact(nx,ny)];Arrays.fill(head,-1);
            ArrayList<Polygon> all=new ArrayList<>();collect(g,all);
            for(Polygon p:all){add(p.getExteriorRing());for(int i=0;i<p.getNumInteriorRing();i++)add(p.getInteriorRingN(i));}
        }
        private void add(LinearRing line){
            Coordinate[] ring=line.getCoordinates();
            for(int i=1;i<ring.length;i++){
                if((i&255)==0)CancellationCheckpoint.check();
                double ax=ring[i-1].x,ay=ring[i-1].y,bx=ring[i].x,by=ring[i].y;
                if(segments*4+4>xy.length)xy=Arrays.copyOf(xy,xy.length*2);
                int at=segments++*4;xy[at]=ax;xy[at+1]=ay;xy[at+2]=bx;xy[at+3]=by;
                int cx1=(int)Math.floor((Math.max(ax,bx)+pad)/CELL)-x0,cy1=(int)Math.floor((Math.max(ay,by)+pad)/CELL)-y0;
                for(int cy=(int)Math.floor((Math.min(ay,by)-pad)/CELL)-y0;cy<=cy1;cy++)
                    for(int cx=(int)Math.floor((Math.min(ax,bx)-pad)/CELL)-x0;cx<=cx1;cx++){
                        if(links==next.length){next=Arrays.copyOf(next,links*2);segment=Arrays.copyOf(segment,links*2);}
                        next[links]=head[cy*nx+cx];segment[links]=at;head[cy*nx+cx]=links++;
                    }
            }
        }
        boolean within(double x,double y,double reach){
            int cx=(int)Math.floor(x/CELL)-x0,cy=(int)Math.floor(y/CELL)-y0;
            if(cx<0||cy<0||cx>=nx||cy>=ny)return false;
            for(int l=head[cy*nx+cx];l>=0;l=next[l]){
                int i=segment[l];
                double dx=xy[i+2]-xy[i],dy=xy[i+3]-xy[i+1],px=x-xy[i],py=y-xy[i+1],len=dx*dx+dy*dy;
                double t=len==0?0:Math.max(0,Math.min(1,(px*dx+py*dy)/len));px-=t*dx;py-=t*dy;
                if(px*px+py*py<=reach*reach)return true;
            }
            return false;
        }
    }
    /** Pieces of {@code g} within {@code reach} of {@code of}. */
    private static Geometry near(Geometry g,Geometry of,double reach){
        ArrayList<Polygon> in=new ArrayList<>(),out=new ArrayList<>();
        split(g,of,reach,in,out);return build(in);
    }
    private static void split(Geometry g,Geometry of,double reach,ArrayList<Polygon> near,ArrayList<Polygon> far){
        ArrayList<Polygon> pieces=new ArrayList<>();collect(g,pieces);
        ArrayList<Polygon> cuts=new ArrayList<>();collect(of,cuts);
        org.locationtech.jts.index.strtree.STRtree index=new org.locationtech.jts.index.strtree.STRtree();
        for(Polygon c:cuts)index.insert(c.getEnvelopeInternal(),c);
        for(Polygon p:pieces){
            org.locationtech.jts.geom.Envelope e=new org.locationtech.jts.geom.Envelope(p.getEnvelopeInternal());
            e.expandBy(reach);
            boolean close=false;
            for(Object o:index.query(e))if(((Polygon)o).isWithinDistance(p,reach)){close=true;break;}
            (close?near:far).add(p);
        }
    }
    private static Geometry overlay(Geometry a,Geometry b,int op){
        if(a.isEmpty())return a;if(b.isEmpty())return op==OverlayNG.INTERSECTION?a.getFactory().createPolygon():a;
        if(a.getPrecisionModel().isFloating()){
            // Conditioning path: OverlayNGRobust tries floating noding first and falls
            // back to snapping only when that fails.
            return polygonal(org.locationtech.jts.operation.overlayng.OverlayNGRobust.overlay(a,b,op));
        }
        try{return polygonal(OverlayNG.overlay(a,b,op,PM));}
        catch(org.locationtech.jts.geom.TopologyException snap){
            Geometry r=org.locationtech.jts.operation.overlayng.OverlayNGRobust.overlay(
                GeometryFixer.fix(a),GeometryFixer.fix(b),op);
            return polygonal(org.locationtech.jts.precision.GeometryPrecisionReducer.reduce(r,PM));
        }
    }
    /** Keeps pieces with any part thicker than 2*halfWidth (an inward buffer survives). */
    private static Geometry removeSlivers(Geometry g,double halfWidth){
        ArrayList<Polygon> polys=new ArrayList<>();collect(g,polys);
        org.locationtech.jts.operation.buffer.BufferParameters p=new org.locationtech.jts.operation.buffer.BufferParameters(
            2,org.locationtech.jts.operation.buffer.BufferParameters.CAP_FLAT,
            org.locationtech.jts.operation.buffer.BufferParameters.JOIN_MITRE,2);
        polys.removeIf(q->org.locationtech.jts.operation.buffer.BufferOp.bufferOp(q,-halfWidth,p).isEmpty());
        return build(polys);
    }
    /** Sheets whose optional cut conditioning failed and kept their exact Boolean geometry. */
    static final java.util.concurrent.atomic.AtomicInteger CONDITION_FALLBACKS=new java.util.concurrent.atomic.AtomicInteger();
    @Override public double area(Object shape){return ((Geometry)shape).getArea();}
    private static Geometry buffer(Geometry g,double distance,float tolerance){
        if(g.isEmpty())return g;
        double r=Math.abs(distance),step=2*Math.acos(Math.max(-1,Math.min(1,1-tolerance/Math.max(r,tolerance))));
        int quadrant=Math.max(4,Math.min(24,(int)Math.ceil(Math.PI/2/Math.max(1e-3,step))));
        org.locationtech.jts.operation.buffer.BufferParameters p=new org.locationtech.jts.operation.buffer.BufferParameters(
            quadrant,org.locationtech.jts.operation.buffer.BufferParameters.CAP_ROUND,
            org.locationtech.jts.operation.buffer.BufferParameters.JOIN_ROUND,
            org.locationtech.jts.operation.buffer.BufferParameters.DEFAULT_MITRE_LIMIT);
        return polygonal(org.locationtech.jts.operation.buffer.BufferOp.bufferOp(g,distance,p));
    }
    @Override public ArrayList<float[]> contours(Object shape){
        ArrayList<Polygon> polygons=new ArrayList<>();collect((Geometry)shape,polygons);
        ArrayList<float[]> result=new ArrayList<>();long points=0;
        for(Polygon p:polygons){
            CancellationCheckpoint.check();points+=p.getNumPoints();
            if(points>VectorBooleanEngine.MAX_OUTPUT_POINTS*2L||result.size()+p.getNumInteriorRing()>50000)
                throw new IllegalStateException("Vector sheet complexity exceeded; reduce Detail");
            result.add(loop(p.getExteriorRing()));
            for(int i=0;i<p.getNumInteriorRing();i++)result.add(loop(p.getInteriorRingN(i)));
        }
        return result;
    }
    private static float[] loop(LinearRing ring){
        org.locationtech.jts.geom.CoordinateSequence c=ring.getCoordinateSequence();
        float[] p=new float[(c.size()-1)*2];
        for(int i=0;i<c.size()-1;i++){
            if((i&1023)==0)CancellationCheckpoint.check();
            p[2*i]=(float)c.getX(i);p[2*i+1]=(float)c.getY(i);
        }return p;
    }
    private static Geometry append(Geometry a,Geometry b){
        ArrayList<Polygon> polys=new ArrayList<>();collect(a,polys);collect(b,polys);return build(polys);
    }
    private static Geometry polygonal(Geometry g){
        if(g instanceof Polygon||g instanceof org.locationtech.jts.geom.MultiPolygon)return g;
        ArrayList<Polygon> polys=new ArrayList<>();collect(g,polys);return build(polys);
    }
    private static Geometry build(ArrayList<Polygon> polys){
        if(polys.isEmpty())return EMPTY;if(polys.size()==1)return polys.get(0);
        return polys.get(0).getFactory().createMultiPolygon(polys.toArray(new Polygon[0]));
    }
    private static void collect(Geometry g,ArrayList<Polygon> out){
        if(g.isEmpty())return;if(g instanceof Polygon){out.add((Polygon)g);return;}
        if(g instanceof GeometryCollection)for(int i=0;i<g.getNumGeometries();i++)collect(g.getGeometryN(i),out);
    }
}
