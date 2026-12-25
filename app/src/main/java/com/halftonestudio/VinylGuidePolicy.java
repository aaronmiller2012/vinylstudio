package com.halftonestudio;

/** Pure, host-testable first-run, hint and topic-routing rules. Existing installations are not treated as new users. */
public final class VinylGuidePolicy {
    private VinylGuidePolicy() {}
    // Tips & Tricks topics, in resource order.
    static final int OVERVIEW=0,PREPARE=1,SNIP=2,MAT=3,STYLE=4,LINES=5,CELLS=6,TUNE=7,COLORS=8,LAYERS=9,FACES=10,
        CHECK=11,MARKS=12,CRICUT=13,OTHER_CUTTERS=14,WEED=15,SAVE=16;
    public static final int TOPICS=17;
    // Workspace indices match StudioActivity.WORKSPACE_LABELS: Prepare, Styles, Adjust, Colors, Layers, Export.
    private static final int[] TOPIC_FOR_WORKSPACE={PREPARE,STYLE,TUNE,COLORS,LAYERS,CRICUT};
    private static final int[] WORKSPACE_FOR_TOPIC={-1,0,0,0,1,2,2,2,3,4,0,5,5,5,5,-1,-1};

    /** One-time in-app hints. Each explains one place and links to the topic with the details. */
    enum Hint {
        LIGHTING("lighting",PREPARE,false),SNIP("snip",VinylGuidePolicy.SNIP,false),ADJUST("adjust",TUNE,true),COLORS("colors",VinylGuidePolicy.COLORS,true),
        LAYERS("layers",VinylGuidePolicy.LAYERS,true),MARKS("marks",VinylGuidePolicy.MARKS,true),CUT_CHECK("cutcheck",CHECK,false),EXPORT("export",CRICUT,true);
        final String key;final int topic;
        /** The guided tour already teaches this, so finishing it retires the hint. */
        final boolean taughtByTour;
        Hint(String key,int topic,boolean taughtByTour){this.key=key;this.topic=topic;this.taughtByTour=taughtByTour;}
    }
    /** The hint for an opened workspace tool, or null. */
    static Hint hintFor(int workspace,int subtool){
        switch(workspace){
            case 0:return subtool==2?Hint.SNIP:subtool==3?Hint.LIGHTING:null;
            case 2:return Hint.ADJUST;
            case 3:return Hint.COLORS;
            case 4:return Hint.LAYERS;
            case 5:return subtool==1?Hint.MARKS:subtool==2?Hint.CUT_CHECK:subtool==3?Hint.EXPORT:null;
            default:return null;
        }
    }
    public static boolean shouldAutoShow(boolean stateRecorded, boolean priorUserState, boolean updatedInstall) {
        return !stateRecorded && !priorUserState && !updatedInstall;
    }
    public static boolean mayShowTip(boolean guideSeen, boolean tipsEnabled, boolean tipShown) {
        return guideSeen && tipsEnabled && !tipShown;
    }
    /** Topic most relevant to the current workspace; the overview when there is no context. */
    public static int suggestedTopic(int workspace, int outputDevice) {
        if(workspace<0||workspace>=TOPIC_FOR_WORKSPACE.length)return OVERVIEW;
        if(workspace==5)return OutputDeviceProfile.byId(outputDevice).id==OutputDeviceProfile.CRICUT?CRICUT:OTHER_CUTTERS;
        return TOPIC_FOR_WORKSPACE[workspace];
    }
    /** Workspace a topic's "Open …" shortcut leads to, or -1 when the topic has no single destination. */
    public static int workspaceForTopic(int topic) {
        return topic<0||topic>=WORKSPACE_FOR_TOPIC.length?-1:WORKSPACE_FOR_TOPIC[topic];
    }
    /** Every workspace but Prepare needs a photo; never offer a shortcut that would only show an error. */
    public static boolean mayOfferShortcut(int workspace, boolean hasPhoto) {
        return workspace>=0&&workspace<TOPIC_FOR_WORKSPACE.length&&(workspace==0||hasPhoto);
    }
}
