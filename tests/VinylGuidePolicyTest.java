package com.halftonestudio;

public final class VinylGuidePolicyTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        check(VinylGuidePolicy.shouldAutoShow(false,false,false),"First install must show the tour");
        check(!VinylGuidePolicy.shouldAutoShow(true,false,false),"Seen tour must not reopen");
        check(!VinylGuidePolicy.shouldAutoShow(false,true,false),"Existing local user data must suppress the tour");
        check(!VinylGuidePolicy.shouldAutoShow(false,false,true),"Upgrade without prior launch must suppress the tour");
        check(!VinylGuidePolicy.mayShowTip(false,true,false),"No hint before the tour ended");
        check(!VinylGuidePolicy.mayShowTip(true,false,false),"Disabled hints stay disabled");
        check(!VinylGuidePolicy.mayShowTip(true,true,true),"Shown hint must not repeat");
        check(VinylGuidePolicy.mayShowTip(true,true,false),"First enabled hint shows");
        check(VinylGuidePolicy.suggestedTopic(-1,0)==VinylGuidePolicy.OVERVIEW,"No context opens the overview");
        check(VinylGuidePolicy.suggestedTopic(1,0)==VinylGuidePolicy.STYLE,"Styles opens style tips");
        check(VinylGuidePolicy.suggestedTopic(3,0)==VinylGuidePolicy.COLORS,"Colors opens the colors topic");
        check(VinylGuidePolicy.suggestedTopic(5,OutputDeviceProfile.CRICUT)==VinylGuidePolicy.CRICUT,"Cricut export opens Cricut topic");
        check(VinylGuidePolicy.suggestedTopic(5,OutputDeviceProfile.SILHOUETTE_BASIC)==VinylGuidePolicy.OTHER_CUTTERS,"Silhouette export opens its topic");
        check(VinylGuidePolicy.suggestedTopic(5,-1)==VinylGuidePolicy.CRICUT,"Invalid output uses Cricut fallback");
        for(int w=-2;w<9;w++)for(int d=-1;d<9;d++){
            int topic=VinylGuidePolicy.suggestedTopic(w,d);check(topic>=0&&topic<VinylGuidePolicy.TOPICS,"topic in range");
            int back=VinylGuidePolicy.workspaceForTopic(topic);if(w>=0&&w<6)check(back==w,"suggested topic links back to workspace "+w);
        }
        for(int t=0;t<VinylGuidePolicy.TOPICS;t++)check(VinylGuidePolicy.workspaceForTopic(t)>=-1&&VinylGuidePolicy.workspaceForTopic(t)<6,"shortcut in range");
        check(VinylGuidePolicy.workspaceForTopic(VinylGuidePolicy.TOPICS)==-1&&VinylGuidePolicy.workspaceForTopic(-1)==-1,"Out-of-range topic has no shortcut");
        check(VinylGuidePolicy.mayOfferShortcut(0,false),"Prepare is always reachable");
        check(!VinylGuidePolicy.mayOfferShortcut(3,false),"No Colors shortcut without a photo");
        check(VinylGuidePolicy.mayOfferShortcut(3,true),"Colors shortcut with a photo");
        for(int bad:new int[]{-1,6,Integer.MAX_VALUE})check(!VinylGuidePolicy.mayOfferShortcut(bad,true),"Invalid workspace rejected");
        java.util.Set<String> keys=new java.util.HashSet<>();
        for(VinylGuidePolicy.Hint h:VinylGuidePolicy.Hint.values()){
            check(keys.add(h.key),"hint keys are unique");check(h.topic>=0&&h.topic<VinylGuidePolicy.TOPICS,"hint topic");
            boolean reachable=false;
            for(int w=0;w<6;w++)for(int s=0;s<5;s++)if(VinylGuidePolicy.hintFor(w,s)==h){reachable=true;
                check(VinylGuidePolicy.workspaceForTopic(h.topic)==w,h+" links to a topic about its own workspace");}
            check(reachable,h+" is reachable");
        }
        check(!VinylGuidePolicy.Hint.SNIP.taughtByTour&&!VinylGuidePolicy.Hint.CUT_CHECK.taughtByTour,"Watched-only tools keep their hint");
        System.out.println("PASS guide policy: fresh installs, upgrades, topics, hints, contextual routing");
    }
}
