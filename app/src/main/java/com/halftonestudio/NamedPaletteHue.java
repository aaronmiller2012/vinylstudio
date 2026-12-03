package com.halftonestudio;

import java.util.Arrays;

/**
 * 582 audit P1 #7: what a named vinyl palette saves and restores, per editor family.
 *
 * Specialty editors (the nine-slot photo styles, Poster included) keep three things: the
 * visible swatches, canonical hue bases and the hue angle. Visible swatches are not always
 * {@code rotate(bases, angle)}: a swatch picked by hand at a nonzero hue stores the picked
 * color exactly and an inverse-rotated base, and an inverse hue rotation is not bit-exact.
 * A specialty save therefore keeps all three, and a specialty apply restores the visible
 * swatches exactly with the saved bases and angle.
 *
 * Standard, tessellation and tonal editors hold only bases and an angle (visible =
 * {@code rotate(bases, angle)}). A specialty save keeps its angle there only when that
 * reproduces every visible swatch exactly; otherwise the exact visible colors are applied at
 * 0 degrees. Entries saved by those editors (bases and angle) keep their angle everywhere.
 * Pure and host-testable.
 */
final class NamedPaletteHue {
    private NamedPaletteHue(){}

    static final class State {
        final int[] visible,bases;final int degrees;
        State(int[] visible,int[] bases,int degrees){
            if(visible==null||bases==null||visible.length!=bases.length||(visible.length!=8&&visible.length!=9))
                throw new IllegalArgumentException("Eight or nine matching swatches and hue bases required");
            this.visible=visible.clone();this.bases=bases.clone();this.degrees=PaletteHueShift.clampDegrees(degrees);
        }
    }

    /** Specialty save. Manual (vinyl) colors keep the editor's bases and angle; automatic photo
     * colors have no hue model of their own, so their bases are the visible colors at 0 degrees. */
    static State capture(int[] visible,int[] editorBases,int editorDegrees,boolean manualColors){
        if(!manualColors||editorBases==null||editorBases.length!=visible.length)
            return new State(visible,visible,0);
        return new State(visible,editorBases,editorDegrees);
    }

    static SavedVinylPaletteLibrary.Entry entry(String id,String name,State s){
        return new SavedVinylPaletteLibrary.Entry(id,name,s.visible,0,false,0,new int[4],s.bases,s.degrees);
    }

    /** Specialty apply: exact visible swatches, hue bases and angle. */
    static State specialty(SavedVinylPaletteLibrary.Entry e){
        if(e.hueBases!=null)return new State(e.baseColors,e.hueBases,e.referenceDegrees);
        return new State(PaletteHueShift.rotate(e.baseColors,e.hueDegrees),e.baseColors,e.hueDegrees);
    }

    /** Same entry as seen by an editor that keeps only bases and an angle (8 physical slots). */
    static SavedVinylPaletteLibrary.Entry forBaseAngleEditors(SavedVinylPaletteLibrary.Entry e){
        if(e.hueBases==null)return e;
        boolean exact=Arrays.equals(PaletteHueShift.rotate(Arrays.copyOf(e.hueBases,8),e.referenceDegrees),
            Arrays.copyOf(e.baseColors,8));
        return exact?new SavedVinylPaletteLibrary.Entry(e.id,e.name,e.hueBases,e.referenceDegrees,
                e.cmykSource,e.cmykBlackBase,e.cmykAccentBases):
            new SavedVinylPaletteLibrary.Entry(e.id,e.name,e.baseColors,0,e.cmykSource,e.cmykBlackBase,e.cmykAccentBases);
    }
}
