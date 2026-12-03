package com.halftonestudio;

import java.util.Locale;

/**
 * 582 audit P0#4: one minimum-cut-width rule for every render, validation and export path.
 *
 * The stored setting ({@code VinylEngine.Settings.minimumMm}) is what the project saved:
 * fresh projects store {@link VinylEngine#MINIMUM_CUT_WIDTH_MM}, legacy projects may store
 * anything from 0.051 mm to 20 mm. It is never rewritten without a user edit.
 *
 * The effective value is the stored value raised to the software floor
 * ({@link PhysicalSliderFloor#featureMm}). Every snapshot the editor hands to a render,
 * check or export carries the effective value, so the standard engine, specialty styles,
 * registration marks, cut checks and cut sheets all agree, and the cut panel shows it.
 * The 0.254 mm (0.010 in) floor is a software minimum, not a material guarantee.
 * Pure and host-testable.
 */
final class CutWidthPolicy {
    private CutWidthPolicy(){}

    /** The Custom material slider range, in inches. Its low end is the software floor. */
    static final float SLIDER_MIN_IN=.010f,SLIDER_MAX_IN=.120f,SLIDER_STEP_IN=.005f;

    /** Minimum cut width that takes effect for a stored value. */
    static float effectiveMm(float storedMm){return PhysicalSliderFloor.featureMm(storedMm);}

    /** Copy for a render, check or export, carrying the effective minimum cut width. */
    static VinylEngine.Settings snapshot(VinylEngine.Settings source){
        VinylEngine.Settings copy=source.copy();
        copy.minimumMm=effectiveMm(source.minimumMm);
        return copy;
    }

    /** True when a saved value below the floor is being generated at the floor. */
    static boolean raisedToFloor(float storedMm){
        return !Float.isFinite(storedMm)||storedMm<VinylEngine.MINIMUM_CUT_WIDTH_MM;
    }

    /** Upper end of the Custom slider: the normal range, widened so a larger saved value is shown as is. */
    static float sliderMaxIn(float storedMm){
        float in=VinylEngine.toInches(effectiveMm(storedMm));
        if(in<=SLIDER_MAX_IN)return SLIDER_MAX_IN;
        return (float)(Math.ceil(in/SLIDER_STEP_IN-1e-4)*SLIDER_STEP_IN);
    }

    /** One line for the cut panel: the value in effect and where it came from. */
    static String summary(float storedMm){
        float effective=effectiveMm(storedMm);
        String inEffect=String.format(Locale.US,"Minimum cut width in effect: %.3f in (%.2f mm)",VinylEngine.toInches(effective),effective);
        if(raisedToFloor(storedMm))
            return inEffect+String.format(Locale.US,". This project saved %s; it is rendered, checked and exported at the %.3f in software floor. The saved value is kept until you change it.",
                Float.isFinite(storedMm)?String.format(Locale.US,"%.3f in (%.3f mm)",VinylEngine.toInches(storedMm),storedMm):"no valid value",
                VinylEngine.toInches(VinylEngine.MINIMUM_CUT_WIDTH_MM));
        return inEffect+". The 0.010 in floor is a software minimum, not a material guarantee; test-cut your material.";
    }
}
