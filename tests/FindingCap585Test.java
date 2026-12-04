package com.halftonestudio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Build 585 (audit B9): a sheet whose finding report reached the 48-finding cap is still
 * review-required and UNVERIFIED (the collector stopped, so the rest of the sheet was not
 * inspected), but the review text no longer claims an exhausted verification budget. Build 584
 * told the user "1 scan(s) exceeded the verification budget" for every Chainmail, Stipple, ASCII
 * and Tonal sheet with more than 48 narrow findings, which hid the real reason.
 * Uses only API present in 584 so the same assertions fail there on behaviour.
 */
public final class FindingCap585Test {
    static int checks=0;
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);System.out.println("ok - "+what);}

    /** Tiny squares far apart: each is one "narrow or tiny vinyl contour" finding, no contacts. */
    static String sheet(int squares){
        StringBuilder svg=new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"100mm\" height=\"100mm\" viewBox=\"0 0 100 100\">\n<g fill=\"#000000\"><path d=\"");
        for(int i=0;i<squares;i++){
            float x=5+(i%10)*9f,y=5+(i/10)*9f;
            svg.append(String.format(Locale.US,"M%.3f %.3fL%.3f %.3fL%.3f %.3fL%.3f %.3fZ",x,y,x+.1f,y,x+.1f,y+.1f,x,y+.1f));
        }
        return svg.append("\"/></g></svg>\n").toString();
    }

    public static void main(String[] args){
        // Policy level: exactly at the cap.
        List<StyleCutGeometryPreflight.Warning> capped=new ArrayList<>();
        for(int i=0;i<48;i++)capped.add(new StyleCutGeometryPreflight.Warning(0,i,i,"Check narrow or tiny vinyl contour"));
        CutSafetyReviewPolicy.Decision d=CutSafetyReviewPolicy.assess(capped,48);
        check(d.unverified==1&&d.narrow==48&&d.critical==0,"cap reached still counts one unverified scan");
        check(d.requiresConfirmation()&&d.dangerous(),"cap reached still requires review and is not an all-clear");
        String msg=d.message();
        check(!msg.contains("exceeded the verification budget"),"cap is not reported as an exhausted budget: "+msg);
        check(msg.contains("not inspected"),"review text says the rest of the geometry was not inspected");
        // A real budget failure keeps its own wording.
        List<StyleCutGeometryPreflight.Warning> budget=new ArrayList<>();
        budget.add(new StyleCutGeometryPreflight.Warning(0,0,0,"Detailed local-width scan exceeded complexity budget; cut safety is not verified"));
        String b=CutSafetyReviewPolicy.assess(budget,48).message();
        check(b.contains("1 scan(s) exceeded the verification budget")&&!b.contains("not inspected"),"budget failure keeps its message");
        // Below the cap nothing changes.
        CutSafetyReviewPolicy.Decision under=CutSafetyReviewPolicy.assess(capped.subList(0,47),48);
        check(under.unverified==0&&!under.dangerous()&&under.narrow==47,"47 findings: complete narrow-only report");

        // Final sheet inspection: 60 tiny contours, cap 48.
        FinalCutSheetSafety.Report r=FinalCutSheetSafety.inspect("60-tiny.svg",sheet(60),.254f,.254f);
        check(r.needsReview()&&r.unverified>=1&&r.critical==0,"final sheet over the cap stays review-required");
        check(r.status().equals("UNVERIFIED"),"final sheet status stays UNVERIFIED (status="+r.status()+")");
        check(r.detail.startsWith("Finding report stopped at 48"),"final sheet detail names the cap first: "+r.detail);
        FinalCutSheetSafety.Report few=FinalCutSheetSafety.inspect("10-tiny.svg",sheet(10),.254f,.254f);
        check(few.unverified==0&&few.narrow==10&&few.status().equals("WIDTH_REVIEW"),"under the cap: complete WIDTH_REVIEW report");
        System.out.println("PASS 585 finding cap ("+checks+" checks): capped report stays UNVERIFIED with an accurate reason");
    }
}
