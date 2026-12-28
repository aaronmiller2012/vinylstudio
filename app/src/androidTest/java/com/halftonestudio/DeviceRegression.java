package com.halftonestudio;

import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

/**
 * M7 behavioral regression tests for the defects found on the SM-T510 (B1-B9).
 *
 * In-process cases ({@link #inProcess}) and the two-phase process-death scenario
 * ({@code -e vinylScenario b9set} then {@code b9check}, see tools/device/regress.sh).
 * They import photos and change the editor, so they ONLY run against the isolated
 * com.halftonestudio.perf sandbox and refuse to touch the user's installed app.
 */
final class DeviceRegression {
    private final Instrumentation in;
    private StudioActivity activity;
    DeviceRegression(Instrumentation in){this.in=in;}

    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    boolean sandboxed(){return in.getTargetContext().getPackageName().endsWith(".perf");}

    // ---------------------------------------------------------------- plumbing
    private interface Call<T>{T call() throws Exception;}
    <T> T onMain(Call<T> c) throws Exception {
        final Object[] box=new Object[1];final Exception[] err=new Exception[1];
        in.runOnMainSync(()->{try{box[0]=c.call();}catch(Exception e){err[0]=e;}});
        if(err[0]!=null)throw err[0];
        @SuppressWarnings("unchecked") T v=(T)box[0];return v;
    }
    StudioActivity launch(){
        Intent launch=in.getTargetContext().getPackageManager().getLaunchIntentForPackage(in.getTargetContext().getPackageName());
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity=(StudioActivity)in.startActivitySync(launch);in.waitForIdleSync();return activity;
    }
    void close(){if(activity!=null){StudioActivity a=activity;a.runOnUiThread(a::finish);in.waitForIdleSync();activity=null;}}
    boolean waitSettled(long ms) throws Exception {
        long end=SystemClock.elapsedRealtime()+ms;int stable=0;SystemClock.sleep(150);
        while(SystemClock.elapsedRealtime()<end){stable=onMain(()->activity.renderSettledForTest())?stable+1:0;if(stable>=2)return true;SystemClock.sleep(50);}
        return false;
    }
    static Bitmap portrait(){
        Bitmap b=Bitmap.createBitmap(240,300,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(0xffd9c7b0);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xff6b4a3a);c.drawOval(50,40,190,230,p);
        p.setColor(0xff1d1d24);c.drawCircle(95,120,12,p);c.drawCircle(145,120,12,p);c.drawRect(90,180,150,192,p);
        p.setColor(0xff2f5d8a);c.drawRect(0,240,240,300,p);return b;
    }
    void importPortrait() throws Exception {
        Bitmap b=portrait();
        onMain(()->{activity.importPhotoForTest(b,false);activity.selectWorkspaceForTest(2);return null;});
        check(waitSettled(90_000),"default render after import did not settle");
    }
    void style(String key) throws Exception {
        check(onMain(()->activity.activateStyleForTest(key)),"style not in picker: "+key);
    }

    /** 596: Show all layers sits directly below the layer count and works in every kind of style, with and without a Snip
     * sheet; a sheet shown alone does not survive undo or a style change. */
    void showAllLayers()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;});importPortrait();
            final String[] keys={StudioThumbnailRegistry.shape(VinylEngine.ROUND),"multilayer.tonal","multilayer.voronoi","multilayer.layered_cells",
                StudioThumbnailRegistry.newStyle(VinylStyleSuite.TANGRAM)};
            for(int snip=0;snip<2;snip++){
                if(snip==1){
                    onMain(()->{org.json.JSONObject o=new org.json.JSONObject(activity.editorSnapshotForTest());
                        o.put("snips",new org.json.JSONArray().put(new org.json.JSONObject().put("kind",SnipMask.KEEP_INSIDE)
                            .put("points",new org.json.JSONArray(new double[]{.1,.1,.9,.1,.9,.9,.1,.9}))));
                        activity.applyEditorForTest(o.toString());activity.requestRenderForTest();return null;});
                    check(waitSettled(120_000),"snip did not settle");
                }
                for(String key:keys){
                    final String at=key+(snip==1?" with snip":"");
                    style(key);check(waitSettled(120_000),at+" did not settle");
                    check(!onMain(()->activity.layerIsolatedForTest()),at+": opened with one sheet showing");
                    onMain(()->{activity.selectWorkspaceForTest(4);return null;});in.waitForIdleSync();
                    int[] y=onMain(()->activity.showAllLayersPositionForTest());
                    check(y!=null&&y[0]<=y[1]&&y[1]-y[0]<=y[2],at+": not directly below the layer count "+java.util.Arrays.toString(y));
                    check(onMain(()->activity.clippedButtonForTest())==null,at+": cut-off button "+onMain(()->activity.clippedButtonForTest()));
                    final byte[] whole=onMain(()->activity.captureVisibleArtworkForTest());
                    onMain(()->{activity.selectLayerForTest(1);return null;});in.waitForIdleSync();
                    check(waitSettled(30_000)&&onMain(()->activity.layerIsolatedForTest()),at+": sheet not shown alone");
                    check(!java.util.Arrays.equals(whole,onMain(()->activity.captureVisibleArtworkForTest())),at+": canvas ignored the selected sheet");
                    check(onMain(()->activity.pressShowAllLayersForTest()),at+": button disabled while one sheet shows");in.waitForIdleSync();
                    check(waitSettled(30_000)&&!onMain(()->activity.layerIsolatedForTest()),at+": still one sheet");
                    check(java.util.Arrays.equals(whole,onMain(()->activity.captureVisibleArtworkForTest())),at+": artwork not fully restored");
                    check(!onMain(()->activity.pressShowAllLayersForTest()),at+": button active with everything showing");
                    onMain(()->{activity.selectLayerForTest(1);return null;}); // left alone on purpose: the next style must open whole
                }
            }
            onMain(()->{activity.undoForTest();return null;});check(waitSettled(120_000),"undo did not settle");
            check(!onMain(()->activity.layerIsolatedForTest()),"undo kept one sheet showing");
            android.graphics.Bitmap shot=in.getUiAutomation().takeScreenshot();
            if(shot!=null)try(java.io.OutputStream o=new java.io.FileOutputStream(new java.io.File(activity.getExternalFilesDir(null),"m596-layers.png"))){shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,o);}
        }finally{close();}
    }

    /** 596: the Export line follows the artwork, a review that is dismissed ends the export visibly,
     * a missing files app is a message, and slow styles show a first preview that cannot be exported. */
    void exportPage()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;});importPortrait();
            StringBuilder times=new StringBuilder();
            for(String key:new String[]{StudioThumbnailRegistry.shape(VinylEngine.ROUND),"multilayer.tonal",
                    StudioThumbnailRegistry.newStyle(VinylStyleSuite.PRISMATIC_CONTOUR_FLOW),StudioThumbnailRegistry.newStyle(VinylStyleSuite.PRISMATIC_DIAGONAL)}){
                final boolean quick=!key.equals(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
                final long start=SystemClock.elapsedRealtime();long first=-1;
                style(key);
                if(quick){
                    while(SystemClock.elapsedRealtime()-start<180_000&&!onMain(()->activity.specialtyFinalReadyForTest())){
                        if(first<0&&onMain(()->activity.firstPreviewForTest())){
                            first=SystemClock.elapsedRealtime()-start;
                            activityExport(StudioActivity.DEST_PRIVATE_FOR_TEST);
                            check("NOT_READY".equals(onMain(()->activity.exportResultForTest())),key+": a first preview was exportable");
                        }
                        SystemClock.sleep(40);
                    }
                    check(first>=0,key+": no first preview before the final artwork");
                }
                check(waitSettled(180_000),key+" did not settle");
                times.append(key).append(" first ").append(first).append(" ms, final ").append(SystemClock.elapsedRealtime()-start).append(" ms; ");
                onMain(()->{activity.openWorkspaceSubtoolForTest(5,3);return null;});in.waitForIdleSync();
                line(key+" before exporting","Artwork ready");
                activityExport(StudioActivity.DEST_PRIVATE_FOR_TEST);
                long until=SystemClock.elapsedRealtime()+240_000;
                while(onMain(()->activity.exportBusyForTest())&&SystemClock.elapsedRealtime()<until)SystemClock.sleep(100);
                in.waitForIdleSync();
                String result=onMain(()->activity.exportResultForTest());
                check(result.startsWith("PRIVATE qualified=true"),key+": "+result);
                line(key+" after exporting","verified");
                onMain(()->{activity.requestRenderForTest();return null;});check(waitSettled(180_000),key+" edit did not settle");
                onMain(()->{activity.openWorkspaceSubtoolForTest(5,3);return null;});in.waitForIdleSync();
                line(key+" after an edit","Artwork ready");
            }
            String declined=onMain(()->activity.exportReviewForTest(false));
            check(declined.startsWith("true|Export needs attention")&&declined.endsWith("|Export cancelled"),"dismissed review: "+declined);
            String cancelled=onMain(()->activity.exportReviewForTest(true));
            check(cancelled.startsWith("false|Export cancelled"),"review shown after Cancel: "+cancelled);
            check(!onMain(()->activity.missingPickerForTest()),"a missing files app was not handled");
            android.util.Log.i("VinylPerf","m596 times "+times);
        }finally{close();}
    }
    private void activityExport(int destination)throws Exception{onMain(()->{activity.exportToForTest(destination);return null;});}
    private void line(String at,String expected)throws Exception{
        String shown=onMain(()->activity.exportLineForTest());
        check(shown!=null&&shown.contains(expected)&&!shown.contains("tap to cancel"),at+": Export page says "+shown);
    }

    /** 596: Colors shows the finished artwork's swatches without leaving the page, an edit redraws the card at once,
     * photo colors drop an earlier hue shift, and an edit refused during a render adds no undo step. */
    void colorsPage()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;});importPortrait();
            style("multilayer.tonal");onMain(()->{activity.selectWorkspaceForTest(3);return null;}); // opened while still rendering
            check(waitSettled(120_000),"tonal did not settle: "+onMain(()->activity.alternateStatusForTest()+" ready="+activity.specialtyFinalReadyForTest()));in.waitForIdleSync();
            colorsMatch("tonal opened during its render");
            onMain(()->{activity.vinylHueForTest(60);activity.refreshHueForTest();return null;});check(waitSettled(120_000),"hue did not settle");in.waitForIdleSync();
            colorsMatch("tonal after a hue shift");
            check(onMain(()->activity.pressPanelTextForTest("Use original photo colors")),"no photo colors button");
            check(waitSettled(120_000),"photo colors did not settle");in.waitForIdleSync();
            check(onMain(()->activity.vinylHueDegreesForTest())==0,"photo colors kept a hue shift");colorsMatch("tonal photo colors");
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.TANGRAM));check(waitSettled(120_000),"signature style did not settle");
            onMain(()->{activity.selectWorkspaceForTest(3);return null;});in.waitForIdleSync();
            onMain(()->{activity.setNewStyleSwatchForTest(2,0xff13a7c4);return null;});
            check(onMain(()->activity.panelShowsForTest("#13A7C4")),"an edited swatch was not shown at once");
            check(waitSettled(120_000),"swatch edit did not settle");
            check(onMain(()->activity.pressPanelTextForTest("Use automatic photo colors")),"no automatic colors button");
            check(onMain(()->activity.panelShowsForTest("Keep these vinyl colors")),"button still offers what was just chosen");
            final int undo=onMain(()->activity.undoDepthForTest());
            onMain(()->{activity.setNewStyleSwatchForTest(2,0xff13a7c4);return null;}); // photo colors are still rendering
            check(onMain(()->activity.undoDepthForTest())==undo,"a refused edit added an undo step");
            check(waitSettled(120_000),"automatic colors did not settle");
            ownColors("signature style after automatic colors",null);
            // A style opened fresh, changed, and restored must show exactly what it opened with, then undo in one step.
            for(String key:new String[]{"multilayer.tonal","multilayer.voronoi","multilayer.layered_cells",StudioThumbnailRegistry.newStyle(VinylStyleSuite.TANGRAM),
                    StudioThumbnailRegistry.newStyle(VinylStyleSuite.GLASS)}){
                onMain(()->{activity.restorePristineEditorForTest();return null;});importPortrait();
                style(key);check(waitSettled(120_000),key+" did not settle");
                onMain(()->{activity.selectWorkspaceForTest(3);return null;});in.waitForIdleSync();
                final int[] opened=onMain(()->activity.shownColorsForTest());
                check(!onMain(()->activity.pressPanelTextForTest("Use this style's colors")),key+": button active on the style's own colors");
                onMain(()->{activity.vinylHueForTest(90);activity.refreshHueForTest();return null;});check(waitSettled(120_000),key+" hue did not settle");in.waitForIdleSync();
                check(!java.util.Arrays.equals(opened,onMain(()->activity.shownColorsForTest())),key+": hue shift changed nothing");
                ownColors(key,opened);
            }
        }finally{close();}
    }
    private void ownColors(String at,int[] opened)throws Exception{
        final int undo=onMain(()->activity.undoDepthForTest());
        check(onMain(()->activity.pressPanelTextForTest("Use this style's colors")),at+": no active style colors button");
        check(waitSettled(120_000),at+": style colors did not settle");in.waitForIdleSync();
        check(opened==null||java.util.Arrays.equals(opened,onMain(()->activity.shownColorsForTest())),at+": not the colors the style opened with");
        check(onMain(()->activity.undoDepthForTest())==Math.min(40,undo+1),at+": not one undo step");
        check(!onMain(()->activity.pressPanelTextForTest("Use this style's colors")),at+": button still active after use");
        colorsMatch(at);
    }
    private void colorsMatch(String at)throws Exception{
        check(!onMain(()->activity.panelShowsForTest("Preparing photo")),at+": Colors still says it is preparing");
        for(int c:onMain(()->activity.shownColorsForTest()))
            check(onMain(()->activity.panelShowsForTest(String.format(java.util.Locale.US,"#%06X",c&0xffffff))),at+": sheet color missing from Colors "+Integer.toHexString(c));
    }

    /** 593: the full-screen buttons walk every style in picker order, wrap around, skip styles passed quickly and never leave full screen. */
    void fullScreenStyleButtons()throws Exception{
        requireSandbox();launch();
        try{
            check(onMain(()->{activity.fullScreenForTest(true);boolean shown=activity.styleStepButtonForTest(1).getVisibility()==android.view.View.VISIBLE;activity.fullScreenForTest(false);return shown==activity.hasPhotoForTest();}),"style buttons must show exactly when there is a photo");
            importPortrait();java.util.List<String> order=onMain(()->activity.styleOrderForTest());final int n=order.size();
            style(order.get(0).replace("*",""));check(waitSettled(120_000),"first style did not settle");
            onMain(()->{activity.fullScreenForTest(true);return null;});in.waitForIdleSync();
            check(onMain(()->activity.styleStepButtonForTest(-1).isShown()&&activity.styleStepButtonForTest(1).isShown()),"style buttons hidden in full screen");
            android.graphics.Rect[] r=onMain(()->{android.graphics.Rect a=new android.graphics.Rect(),b=new android.graphics.Rect();activity.styleStepButtonForTest(-1).getGlobalVisibleRect(a);activity.styleStepButtonForTest(1).getGlobalVisibleRect(b);return new android.graphics.Rect[]{a,b};});
            check(r[0].right<r[1].left&&r[0].width()>0&&r[0].width()==r[1].width()&&r[0].height()==r[0].width(),"buttons overlap or are clipped: "+r[0]+" "+r[1]);
            int screen=activity.getResources().getDisplayMetrics().widthPixels;check(Math.abs(r[0].left-(screen-r[1].right))<=2,"canvas does not fill the screen: "+r[0]+" "+r[1]+" of "+screen);
            for(int k=1;k<=n;k++){final int at=k%n;
                java.util.List<String> now=onMain(()->{activity.stepStyleForTest(1,true);return activity.styleOrderForTest();});
                int marked=0;for(String x:now)if(x.startsWith("*"))marked++;
                check(marked==1&&now.get(at).startsWith("*"),"step "+k+" did not open "+now.get(at)+" ("+marked+" selected)");
                check(onMain(()->activity.fullScreenActiveForTest()),"left full screen at "+now.get(at));
                String name=onMain(()->activity.fullScreenStyleNameForTest());check(name!=null&&name.endsWith((at+1)+" of "+n),"style name shows "+name);}
            // Three quick taps open only the third style; one step back from the first wraps to the last.
            onMain(()->{for(int i=0;i<3;i++)activity.stepStyleForTest(1,false);return null;});
            check(onMain(()->activity.styleOrderForTest().get(0)).startsWith("*"),"a quick tap opened a style on the way");
            SystemClock.sleep(900);in.waitForIdleSync();check(onMain(()->activity.styleOrderForTest().get(3)).startsWith("*"),"quick taps did not land on the third style");
            check(waitSettled(120_000),"stepped style did not settle");
            android.graphics.Bitmap shot=in.getUiAutomation().takeScreenshot();
            if(shot!=null)try(java.io.OutputStream o=new java.io.FileOutputStream(new java.io.File(activity.getExternalFilesDir(null),"m593-full-screen.png"))){shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,o);}
            onMain(()->{for(int i=0;i<4;i++)activity.stepStyleForTest(-1,false);activity.fullScreenForTest(false);return null;});
            check(onMain(()->activity.styleOrderForTest().get(n-1)).startsWith("*"),"stepping back past the first style, then leaving full screen, did not open the last one");
            check(waitSettled(120_000),"last style did not settle");
        }finally{close();}
    }

    /** 592: cell, mosaic, overprint and tonal styles open with eight sheets of their own theme; it survives a relaunch, photo colours and old projects. */
    void cellThemes()throws Exception{
        requireSandbox();launch();
        final String[] keys={"multilayer.voronoi","multilayer.grid","multilayer.layered_cells","multilayer.offset_cells","multilayer.bottle_caps","multilayer.fish_scales",
            "multilayer.overprint_orbits","multilayer.overprint_lozenge","multilayer.overprint_diamonds","multilayer.overprint_mixed","multilayer.tonal"};
        final int[] ids={8,9,10,19,20,21,22,23,24,25,6};
        try{
            importPortrait();java.io.File dir=new java.io.File(activity.getExternalFilesDir(null),"m592");dir.mkdirs();
            for(int k=0;k<keys.length;k++){
                style(keys[k]);check(waitSettled(120_000),keys[k]+" did not settle");
                org.json.JSONObject now=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest()));
                org.json.JSONArray list=now.getJSONArray(ids[k]==6?"tonalColorOverrides":"tessellationColors");
                int[] shown=new int[8];for(int i=0;i<8;i++)shown[i]=list.getInt(i);
                check(now.getInt(ids[k]==6?"tonalLayerCount":"tessellationCount")==8,keys[k]+" does not open with eight layers");
                java.util.Set<Integer> a=new java.util.TreeSet<>(),b=new java.util.TreeSet<>();for(int c:shown)a.add(c);
                for(int c:java.util.Arrays.copyOf(StyleThemes.specialty(ids[k]),8))b.add(c);
                byte[] art=onMain(()->activity.captureVisibleArtworkForTest());
                try(java.io.OutputStream o=new java.io.FileOutputStream(new java.io.File(dir,ids[k]+".png"))){o.write(art);}
                check(a.equals(b),keys[k]+" does not show its theme: "+hex(shown));
            }
            for(String key:new String[]{"multilayer.stained_glass","multilayer.topographic","shape.round","line.wavy"}){
                style(key);check(waitSettled(120_000),key+" did not settle");
                byte[] art=onMain(()->activity.captureVisibleArtworkForTest());
                try(java.io.OutputStream o=new java.io.FileOutputStream(new java.io.File(dir,key+".png"))){o.write(art);}
            }
            org.json.JSONObject shape=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest()));
            check(shape.toString().contains("\"paper\":-1"),"line style is not on white");
            style("multilayer.voronoi");check(waitSettled(120_000),"Voronoi did not settle");
            check(new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest())).optBoolean("cellTheme"),"theme flag not saved");
        }finally{close();}
        launch();
        try{
            check(waitSettled(120_000),"relaunch did not settle");
            org.json.JSONObject saved=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest()));
            check(saved.optBoolean("cellTheme"),"theme flag lost on relaunch");
            saved.remove("cellTheme");onMain(()->{activity.applyEditorForTest(saved.toString());return null;});
            check(!new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest())).optBoolean("cellTheme"),"a project from before 592 must keep its own colour matching");
        }finally{close();}
    }
    // ---------------------------------------------------------------- in-process cases
    void inProcess(java.util.Map<String,StageCase> cases){
        cases.put("library_styled_preview_save_reopen_repair",this::libraryPreview);
        cases.put("guided_tour_589_demo_end_to_end",this::guidedTour);
        cases.put("m590_signature_styles_render_export_reopen",this::signatureStyles);
        cases.put("m597_new_styles_render_export_reopen",this::signatureStyles597);
        cases.put("m592_cell_styles_open_themed",this::cellThemes);
        cases.put("m593_full_screen_style_buttons",this::fullScreenStyleButtons);
        cases.put("m596_show_all_layers",this::showAllLayers);
        cases.put("m596_export_page_and_first_previews",this::exportPage);
        cases.put("m596_colors_page_follows_artwork",this::colorsPage);
        cases.put("crop_rotation_dialog_pixels_and_cancel",this::cropRotationDialog);
        cases.put("m11_marks_refresh_preserves_panel",this::marksRefresh);
        cases.put("m7_b1_status_follows_style",this::b1);
        cases.put("m7_b2_subtitle_keeps_project_name",this::b2);
        cases.put("m7_b3_failed_import_restores_status",this::b3);
        cases.put("m7_b8_unchanged_slider_release_no_render",this::b8);
        cases.put("m11_slider_accessibility_undo",this::sliderAccessibilityUndo);
        cases.put("m582_slider_drag_back_keeps_redo",this::sliderDragBackKeepsRedo);
        cases.put("m582_render_during_drag_keeps_gesture",this::renderDuringDragKeepsGesture);
        cases.put("m582_cmyk_delete_keeps_dormant_accents",this::cmykDeleteKeepsDormantAccents);
        cases.put("m582_spot_move_keeps_hue",this::spotMoveKeepsHue);
        cases.put("m582_legacy_cut_width_floor",this::legacyCutWidthFloor);
        cases.put("m582_named_palette_hue",this::namedPaletteHue);
        cases.put("m582_cmyk_solid_base_keeps_accents",this::cmykSolidBaseKeepsAccents);
        cases.put("m582_layer_count_refreshes_panel",this::layerCountRefreshesPanel);
        cases.put("m582_spacing_updates_base_screen",this::spacingUpdatesBaseScreen);
        cases.put("m7_b11_b12_workspace_switch_keeps_final_artwork",this::b12);
        cases.put("m8_f2_style_picker_cancel_restores_workspace",this::f2);
        cases.put("m8_f3_unsaved_project_label_survives_relaunch",this::f3);
        cases.put("m584_retired_single_line_project_recovers",this::retiredSingleLineProject);
        cases.put("m586_export_panel_follows_render_readiness",this::exportPanelFollowsReadiness);
        cases.put("m588_glass_pane_detail_every_setting",this::glassPaneDetailEverySetting);
    }
    /** 590 to 592: every signature style, chosen in the picker, reaches cut-ready artwork and prepares a qualified export from a
     * real portrait; the last one is still selected after a relaunch. */
    void signatureStyles()throws Exception{signatureStyles(0);}
    /** 597: only the newest styles, for a physical tablet. */
    void signatureStyles597()throws Exception{signatureStyles(VinylStyleSuite.KENTE_CHECKS);}
    private void signatureStyles(int first)throws Exception{
        requireSandbox();launch();
        try{
            Bitmap photo;
            try(java.io.InputStream file=in.getContext().getAssets().open("astronaut-590.jpg")){photo=android.graphics.BitmapFactory.decodeStream(file);}
            check(photo!=null,"fixture photo");
            onMain(()->{activity.importPhotoForTest(photo,false);activity.selectWorkspaceForTest(2);return null;});
            check(waitSettled(90_000),"import did not settle");
            java.io.File dir=new java.io.File(activity.getExternalFilesDir(null),"m590");dir.mkdirs();
            for(int id:VinylStyleSuite.SIGNATURE_STYLES){
                if(id<first)continue;
                final String name=VinylStyleSuite.NAMES[id];long t0=SystemClock.elapsedRealtime();
                style(StudioThumbnailRegistry.newStyle(id));check(waitSettled(120_000),name+" did not settle");
                long ms=SystemClock.elapsedRealtime()-t0;String st=onMain(()->activity.alternateStatusForTest());
                check(onMain(()->activity.specialtyFinalReadyForTest()),name+" has no final artwork: "+st);
                byte[] art=onMain(()->activity.captureVisibleArtworkForTest());
                try(java.io.OutputStream o=new java.io.FileOutputStream(new java.io.File(dir,id+".png"))){o.write(art);}
                final String folder="m590/export-"+id;
                onMain(()->{activity.privateExportFolderForTest(folder);activity.exportToForTest(StudioActivity.DEST_PRIVATE_FOR_TEST);return null;});
                long end=SystemClock.elapsedRealtime()+120_000;
                while(SystemClock.elapsedRealtime()<end&&(onMain(()->activity.exportBusyForTest())||onMain(()->activity.exportResultForTest()).isEmpty()))SystemClock.sleep(80);
                String result=onMain(()->activity.exportResultForTest());
                onMain(()->{activity.discardExportForTest();return null;});
                Runtime rt=Runtime.getRuntime();
                android.util.Log.i("VinylPerf","m590 "+id+" "+name+" "+ms+"ms java"+((rt.totalMemory()-rt.freeMemory())>>20)+"MB "+result+" | "+st.replace('\n',' '));
                check(result.startsWith("PRIVATE qualified=true critical=0 narrow=0"),name+" export: "+result);
            }
        }finally{close();}
        launch();
        try{
            check(waitSettled(120_000),"relaunched project did not settle");
            check(onMain(()->activity.currentStyleNameForTest()).contains(VinylStyleSuite.NAMES[VinylStyleSuite.TANGRAM]),"style lost on relaunch: "+onMain(()->activity.currentStyleNameForTest()));
        }finally{close();}
    }
    /** Keys whose value differs between two editor snapshots. */
    private static java.util.Set<String> changedKeys(org.json.JSONObject a,org.json.JSONObject b){
        java.util.TreeSet<String> out=new java.util.TreeSet<>();
        java.util.Iterator<String> it=a.keys();
        while(it.hasNext()){String k=it.next();if(!String.valueOf(a.opt(k)).equals(String.valueOf(b.opt(k))))out.add(k);}
        it=b.keys();while(it.hasNext()){String k=it.next();if(!a.has(k))out.add(k);}
        return out;
    }
    /** 584: a project saved with a retired Single Line style (Moore) opens with its photo, crop,
     * colors and settings intact, shows a notice, keeps the stored style through save/reopen and
     * undo, and changes only when the user chooses a replacement. Fails on 583, where the project
     * reopened directly into the Moore renderer. */
    void retiredSingleLineProject() throws Exception {
        requireSandbox();launch();
        StudioProjectLibrary library=StudioProjectLibrary.shared(in.getTargetContext().getFilesDir());
        String id=null;
        try{
            importPortrait();
            // A 583 Moore project is a Single Line project: same style flags as a supported line
            // (Spiral), only the stored line name differs. Higher-precedence styles (suite,
            // tessellation, tonal...) would rightly win over a stored line name.
            style("single.spiral");
            check(waitSettled(120_000),"Single Line control style did not settle");
            org.json.JSONObject base=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest()));
            check("SPIRAL".equals(base.optString("continuousStyleName")),"control is not a Single Line project");
            // Distinctive user state that must survive: a manual swatch.
            // A manual swatch is stored as its hue base (final colors are recomputed from it on load).
            org.json.JSONArray tess=base.getJSONArray("tessellationColors");tess.put(2,0xff3a7d44);
            org.json.JSONArray hueBase=base.optJSONArray("tessellationHueBaseColors");
            if(hueBase!=null)hueBase.put(2,0xff3a7d44);
            base.put("tessellationHueDegrees",0);
            // Control: what a plain snapshot round trip normally rewrites.
            String plain=base.toString();
            // Opening a project applies it and renders (as the library open path does).
            onMain(()->{activity.applyEditorForTest(plain);activity.requestRenderForTest();return null;});
            check(waitSettled(90_000),"control project did not settle");
            java.util.Set<String> normal=changedKeys(base,new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest())));
            check(!onMain(()->activity.retiredLineNoticeShowingForTest()),"notice shown for a supported project");

            org.json.JSONObject legacy=new org.json.JSONObject(plain);legacy.put("continuousStyleName","MOORE");
            check(StudioActivity.projectStyleLabelForTest(legacy.toString()).startsWith("Moore (retired)"),"library label hides retirement");
            onMain(()->{activity.applyEditorForTest(legacy.toString());activity.requestRenderForTest();return null;});
            check(waitSettled(90_000),"retired project did not settle");
            in.waitForIdleSync();SystemClock.sleep(300);in.waitForIdleSync();
            check(onMain(()->activity.retiredLineNoticeShowingForTest()),"retired style notice not shown");
            onMain(()->{activity.dismissRetiredLineNoticeForTest();return null;});
            check("MOORE".equals(onMain(()->activity.retiredLineStyleForTest())),"retired style not remembered");
            // The editor subtitle names the retired style (the status line is replaced by the render
            // summary, as for every render). Export file names keep the pattern that is actually
            // rendered, so currentStyleName() is not the user-facing name.
            String subtitle=onMain(()->activity.editorSubtitleForTest());
            check(subtitle.contains("Moore (retired)"),"editor subtitle does not name the retired style: "+subtitle);
            org.json.JSONObject opened=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest()));
            check("MOORE".equals(opened.optString("continuousStyleName")),"stored style silently converted");
            java.util.Set<String> changed=changedKeys(legacy,opened);changed.removeAll(normal);
            check(changed.isEmpty(),"retired project lost or changed settings: "+changed);
            check(opened.getJSONArray("tessellationColors").getInt(2)==0xff3a7d44,"manual swatch lost");
            check(!onMain(()->activity.activateStyleForTest("single.moore")),"retired Moore still in the style picker");
            for(String key:new String[]{"single.hilbert","single.gosper","single.peano","single.wunderlich","single.coil"})
                check(!onMain(()->activity.activateStyleForTest(key)),"retired style still in the picker: "+key);

            // Save and reopen: still the retired style, nothing converted.
            onMain(()->{activity.saveLibraryForTest("Retired Moore test");return null;});
            long end=SystemClock.elapsedRealtime()+60_000;
            while(SystemClock.elapsedRealtime()<end&&(id=onMain(()->activity.libraryIdForTest()))==null)SystemClock.sleep(150);
            check(id!=null,"retired project was not saved");
            SystemClock.sleep(1500);
            final String savedId=id;
            onMain(()->{activity.restorePristineEditorForTest();return null;});
            onMain(()->{activity.openLibraryForTest(savedId,"Retired Moore test");return null;});
            check(waitSettled(90_000),"reopened retired project did not settle");
            end=SystemClock.elapsedRealtime()+10_000;
            while(SystemClock.elapsedRealtime()<end&&!onMain(()->activity.retiredLineNoticeShowingForTest()))SystemClock.sleep(100);
            check(onMain(()->activity.retiredLineNoticeShowingForTest()),"notice not shown on reopen");
            onMain(()->{activity.dismissRetiredLineNoticeForTest();return null;});
            org.json.JSONObject reopened=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest()));
            check("MOORE".equals(reopened.optString("continuousStyleName")),"save/reopen converted the retired style");
            check(reopened.getJSONArray("tessellationColors").getInt(2)==0xff3a7d44,"manual swatch lost on reopen");

            // The user chooses the replacement; undo returns to the untouched retired project quietly.
            onMain(()->{activity.checkpointForTest();return null;});
            style("single.spiral");
            check(waitSettled(120_000),"replacement style did not settle");
            check("SPIRAL".equals(new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest())).optString("continuousStyleName")),"replacement not applied");
            check(onMain(()->activity.retiredLineStyleForTest())==null,"retired name kept after replacement");
            onMain(()->{activity.undoForTest();return null;});
            check(waitSettled(90_000),"undo did not settle");
            check("MOORE".equals(new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest())).optString("continuousStyleName")),"undo lost the retired project style");
            check(!onMain(()->activity.retiredLineNoticeShowingForTest()),"undo re-opened the notice");
        }finally{
            if(activity!=null)onMain(()->{activity.dismissRetiredLineNoticeForTest();activity.restorePristineEditorForTest();return null;});
            close();if(id!=null)library.delete(id);
        }
    }
    /** Locate actual visible production-dialog controls, not private crop internals. */
    private static View cropControl(View v,String label){
        if(label.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
        if(v instanceof android.widget.TextView&&label.contentEquals(((android.widget.TextView)v).getText()))return v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                View found=cropControl(group.getChildAt(i),label);
                if(found!=null)return found;
            }
        }
        return null;
    }
    /** Wait for the production dialog to own the input window and for the target
     * to be laid out at a stable screen position. A main-queue idle alone is not
     * a WindowManager focus or input-channel synchronization point. */
    private void tapCrop(android.app.Dialog dialog,String label)throws Exception{
        long deadline=SystemClock.elapsedRealtime()+8000;
        int[] position=null,previous=null;
        while(SystemClock.elapsedRealtime()<deadline){
            in.waitForIdleSync();
            int[] current=onMain(()->{
                if(!dialog.isShowing()||dialog.getWindow()==null)return null;
                View decor=dialog.getWindow().getDecorView();
                if(!decor.isAttachedToWindow()||!decor.hasWindowFocus())return null;
                View view=cropControl(decor,label);
                android.graphics.Rect visible=new android.graphics.Rect();
                if(view==null||!view.isShown()||!view.isEnabled()||!view.isClickable()||
                    !view.getGlobalVisibleRect(visible)||visible.width()<1||visible.height()<1)return null;
                int[] location=new int[2];view.getLocationOnScreen(location);
                return new int[]{location[0]+view.getWidth()/2,location[1]+view.getHeight()/2};
            });
            if(current!=null&&java.util.Arrays.equals(current,previous)){position=current;break;}
            previous=current;
            SystemClock.sleep(60);
        }
        check(position!=null,"Crop window not focused or control not usable: "+label+"; "+cropOrientation(dialog));
        long now=SystemClock.uptimeMillis();
        MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,position[0],position[1],0);
        down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
        try{in.sendPointerSync(down);}finally{down.recycle();}
        // Use actual elapsed event times, rather than a future-dated ACTION_UP.
        SystemClock.sleep(55);
        MotionEvent up=MotionEvent.obtain(now,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,position[0],position[1],0);
        up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
        try{in.sendPointerSync(up);}finally{up.recycle();}
        in.waitForIdleSync();
    }
    private String cropOrientation(android.app.Dialog dialog)throws Exception{
        return onMain(()->{
            if(!dialog.isShowing()||dialog.getWindow()==null)return "dialog closed";
            View view=dialog.getWindow().getDecorView().findViewWithTag("crop_orientation_readout");
            return view instanceof android.widget.TextView?((android.widget.TextView)view).getText().toString():"orientation missing";
        });
    }
    private void expectCropOrientation(android.app.Dialog dialog,int degrees)throws Exception{
        long deadline=SystemClock.elapsedRealtime()+3000;
        String observed="";
        while(SystemClock.elapsedRealtime()<deadline){
            observed=cropOrientation(dialog);
            if(observed.startsWith(degrees+"° · "))return;
            SystemClock.sleep(50);
        }
        throw new AssertionError("Crop orientation expected "+degrees+" degrees; observed "+observed);
    }
    /** Exactly one injected tap per expected turn. Never retry a behavioral failure. */
    private void rotateCrop(android.app.Dialog dialog,boolean clockwise,int expectedDegrees)throws Exception{
        tapCrop(dialog,clockwise?"Rotate photo right 90 degrees":"Rotate photo left 90 degrees");
        expectCropOrientation(dialog,expectedDegrees);
    }
    private void finishCrop(android.app.Dialog dialog,String action)throws Exception{
        tapCrop(dialog,action);
        long deadline=SystemClock.elapsedRealtime()+3000;
        while(SystemClock.elapsedRealtime()<deadline){
            if(onMain(()->!dialog.isShowing())){in.waitForIdleSync();return;}
            SystemClock.sleep(50);
        }
        throw new AssertionError("Crop dialog did not close after "+action+"; "+cropOrientation(dialog));
    }
    /** 589: the whole tour with only its main button, on the real editor and the demo photo. */
    void guidedTour()throws Exception{
        requireSandbox();launch();
        onMain(()->{activity.closeProjectForTest();return null;});in.waitForIdleSync();
        final String exportBefore=onMain(()->activity.exportResultForTest());
        final GuidedTour tour=onMain(()->activity.startGuidedTourForTest(true));
        java.util.List<String> seen=new java.util.ArrayList<>();int presses=0;
        while(onMain(tour::running)){
            check(++presses<60,"tour did not finish: "+seen);
            final GuidedTourPlan.Step step=onMain(tour::step);
            if(!seen.contains(step.name()))seen.add(step.name());
            android.util.Log.i("VinylTour","step "+step+" press "+presses);
            if(step==GuidedTourPlan.Step.RESULT){
                check(waitSettled(120_000),"demo render did not settle");
                check("TONAL_STENCIL".equals(onMain(()->activity.styleKeyForTest())),"tour picked "+onMain(()->activity.styleKeyForTest()));
            }
            if(step!=GuidedTourPlan.Step.WELCOME&&step!=GuidedTourPlan.Step.FINISH){
                boolean visible=false;long end=SystemClock.elapsedRealtime()+15_000;
                while(!visible&&SystemClock.elapsedRealtime()<end){visible=onMain(tour::targetVisibleForTest);if(!visible)SystemClock.sleep(100);}
                check(visible,"nothing to point at in "+step);
            }
            onMain(()->{tour.primaryForTest();return null;});SystemClock.sleep(300); // The overlay animates: never wait for idle.
            if(step==GuidedTourPlan.Step.SNIP)check(onMain(()->activity.workspaceForTest())==0,"Snip demonstration left Prepare");
        }
        check(seen.size()==GuidedTourPlan.Step.values().length,"steps seen: "+seen);
        check(onMain(()->activity.selectedTonalLayerForTest())==-1,"tour left a single sheet showing");
        check(java.util.Objects.equals(exportBefore,onMain(()->activity.exportResultForTest())),"tour exported something");
        android.content.SharedPreferences prefs=activity.getPreferences(android.content.Context.MODE_PRIVATE);
        check(prefs.getBoolean(VinylQuickStartGuide.KEY_SEEN,false),"tour not recorded as seen");
        // Looking around an open project changes nothing in it.
        check(waitSettled(120_000),"render before look-around");
        String before=onMain(()->activity.editorSnapshotForTest());
        final GuidedTour look=onMain(()->activity.startGuidedTourForTest(false));presses=0;
        while(onMain(look::running)){check(++presses<60,"look-around did not finish");onMain(()->{look.primaryForTest();return null;});SystemClock.sleep(300);}
        android.util.Log.i("VinylTour","look-around done");
        check(before.equals(onMain(()->activity.editorSnapshotForTest())),"look-around edited the project");
        close();
    }
    void cropRotationDialog()throws Exception{
        requireSandbox();
        // Explicit fixture precondition: this case exercises Crop after the
        // welcome tour, not onboarding. Set only the sandbox Activity's guide
        // preferences before launch; production startup behavior is unchanged.
        // Activity.getPreferences uses getLocalClassName(), not getSimpleName().
        // The perf applicationId is suffixed, while the Java activity class is
        // not. Therefore its actual Activity preferences use the FULL class name.
        android.content.Context target=in.getTargetContext();
        String packageName=target.getPackageName(),className=StudioActivity.class.getName();
        String prefix=packageName+".";
        String prefsName=className.startsWith(prefix)?className.substring(prefix.length()):className;
        final String fixtureKey="crop_test_prelaunch_token";
        final String token=Long.toString(SystemClock.elapsedRealtimeNanos());
        android.content.SharedPreferences prefs=target.getSharedPreferences(prefsName,android.content.Context.MODE_PRIVATE);
        check(prefs.edit().putBoolean(VinylQuickStartGuide.KEY_SEEN,true)
            .putBoolean(VinylQuickStartGuide.KEY_TIPS,false).putString(fixtureKey,token)
            .commit(),"crop fixture preferences");
        launch();
        // A unique token proves that the pre-launch seed and Activity really
        // share one preference store, rather than relying on an onboarding flag
        // that onCreate could independently set.
        check(onMain(()->prefsName.equals(activity.getLocalClassName())&&
            token.equals(activity.getPreferences(android.content.Context.MODE_PRIVATE).getString(fixtureKey,null))&&
            activity.getPreferences(android.content.Context.MODE_PRIVATE).getBoolean(VinylQuickStartGuide.KEY_SEEN,false)),
            "Crop fixture preferences mismatch: seeded "+prefsName+"; actual "+onMain(()->activity.getLocalClassName()));
        check(prefs.edit().remove(fixtureKey).commit(),"crop fixture token cleanup");
        long hostDeadline=SystemClock.elapsedRealtime()+15000;
        boolean hostFocused=false;
        while(SystemClock.elapsedRealtime()<hostDeadline){
            hostFocused=onMain(()->!activity.isFinishing()&&activity.getWindow().getDecorView().hasWindowFocus());
            if(hostFocused)break;
            SystemClock.sleep(100);
        }
        if(!hostFocused){
            String state=onMain(()->{
                android.app.KeyguardManager kg=(android.app.KeyguardManager)activity.getSystemService(android.content.Context.KEYGUARD_SERVICE);
                android.os.PowerManager pm=(android.os.PowerManager)activity.getSystemService(android.content.Context.POWER_SERVICE);
                View decor=activity.getWindow().getDecorView();
                return "attached="+decor.isAttachedToWindow()+", shown="+decor.isShown()+
                    ", finishing="+activity.isFinishing()+", destroyed="+activity.isDestroyed()+
                    ", focus="+decor.hasWindowFocus()+", keyguard="+(kg==null?"unknown":kg.isKeyguardLocked())+
                    ", interactive="+(pm==null?"unknown":pm.isInteractive());
            });
            throw new AssertionError("Crop host activity never gained focus before opening dialog: "+state);
        }
        final Bitmap source=Bitmap.createBitmap(24,16,Bitmap.Config.ARGB_8888);
        for(int y=0;y<16;y++)for(int x=0;x<24;x++)source.setPixel(x,y,Color.rgb(x*9,y*15,(x*3+y*7)&255));
        final int[] original=new int[24*16];source.getPixels(original,0,24,0,0,24,16);
        final PhotoCropEditor.CropResult[] accepted={null};
        final int[] canceled={0};
        android.app.Dialog dialog=null;
        try{
            // Partial crop in source coordinates: x=6..17, y=4..11.
            float[] prior={.25f,.25f,.75f,.75f};
            dialog=onMain(()->PhotoCropEditor.show(activity,source,prior,0,0,false,r->accepted[0]=r,()->canceled[0]++));
            rotateCrop(dialog,true,90);
            finishCrop(dialog,"Apply");
            PhotoCropEditor.CropResult result=onMain(()->accepted[0]);
            check(result!=null&&result.quarterTurns==1&&!result.circular,"right rotation not applied");
            try{
                check(result.bitmap.getWidth()==8&&result.bitmap.getHeight()==12,"rotated crop dimensions");
                for(int y=0;y<12;y++)for(int x=0;x<8;x++)
                    check(result.bitmap.getPixel(x,y)==original[(11-x)*24+6+y],"clockwise crop pixel "+x+","+y);
            }finally{result.bitmap.recycle();}
            // Reframe using saved orientation/bounds, then reverse it.
            final float[] oriented=result.bounds;
            accepted[0]=null;
            dialog=onMain(()->PhotoCropEditor.show(activity,source,oriented,0,1,false,r->accepted[0]=r,()->canceled[0]++));
            rotateCrop(dialog,false,0);
            finishCrop(dialog,"Apply");
            PhotoCropEditor.CropResult restored=onMain(()->accepted[0]);
            check(restored!=null&&restored.quarterTurns==0,"left rotation not applied");
            try{
                check(restored.bitmap.getWidth()==12&&restored.bitmap.getHeight()==8,"inverse crop dimensions");
                for(int y=0;y<8;y++)for(int x=0;x<12;x++)
                    check(restored.bitmap.getPixel(x,y)==original[(y+4)*24+x+6],"inverse crop pixel "+x+","+y);
            }finally{restored.bitmap.recycle();}
            // Four turns with a non-square aspect lock must not shrink the frame.
            float[] anchor=PhotoCropMath.fitAspect(prior,24,16,.8f);
            int[] expected=PhotoCropMath.pixelBounds(anchor,24,16);
            accepted[0]=null;
            dialog=onMain(()->PhotoCropEditor.show(activity,source,prior,.8f,0,false,r->accepted[0]=r,()->canceled[0]++));
            expectCropOrientation(dialog,0);
            for(int i=0;i<4;i++)rotateCrop(dialog,true,((i+1)%4)*90);
            finishCrop(dialog,"Apply");
            PhotoCropEditor.CropResult locked=onMain(()->accepted[0]);
            check(locked!=null&&locked.quarterTurns==0&&!locked.circular,"locked orientation cycle: "+(locked==null?"no crop result":locked.quarterTurns+" turns, circle="+locked.circular));
            try{
                check(locked.bitmap.getWidth()==expected[2]&&locked.bitmap.getHeight()==expected[3],"locked crop shrank after four turns");
                for(int y=0;y<expected[3];y++)for(int x=0;x<expected[2];x++)
                    check(locked.bitmap.getPixel(x,y)==original[(y+expected[1])*24+x+expected[0]],"locked crop pixel changed");
            }finally{if(locked.bitmap!=source)locked.bitmap.recycle();}
            accepted[0]=null;
            dialog=onMain(()->PhotoCropEditor.show(activity,source,null,0,0,true,r->accepted[0]=r,()->canceled[0]++));
            rotateCrop(dialog,true,90);
            finishCrop(dialog,"Apply");
            PhotoCropEditor.CropResult circle=onMain(()->accepted[0]);
            check(circle!=null&&circle.circular&&circle.quarterTurns==1,"circle rotation not retained");
            try{
                Bitmap b=circle.bitmap;int w=b.getWidth(),h=b.getHeight();
                check(w==h&&w>=8,"rotated circle not square");
                check(Color.alpha(b.getPixel(0,0))==0&&Color.alpha(b.getPixel(w-1,0))==0&&
                      Color.alpha(b.getPixel(0,h-1))==0&&Color.alpha(b.getPixel(w-1,h-1))==0,"circle corners not transparent");
                check(Color.alpha(b.getPixel(w/2,h/2))==255,"circle center lost");
            }finally{circle.bitmap.recycle();}
            accepted[0]=null;
            dialog=onMain(()->PhotoCropEditor.show(activity,source,null,0,0,false,r->accepted[0]=r,()->canceled[0]++));
            rotateCrop(dialog,true,90);
            finishCrop(dialog,"Cancel");
            check(onMain(()->accepted[0]==null&&canceled[0]==1),"cancel committed crop");
            int[] after=new int[original.length];source.getPixels(after,0,24,0,0,24,16);
            check(java.util.Arrays.equals(original,after),"source photograph changed");
        }finally{
            final android.app.Dialog active=dialog;
            if(active!=null)onMain(()->{if(active.isShowing())active.dismiss();return null;});
            source.recycle();close();
        }
    }
    /** Real Bitmap/Canvas/JPEG and project library, not a source-text check. */
    void libraryPreview() throws Exception {
        requireSandbox();launch();
        StudioProjectLibrary library=StudioProjectLibrary.shared(in.getTargetContext().getFilesDir());
        String id=null;
        try{
            importPortrait();
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.PRISMATIC_DIAGONAL));
            check(waitSettled(120_000),"Prismatic artwork did not settle");
            onMain(()->{activity.zoomToForTest(1f);return null;});
            in.waitForIdleSync();
            byte[] visible=onMain(()->activity.captureVisibleArtworkForTest());
            onMain(()->{activity.saveLibraryForTest("Library preview test");return null;});
            long end=SystemClock.elapsedRealtime()+120_000;
            while(SystemClock.elapsedRealtime()<end){
                id=onMain(()->activity.libraryIdForTest());
                if(id!=null&&library.preview(id).isFile())break;
                SystemClock.sleep(150);
            }
            check(id!=null&&library.preview(id).isFile(),"no saved preview JPEG");
            final String savedId=id;
            byte[] jpeg=java.nio.file.Files.readAllBytes(library.preview(id).toPath());
            Bitmap source=portrait();
            try{
                double artworkError=previewDifference(jpeg,visible);
                double sourceError=previewDifference(jpeg,StudioProjectThumbnails.encode(source));
                check(artworkError<30.0,"saved preview differs from actual artwork: "+artworkError);
                check(artworkError+3.0<sourceError,"saved preview closer to source photo than artwork: "+artworkError+" / "+sourceError);
            }finally{source.recycle();}
            Bitmap decoded=android.graphics.BitmapFactory.decodeByteArray(jpeg,0,jpeg.length);
            check(decoded!=null&&decoded.getWidth()==360&&decoded.getHeight()==360,"invalid styled JPEG");
            // Actual nonuniform artwork, not a blank placeholder.
            int min=255,max=0;for(int y=30;y<330;y+=9)for(int x=30;x<330;x+=9){
                int c=decoded.getPixel(x,y);int l=(Color.red(c)+Color.green(c)+Color.blue(c))/3;
                min=Math.min(min,l);max=Math.max(max,l);
            }
            decoded.recycle();check(max-min>30,"blank styled preview");
            String digest=library.archiveDigest(id);
            long modified=library.get(id).modified;
            check(library.preview(id).delete(),"could not simulate missing preview");
            onMain(()->{activity.openLibraryForTest(savedId,"Library preview test");return null;});
            end=SystemClock.elapsedRealtime()+150_000;
            while(SystemClock.elapsedRealtime()<end&&!library.preview(id).isFile())SystemClock.sleep(150);
            check(library.preview(id).isFile(),"opening project did not regenerate missing preview");
            check(digest.equals(library.archiveDigest(id))&&modified==library.get(id).modified,"repair rewrote editable archive");
            StudioProjectLibrary.Entry entry=library.get(id);
            android.widget.ImageView view=onMain(()->{
                android.widget.ImageView image=new android.widget.ImageView(activity);
                activity.bindLibraryForTest(entry,image);return image;
            });
            end=SystemClock.elapsedRealtime()+10_000;
            boolean displayed=false;
            while(SystemClock.elapsedRealtime()<end){
                displayed=onMain(()->view.getDrawable() instanceof android.graphics.drawable.BitmapDrawable&&
                    ((android.graphics.drawable.BitmapDrawable)view.getDrawable()).getBitmap().getWidth()==360);
                if(displayed)break;SystemClock.sleep(100);
            }
            check(displayed,"library card did not decode repaired preview");
            byte[] shown=onMain(()->{
                Bitmap b=((android.graphics.drawable.BitmapDrawable)view.getDrawable()).getBitmap();
                java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
                check(b.compress(Bitmap.CompressFormat.PNG,100,bytes),"gallery bitmap encode");
                return bytes.toByteArray();
            });
            check(previewDifference(shown,java.nio.file.Files.readAllBytes(library.preview(id).toPath()))<8.0,
                "gallery displayed different pixels from persisted artwork");
        }finally{close();if(id!=null)library.delete(id);}
    }
    private static double previewDifference(byte[] a,byte[] b){
        Bitmap x=android.graphics.BitmapFactory.decodeByteArray(a,0,a.length);
        Bitmap y=android.graphics.BitmapFactory.decodeByteArray(b,0,b.length);
        check(x!=null&&y!=null,"invalid preview comparison");
        try{
            check(x.getWidth()==360&&x.getHeight()==360&&y.getWidth()==360&&y.getHeight()==360,"preview size");
            double error=0;int samples=0;
            // Sample the interior to avoid 1-pixel screen rasterization/crop differences.
            for(int row=30;row<330;row+=3)for(int col=30;col<330;col+=3){
                int p=x.getPixel(col,row),q=y.getPixel(col,row);
                error+=Math.abs(Color.red(p)-Color.red(q))+Math.abs(Color.green(p)-Color.green(q))+Math.abs(Color.blue(p)-Color.blue(q));samples+=3;
            }
            return error/samples;
        }finally{x.recycle();y.recycle();}
    }
    /** M8 F2: cancelling the Style Picker returns tab and panel to the previous workspace. */
    void f2() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait();
            onMain(()->{activity.selectWorkspaceForTest(5);return null;});
            check(onMain(()->activity.workspaceForTest())==5,"not on Export");
            onMain(()->{activity.selectWorkspaceForTest(1);return null;});
            check(onMain(()->activity.stylePickerOpenForTest()),"Styles did not open the picker");
            onMain(()->{activity.cancelStylePickerForTest();return null;});
            long end=SystemClock.elapsedRealtime()+5_000;
            while(SystemClock.elapsedRealtime()<end&&(onMain(()->activity.stylePickerOpenForTest())||onMain(()->activity.workspaceForTest())==1))SystemClock.sleep(100);
            check(!onMain(()->activity.stylePickerOpenForTest()),"picker still open");
            int ws=onMain(()->activity.workspaceForTest());
            check(ws==5,"workspace after cancel is "+ws+", expected Export (5)");
        }finally{close();}
    }
    /** M8 F3: an unsaved imported project keeps its label after the activity is relaunched. */
    void f3() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait();
            check(onMain(()->activity.editorSubtitleForTest()).contains("Photo project"),"fixture: imported project label");
        }finally{close();}
        launch();
        try{
            check(waitSettled(120_000),"restored project did not settle");
            String subtitle=onMain(()->activity.editorSubtitleForTest());
            check(subtitle.contains("Photo project"),"relaunched subtitle lost the project label: '"+subtitle+"'");
        }finally{close();}
    }
    interface StageCase{void run() throws Exception;}

    private void requireSandbox(){if(!sandboxed())throw new AssertionError("SKIP-UNSAFE: run against com.halftonestudio.perf only");}

    /** B1: after switching style the Adjust status never shows the previous style's summary. */
    void b1() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait();
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.TRUCHET));
            check(waitSettled(120_000),"Truchet did not settle");
            String truchet=onMain(()->activity.alternateStatusForTest());
            check(!truchet.isEmpty(),"no Truchet status");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;}); // Adjust panel shows the status label
            style("multilayer.tonal");
            String during=onMain(()->activity.alternateStatusForTest());
            check(!during.equals(truchet),"status still shows the previous style immediately after switching: "+during);
            check(waitSettled(120_000),"Tonal did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});
            String after=onMain(()->activity.alternateStatusForTest()),label=onMain(()->activity.alternateStatusLabelForTest());
            check(!after.equals(truchet),"final status is the previous style's: "+after);
            check(label==null||label.equals(after),"Adjust label '"+label+"' differs from status '"+after+"'");
        }finally{close();}
    }

    /** B2: a style carried over to a new photo is shown with the project's name, not instead of it. */
    void b2() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait();
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.TRUCHET));
            check(waitSettled(120_000),"Truchet did not settle");
            importPortrait(); // new photo, Truchet still selected
            String subtitle=onMain(()->activity.editorSubtitleForTest());
            check(subtitle.contains("Photo project"),"subtitle hides the project name: '"+subtitle+"'");
            check(subtitle.contains(VinylStyleSuite.NAMES[VinylStyleSuite.TRUCHET]),"subtitle lost the style: '"+subtitle+"'");
        }finally{close();}
    }

    /** B3: an unreadable import never leaves "Importing photo" behind. */
    void b3() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait(); // a settled project, so no restore render can overwrite the status
            Uri missing=Uri.parse("content://"+in.getTargetContext().getPackageName()+".sharedexports/missing/nothing.png");
            onMain(()->{activity.beginPhotoImportForTest(missing);return null;});
            String importing=in.getTargetContext().getString(R.string.quality_importing_photo_for_cropping);
            long end=SystemClock.elapsedRealtime()+15_000;String status="";
            while(SystemClock.elapsedRealtime()<end){
                status=onMain(()->activity.statusTextForTest());
                if(status.toLowerCase(java.util.Locale.ROOT).contains("failed"))break;SystemClock.sleep(100);
            }
            check(onMain(()->activity.renderSettledForTest()),"previous artwork not usable after the failed import");
            check(!status.equals(importing),"status stuck on '"+importing+"'");
            check(status.toLowerCase(java.util.Locale.ROOT).contains("failed"),"no clear failure message: '"+status+"'");
        }finally{close();}
    }

    /** B8: touching a slider without changing its value starts no render; a real change starts exactly one final request. */
    void b8() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait();
            style("multilayer.tonal");
            check(waitSettled(120_000),"Tonal did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});in.waitForIdleSync();SystemClock.sleep(400);
            SeekBar bar=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(bar!=null,"no slider in Adjust");
            int[] xy=new int[2];onMain(()->{bar.getLocationOnScreen(xy);return null;});
            int w=onMain(bar::getWidth),h=onMain(bar::getHeight),progress=onMain(bar::getProgress),max=onMain(bar::getMax);
            float pad=onMain(()->(float)bar.getPaddingLeft()),track=w-pad-onMain(()->(float)bar.getPaddingRight());
            float thumbX=xy[0]+pad+track*progress/(float)Math.max(1,max),y=xy[1]+h/2f;
            int before=onMain(()->activity.committedRenderRequestsForTest());
            int historyBefore=onMain(()->activity.undoDepthForTest());
            touch(thumbX,y,thumbX,y);
            SystemClock.sleep(300);
            int afterTap=onMain(()->activity.committedRenderRequestsForTest());
            int progressAfter=onMain(bar::getProgress);
            if(progressAfter==progress){
                check(afterTap==before,"unchanged slider release requested "+(afterTap-before)+" render(s)");
                check(onMain(()->activity.undoDepthForTest())==historyBefore,"unchanged touch added undo history");
            }
            check(waitSettled(120_000),"did not settle after tap");
            int beforeDrag=onMain(()->activity.committedRenderRequestsForTest());
            // 592: Detail opens at its maximum, so the drag goes down.
            touch(thumbX,y,Math.max(xy[0]+pad+2,thumbX-track*.15f),y);
            int afterDrag=onMain(()->activity.committedRenderRequestsForTest());
            check(onMain(bar::getProgress)!=progressAfter,"drag did not change the slider");
            check(afterDrag-beforeDrag==1,"a drag+release requested "+(afterDrag-beforeDrag)+" committed renders, expected exactly 1");
            check(waitSettled(120_000),"did not settle after drag");
        }finally{close();}
    }
    /** Real accessibility action, followed by editor Undo and restored thumb position. */
    void sliderAccessibilityUndo()throws Exception{
        requireSandbox();launch();
        try{
            importPortrait();style("multilayer.tonal");
            check(waitSettled(120_000),"Tonal did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});in.waitForIdleSync();
            SeekBar bar=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(bar!=null,"no slider in Adjust");
            int start=onMain(bar::getProgress),max=onMain(bar::getMax);
            check(max>0,"slider has no range");
            int target=start<max?start+1:start-1;
            int before=onMain(()->activity.undoDepthForTest());
            boolean accepted=onMain(()->{
                Bundle args=new Bundle();
                args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,target);
                return bar.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args);
            });
            check(accepted&&onMain(bar::getProgress)==target,"accessibility adjustment failed");
            check(onMain(()->activity.undoDepthForTest())==Math.min(40,before+1),"accessibility adjustment did not checkpoint");
            check(waitSettled(120_000),"accessibility render did not settle");
            onMain(()->{activity.undoForTest();return null;});
            in.waitForIdleSync();
            SeekBar restored=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(restored!=null&&onMain(restored::getProgress)==start,"Undo did not restore slider");
        }finally{close();}
    }
    /** 582 audit 9: after Undo, a real touch drag that leaves the starting value and
     * returns to it is not an edit: it must keep Redo and add no undo entry, yet still
     * leave settled artwork. A real accessibility change before it stays undoable. */
    void sliderDragBackKeepsRedo()throws Exception{
        requireSandbox();launch();
        try{
            importPortrait();style("multilayer.tonal");
            check(waitSettled(120_000),"Tonal did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});in.waitForIdleSync();SystemClock.sleep(400);
            SeekBar bar=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(bar!=null,"no slider in Adjust");
            int start=onMain(bar::getProgress),max=onMain(bar::getMax);
            check(max>=4,"slider range too small: "+max);
            int step=Math.max(1,max/6),target=start+step<=max?start+step:start-step;
            boolean accepted=onMain(()->{
                Bundle args=new Bundle();
                args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,target);
                return bar.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args);
            });
            check(accepted&&onMain(bar::getProgress)==target,"accessibility adjustment failed");
            check(waitSettled(120_000),"adjustment did not settle");
            onMain(()->{activity.undoForTest();return null;});in.waitForIdleSync();
            check(waitSettled(120_000),"undo did not settle");
            SeekBar again=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(again!=null&&onMain(again::getProgress)==start,"Undo did not restore slider");
            int redoBefore=onMain(()->activity.redoDepthForTest()),undoBefore=onMain(()->activity.undoDepthForTest());
            check(redoBefore>=1,"no redo entry after undo");
            int[] xy=new int[2];onMain(()->{again.getLocationOnScreen(xy);return null;});
            int w=onMain(again::getWidth),h=onMain(again::getHeight);
            float pad=onMain(()->(float)again.getPaddingLeft()),track=w-pad-onMain(()->(float)again.getPaddingRight());
            float thumbX=xy[0]+pad+track*start/(float)max,y=xy[1]+h/2f;
            float away=start<max/2?Math.min(xy[0]+w-pad-2,thumbX+track*.2f):Math.max(xy[0]+pad+2,thumbX-track*.2f);
            int requestsBefore=onMain(()->activity.committedRenderRequestsForTest());
            long t=SystemClock.uptimeMillis();
            in.sendPointerSync(MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,thumbX,y,0));
            int midway=-1;
            for(int i=1;i<=24;i++){
                float f=i<=12?i/12f:(24-i)/12f;
                in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,thumbX+(away-thumbX)*f,y,0));
                SystemClock.sleep(16);
                if(i==12)midway=onMain(again::getProgress);
            }
            in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,thumbX,y,0));
            in.waitForIdleSync();
            check(midway!=start,"drag never left the starting value (progress "+midway+")");
            check(onMain(again::getProgress)==start,"drag did not return to start: "+onMain(again::getProgress)+" vs "+start);
            check(onMain(()->activity.redoDepthForTest())==redoBefore,"drag-back destroyed redo");
            check(onMain(()->activity.undoDepthForTest())==undoBefore,"drag-back added an undo entry");
            check(onMain(()->activity.committedRenderRequestsForTest())-requestsBefore==1,"drag-back must still request exactly one settled render");
            check(waitSettled(120_000),"drag-back did not settle");
            onMain(()->{activity.redoForTest();return null;});in.waitForIdleSync();
            check(waitSettled(120_000),"redo did not settle");
            SeekBar redone=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(redone!=null&&onMain(redone::getProgress)==target,"Redo after drag-back did not restore the adjustment");
        }finally{close();}
    }
    /** 588: Stained Glass Pane detail at all 21 slider positions on the device, through the real slider
     * (accessibility set-progress, as TalkBack does). Each final render settles, shows cut-ready geometry
     * with nothing removed by cut preparation, and the status names its panes. Render-to-settle time and
     * the app's Java and native heap are logged (tag VinylPerf) for the 588 qualification record. */
    void glassPaneDetailEverySetting()throws Exception{
        requireSandbox();launch();
        try{
            importPortrait();style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.GLASS));
            check(waitSettled(120_000),"Stained Glass did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});in.waitForIdleSync();SystemClock.sleep(300);
            SeekBar first=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(first!=null,"no slider in Adjust");
            int max=onMain(first::getMax);
            check(max==20,"Pane detail slider has "+max+" steps, expected 20 (0..100 by 5)");
            StringBuilder log=new StringBuilder();
            for(int step=0;step<=max;step++){
                final int target=step;
                SeekBar bar=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
                check(bar!=null,"slider missing at step "+step);
                long t0=SystemClock.elapsedRealtime();
                if(onMain(bar::getProgress)!=target){
                    boolean accepted=onMain(()->{
                        Bundle args=new Bundle();
                        args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,target);
                        return bar.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args);
                    });
                    check(accepted,"Pane detail "+5*step+" not accepted");
                }
                check(waitSettled(180_000),"Pane detail "+5*step+" did not settle");
                long ms=SystemClock.elapsedRealtime()-t0;
                String st=onMain(()->activity.alternateStatusForTest());
                check(st.contains("physical panes"),"Pane detail "+5*step+": no pane summary: "+st);
                check(st.contains("Cut-ready geometry shown"),"Pane detail "+5*step+" is not cut-ready as generated: "+st);
                java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d+) physical panes").matcher(st);
                int panes=m.find()?Integer.parseInt(m.group(1)):-1;
                Runtime rt=Runtime.getRuntime();
                long javaMb=(rt.totalMemory()-rt.freeMemory())>>20,nativeMb=android.os.Debug.getNativeHeapAllocatedSize()>>20;
                log.append(String.format(java.util.Locale.US," d%d:%dpanes/%dms/java%dMB/native%dMB",5*step,panes,ms,javaMb,nativeMb));
            }
            android.util.Log.i("VinylPerf","m588 glass pane detail sweep"+log);
        }finally{close();}
    }
    /** 582: a suite-style render that finishes while the user is still dragging must not
     * rebuild the panel under the finger. That used to detach the SeekBar, cancel the
     * gesture mid-way and drop the rest of the drag. */
    void renderDuringDragKeepsGesture()throws Exception{
        requireSandbox();launch();
        try{
            importPortrait();style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.GLASS));
            check(waitSettled(120_000),"Stained Glass did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});in.waitForIdleSync();SystemClock.sleep(400);
            SeekBar bar=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(bar!=null,"no slider in Adjust");
            int start=onMain(bar::getProgress),max=onMain(bar::getMax);
            int[] xy=new int[2];onMain(()->{bar.getLocationOnScreen(xy);return null;});
            int w=onMain(bar::getWidth),h=onMain(bar::getHeight);
            float pad=onMain(()->(float)bar.getPaddingLeft()),track=w-pad-onMain(()->(float)bar.getPaddingRight());
            float x0=xy[0]+pad+track*start/(float)max,y=xy[1]+h/2f;
            float dir=start<max/2?1f:-1f,mid=x0+dir*track*.12f,end=x0+dir*track*.24f;
            int undoBefore=onMain(()->activity.undoDepthForTest());
            long t=SystemClock.uptimeMillis();
            in.sendPointerSync(MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x0,y,0));
            for(int i=1;i<=8;i++){in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,x0+(mid-x0)*i/8,y,0));SystemClock.sleep(16);}
            check(onMain(()->activity.sliderDraggingForTest()),"drag did not start");
            // Hold still until a draft render has published while the finger is down.
            long deadline=SystemClock.elapsedRealtime()+30_000;boolean published=false;
            while(SystemClock.elapsedRealtime()<deadline){
                if(onMain(()->activity.alternateReadyGenerationForTest())>=0){published=true;break;}
                SystemClock.sleep(50);
            }
            check(published,"no render published during the drag; case cannot exercise the defect");
            in.waitForIdleSync();SystemClock.sleep(200);
            check(onMain(bar::isAttachedToWindow),"render completion detached the slider under the finger");
            check(onMain(()->activity.sliderDraggingForTest()),"render completion cancelled the drag");
            for(int i=1;i<=8;i++){in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,mid+(end-mid)*i/8,y,0));SystemClock.sleep(16);}
            int expected=onMain(bar::getProgress);
            in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,end,y,0));
            in.waitForIdleSync();
            check(Math.abs(expected-start)>=Math.max(2,max/10),"second half of the drag was lost: "+start+" -> "+expected);
            check(onMain(()->activity.undoDepthForTest())==Math.min(40,undoBefore+1),"one drag must be one undo entry");
            check(waitSettled(120_000),"final render after the drag did not settle");
            SeekBar after=onMain(()->firstSeekBar(activity.getWindow().getDecorView()));
            check(after!=null&&onMain(after::getProgress)==expected,"refreshed panel does not show the released value");
        }finally{close();}
    }
    /** 582 audit P0#4: a legacy project saved below the 0.010 in software floor renders at
     * the floor (exactly the fresh project's cuts), keeps its saved value, and the cut panel
     * states the value in effect and the saved value. */
    void legacyCutWidthFloor()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic: a bench or failed case may leave e.g. an 11 in width
            importPortrait();style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            final float floor=VinylEngine.MINIMUM_CUT_WIDTH_MM;
            final String fresh=onMain(()->activity.editorSnapshotForTest());
            check(Math.abs(new org.json.JSONObject(fresh).getDouble("minimumMm")-floor)<1e-6,"fresh project must store the 0.010 in default");
            check(onMain(()->activity.renderedMinimumForTest())==floor,"fresh render minimum");
            final int[] freshCuts=onMain(()->activity.cutCountsForTest());
            check(freshCuts!=null&&freshCuts.length>0,"fresh cut counts");
            final org.json.JSONObject legacy=new org.json.JSONObject(fresh);legacy.put("minimumMm",.1);
            onMain(()->{activity.applyEditorForTest(legacy.toString());activity.requestRenderForTest();return null;});
            check(waitSettled(120_000),"legacy project did not settle");
            check(onMain(()->activity.cutMinimumForTest())==floor,"legacy minimum must take effect at the floor");
            int[] legacyCuts=onMain(()->activity.cutCountsForTest());
            check(java.util.Arrays.equals(freshCuts,legacyCuts),"legacy cuts "+java.util.Arrays.toString(legacyCuts)+" differ from the floor's "+java.util.Arrays.toString(freshCuts));
            float rendered=onMain(()->activity.renderedMinimumForTest());
            check(rendered==floor,"legacy render used "+rendered+" mm instead of the floor");
            double kept=new org.json.JSONObject(onMain(()->activity.editorSnapshotForTest())).getDouble("minimumMm");
            check(Math.abs(kept-.1)<1e-6,"saved legacy value rewritten to "+kept);
            onMain(()->{activity.openWorkspaceSubtoolForTest(5,2);return null;});in.waitForIdleSync();
            String panel=onMain(()->allText(activity.getWindow().getDecorView()));
            check(panel.contains("Minimum cut width in effect: 0.010 in")&&panel.contains("saved 0.004 in"),"cut panel must state the effective and saved values: "+panel);
            onMain(()->{activity.applyEditorForTest(fresh);activity.requestRenderForTest();return null;});
            check(waitSettled(120_000),"fresh project did not settle again");
            onMain(()->{activity.openWorkspaceSubtoolForTest(5,2);return null;});in.waitForIdleSync();
            panel=onMain(()->allText(activity.getWindow().getDecorView()));
            check(panel.contains("Minimum cut width in effect: 0.010 in")&&!panel.contains("This project saved"),"fresh cut panel: "+panel);
        }finally{close();}
    }
    private static String allText(View v){
        StringBuilder b=new StringBuilder();
        if(v instanceof android.widget.TextView&&v.isShown())b.append(((android.widget.TextView)v).getText()).append('\n');
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)b.append(allText(g.getChildAt(i)));}
        return b.toString();
    }
    private static int[] pick(int[] a,int... idx){int[] o=new int[idx.length];for(int i=0;i<idx.length;i++)o[i]=a[idx[i]];return o;}
    private void expectColors(int[] expected,String why)throws Exception{
        int[] actual=onMain(()->activity.layerColorsForTest());
        check(java.util.Arrays.equals(expected,actual),why+": expected "+hex(expected)+" got "+hex(actual));
    }
    private static String hex(int[] a){StringBuilder b=new StringBuilder("[");for(int v:a)b.append(Integer.toHexString(v)).append(' ');return b.append(']').toString();}
    /** 582 audit 5: CMYK 8 -> 6 parks two accents; deleting one ACTIVE accent at a nonzero
     * hue removes exactly that color; growing back restores the parked accents, exactly,
     * after Undo/Redo and after an editor snapshot round trip. */
    void cmykDeleteKeepsDormantAccents()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic: a bench or failed case may leave e.g. an 11 in width
            importPortrait();style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            onMain(()->{activity.cmykPresetForTest();activity.layerCountCommitForTest(8);return null;});
            check(onMain(()->activity.cmykModeForTest())&&onMain(()->activity.layerCountForTest())==8,"CMYK 8-layer setup");
            onMain(()->{activity.vinylHueForTest(40);return null;});
            int[] eight=onMain(()->activity.layerColorsForTest());   // Y C M A0 A1 A2 A3 K
            onMain(()->{activity.layerCountCommitForTest(6);return null;});
            expectColors(pick(eight,0,1,2,3,4,7),"8 -> 6");
            onMain(()->{activity.removeChosenLayerForTest(3);return null;});   // delete active A0
            int[] five=pick(eight,0,1,2,4,7);
            expectColors(five,"delete active accent A0");
            check(onMain(()->activity.vinylHueDegreesForTest())==40,"deletion changed the hue angle");
            onMain(()->{activity.layerCountCommitForTest(7);return null;});
            int[] seven=pick(eight,0,1,2,4,5,6,7);
            expectColors(seven,"grow 5 -> 7 must restore the two dormant accents");
            onMain(()->{activity.undoForTest();return null;});
            expectColors(five,"undo grow");
            onMain(()->{activity.redoForTest();return null;});
            expectColors(seven,"redo grow");
            onMain(()->{activity.undoForTest();return null;});
            String saved=onMain(()->activity.editorSnapshotForTest());
            onMain(()->{activity.applyEditorForTest(saved);return null;});
            expectColors(five,"snapshot round trip");
            onMain(()->{activity.layerCountCommitForTest(7);return null;});
            expectColors(seven,"dormant accents lost across the snapshot round trip");
            check(waitSettled(120_000),"CMYK render did not settle");
        }finally{close();}
    }
    static final String EXPORT_NOT_READY="Final artwork is not ready";
    /** 586 (SM-T510, release-exact R8 smoke): a project restored onto the Export panel, or Export
     * opened while a specialty style was still rendering, kept saying "Final artwork is not ready"
     * after the artwork was final, until the user left the panel and came back. Covers the suite
     * style render path (Vortex Maze) and the legacy specialty path (Tonal Stencil). Fails on
     * abf3cc0 (586 candidate 2). */
    void exportPanelFollowsReadiness()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic
            importPortrait();
            for(String key:new String[]{"maze.vortex","multilayer.tonal"}){
                // Same main-thread turn: the Export panel is built before the new style is final.
                String opened=onMain(()->{
                    if(!activity.activateStyleForTest(key))return "style not in picker";
                    activity.openWorkspaceSubtoolForTest(5,3);
                    if(activity.toolForTest()!=7)return "Export panel not opened";
                    if(activity.specialtyFinalReadyForTest())return "artwork already final when Export opened";
                    return findText(activity.getWindow().getDecorView(),EXPORT_NOT_READY)==null?
                        "fixture: no not-ready text while rendering":null;
                });
                check(opened==null,key+": "+opened);
                check(waitSettled(180_000),key+" did not settle");
                in.waitForIdleSync();
                String state=onMain(()->{
                    if(activity.toolForTest()!=7)return "left the Export panel";
                    if(!activity.specialtyFinalReadyForTest())return "artwork not final after settling";
                    return findText(activity.getWindow().getDecorView(),EXPORT_NOT_READY)!=null?
                        "still says the final artwork is not ready":null;
                });
                check(state==null,key+" on Export after the render finished: "+state);
            }
        }finally{
            try{onMain(()->{activity.restorePristineEditorForTest();activity.selectWorkspaceForTest(2);return null;});
                SystemClock.sleep(StudioActivity.EDITOR_AUTOSAVE_DELAY_MS+500);}
            finally{close();}
        }
    }
    /** 582 (SM-T510 UI pass): opening Layers after a render cached its card; tapping a sheet
     * count then rendered the new stack under the cached card, which still listed the old
     * sheets and offered Delete/Skip buttons for layers at the old indexes. Real chip clicks. */
    void layerCountRefreshesPanel()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic
            importPortrait();style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            onMain(()->{activity.cmykPresetForTest();return null;});
            check(waitSettled(120_000),"CMYK render did not settle");
            for(int target:new int[]{8,5,4}){
                final int n=target;
                // Layers opened after the render: exactly the cached card the tablet reused.
                onMain(()->{activity.selectWorkspaceForTest(3);activity.selectWorkspaceForTest(4);return null;});
                check(onMain(()->activity.toolForTest())==3,"Layers workspace not opened");
                check(onMain(()->{View chip=clickableDescription(activity.getWindow().getDecorView(),n+" vinyl colors");
                    return chip!=null&&chip.performClick();}),"count chip "+n+" not clickable");
                check(onMain(()->activity.layerCountForTest())==n,"count "+n+" not applied");
                check(waitSettled(120_000),"render after count "+n+" did not settle");
                String stale=onMain(()->{
                    View root=activity.getWindow().getDecorView();
                    if(activity.toolForTest()!=3)return "left the Layers workspace";
                    for(int i=1;i<=8;i++){
                        boolean card=findText(root,String.format(java.util.Locale.US,"%02d  L%d · ",i,i))!=null;
                        boolean delete=clickableText(root,"Delete L"+i)!=null;
                        if(i<=n&&!card)return "missing card L"+i;
                        if(i>n&&(card||delete))return "stale card or Delete L"+i+" for a "+n+"-color stack";
                    }
                    return null;
                });
                check(stale==null,"Layers panel after choosing "+n+" colors: "+stale);
            }
        }finally{
            try{onMain(()->{activity.restorePristineEditorForTest();activity.selectWorkspaceForTest(2);return null;});
                SystemClock.sleep(StudioActivity.EDITOR_AUTOSAVE_DELAY_MS+500);}
            finally{close();}
        }
    }
    /** 582 (SM-T510 UI pass): the Adjust card's "Base screen" summary followed only panel
     * rebuilds, so it read 0.123 in while Spacing was moved to 0.065, 0.225 and 0.400 in. */
    void spacingUpdatesBaseScreen()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic
            importPortrait();style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            onMain(()->{activity.selectWorkspaceForTest(2);return null;});in.waitForIdleSync();
            for(boolean toMax:new boolean[]{true,false}){
                final String expected=toMax?"Base screen: 2.5 LPI · 0.400 in spacing":"Base screen: 15.4 LPI · 0.065 in spacing";
                boolean accepted=onMain(()->{
                    SeekBar bar=seekBarDescribed(activity.getWindow().getDecorView(),"1 · Spacing, ");
                    if(bar==null)return false;
                    Bundle args=new Bundle();
                    args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,toMax?bar.getMax():0);
                    return bar.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args);
                });
                check(accepted,"Spacing slider not adjustable");
                check(onMain(()->findText(activity.getWindow().getDecorView(),expected))!=null,
                    "Base screen summary did not follow Spacing: expected '"+expected+"'");
                check(waitSettled(120_000),"render after Spacing did not settle");
                check(onMain(()->findText(activity.getWindow().getDecorView(),expected))!=null,
                    "Base screen summary wrong after the render settled: expected '"+expected+"'");
            }
        }finally{
            try{onMain(()->{activity.restorePristineEditorForTest();activity.selectWorkspaceForTest(2);return null;});
                SystemClock.sleep(StudioActivity.EDITOR_AUTOSAVE_DELAY_MS+500);}
            finally{close();}
        }
    }
    private static SeekBar seekBarDescribed(View v,String prefix){
        if(v instanceof SeekBar&&v.isShown()&&String.valueOf(v.getContentDescription()).startsWith(prefix))return (SeekBar)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){SeekBar f=seekBarDescribed(g.getChildAt(i),prefix);if(f!=null)return f;}
        }
        return null;
    }
    private static View clickableDescription(View v,String description){
        if(v.isShown()&&v.isEnabled()&&v.isClickable()&&description.contentEquals(String.valueOf(v.getContentDescription())))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View f=clickableDescription(g.getChildAt(i),description);if(f!=null)return f;}
        }
        return null;
    }
    /** 582 audit 5 (legacy solid base): a saved CMYK project whose stack is
     * [solid Snip base, Y, C, M, accents..., K] with dormant accents parked. Opening it, moving
     * the hue, applying a CMYK named palette and removing the legacy base must keep every active
     * and dormant accent exact, so growing back to eight layers restores all eight colors.
     * (No UI adds a solid base any more; old projects can still contain one.) */
    void cmykSolidBaseKeepsAccents()throws Exception{
        requireSandbox();launch();
        final String paletteName="582 qual solid base CMYK";
        try{
            // The legacy base must not leak into other cases through the sandbox autosave.
            onMain(()->{activity.restorePristineEditorForTest();return null;});
            importPortrait();style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            onMain(()->{activity.cmykPresetForTest();activity.layerCountCommitForTest(8);return null;});
            check(onMain(()->activity.cmykModeForTest())&&onMain(()->activity.layerCountForTest())==8,"CMYK 8-layer setup");
            onMain(()->{activity.vinylHueForTest(37);return null;});
            final int[] eight=onMain(()->activity.layerColorsForTest());   // Y C M A0 A1 A2 A3 K
            onMain(()->{activity.layerCountCommitForTest(6);return null;});
            final int[] six=pick(eight,0,1,2,3,4,7);
            expectColors(six,"8 -> 6");
            final int[] bank=onMain(()->activity.cmykAccentBasesForTest());
            check(onMain(()->activity.saveNamedPaletteForTest(paletteName)),"save CMYK named palette");
            // The legacy project: the same editor with a solid base sheet in front and a Snip outline.
            final int base=0xff2b2b2b;
            onMain(()->{
                org.json.JSONObject o=new org.json.JSONObject(activity.editorSnapshotForTest());
                org.json.JSONArray layers=o.getJSONArray("layers"),withBase=new org.json.JSONArray();
                org.json.JSONObject b=new org.json.JSONObject(layers.getJSONObject(0).toString());
                b.put("name","Solid Snip background").put("color",base).put("cmykChannel",-1).put("silhouetteBase",true);
                withBase.put(b);for(int i=0;i<layers.length();i++)withBase.put(layers.get(i));
                o.put("layers",withBase);
                org.json.JSONArray std=o.getJSONArray("standardHueBaseColors"),shifted=new org.json.JSONArray();
                shifted.put(PaletteHueShift.rotateOne(base,-37));for(int i=0;i<7;i++)shifted.put(std.getInt(i));
                o.put("standardHueBaseColors",shifted);
                o.put("snips",new org.json.JSONArray().put(new org.json.JSONObject().put("kind",SnipMask.KEEP_INSIDE)
                    .put("points",new org.json.JSONArray(new double[]{.1,.1,.9,.1,.9,.9,.1,.9}))));
                activity.applyEditorForTest(o.toString());return null;});
            int[] withBase=new int[7];withBase[0]=base;System.arraycopy(six,0,withBase,1,6);
            expectColors(withBase,"opening the legacy solid-base project");
            check(onMain(()->activity.vinylHueDegreesForTest())==37,"opening changed the hue");
            expectBank(bank,"opening the legacy solid-base project");
            // Hue moves while the base is present must not rewrite the accent bank.
            onMain(()->{activity.vinylHueForTest(-50);activity.vinylHueForTest(37);return null;});
            expectColors(withBase,"hue -50 -> 37 with the base");expectBank(bank,"hue moves with the base");
            // A CMYK named palette applies to the CMYK channels, not one slot early onto the base.
            onMain(()->{activity.vinylHueForTest(-50);return null;});
            check(onMain(()->activity.applyNamedPaletteForTest(paletteName)),"apply CMYK named palette");
            expectColors(withBase,"CMYK named palette with the base");expectBank(bank,"CMYK named palette with the base");
            onMain(()->{activity.removeSolidSnipBaseForTest();return null;});
            expectColors(six,"removing the legacy base");expectBank(bank,"removing the legacy base");
            check(onMain(()->activity.vinylHueDegreesForTest())==37,"removing the base changed the hue");
            onMain(()->{activity.layerCountCommitForTest(8);return null;});
            expectColors(eight,"grow 6 -> 8 after the legacy base must restore both dormant accents exactly");
            onMain(()->{activity.undoForTest();return null;});
            expectColors(six,"undo grow");
            check(waitSettled(120_000),"CMYK render did not settle");
        }finally{
            try{
                // Persist the reset before instrumentation ends the process: navigation schedules
                // the debounced editor autosave (B7), so wait it out as b9set does.
                onMain(()->{activity.deleteNamedPaletteForTest(paletteName);activity.restorePristineEditorForTest();
                    activity.selectWorkspaceForTest(2);return null;});
                SystemClock.sleep(StudioActivity.EDITOR_AUTOSAVE_DELAY_MS+1000);
            }finally{close();}
        }
    }
    private void expectBank(int[] expected,String why)throws Exception{
        int[] got=onMain(()->activity.cmykAccentBasesForTest());
        if(!java.util.Arrays.equals(got,expected))
            throw new AssertionError(why+": accent bank "+hex(got)+" != "+hex(expected));
    }
    /** 582 audit 6: moving a spot layer at a nonzero hue keeps the hue angle and every
     * exact color; two moves and Undo/Redo restore exactly. */
    void spotMoveKeepsHue()throws Exception{
        requireSandbox();launch();
        try{
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic: a bench or failed case may leave e.g. an 11 in width
            importPortrait();style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            onMain(()->{activity.spotPresetForTest(0);return null;});
            check(!onMain(()->activity.cmykModeForTest()),"preset did not select spot colors");
            int n=onMain(()->activity.layerCountForTest());
            check(n>=3,"need three spot layers, have "+n);
            onMain(()->{activity.vinylHueForTest(-35);return null;});
            int[] start=onMain(()->activity.layerColorsForTest());
            onMain(()->{activity.moveLayerForTest(0,1);return null;});
            int[] once=start.clone();once[0]=start[1];once[1]=start[0];
            expectColors(once,"first move");
            onMain(()->{activity.moveLayerForTest(1,1);return null;});
            int[] twice=once.clone();twice[1]=once[2];twice[2]=once[1];
            expectColors(twice,"second move");
            check(onMain(()->activity.vinylHueDegreesForTest())==-35,"moving a layer reset the hue angle");
            onMain(()->{activity.vinylHueForTest(0);return null;});
            int[] neutral=onMain(()->activity.layerColorsForTest());
            onMain(()->{activity.undoForTest();return null;});
            expectColors(twice,"undo hue reset");
            onMain(()->{activity.undoForTest();activity.undoForTest();return null;});
            expectColors(start,"undo both moves");
            onMain(()->{activity.redoForTest();activity.redoForTest();activity.redoForTest();return null;});
            expectColors(neutral,"redo moves and hue reset");
            check(waitSettled(120_000),"spot render did not settle");
        }finally{close();}
    }
    /** 582 audit P1 #7 / 10 on the real editor: a nine-slot Poster named palette saved at a
     * nonzero hue with a hand-picked swatch restores the exact visible swatches, its hue bases
     * and its reference angle (after a read-back from storage), keeps them through undo/redo and
     * reverse, applies to another specialty style, stays distinct from per-style memory, and
     * never changes a visible color in a bases-and-angle (standard) editor. */
    void namedPaletteHue()throws Exception{
        requireSandbox();launch();
        final String name="582 hue check";
        try{
            onMain(()->activity.deleteNamedPaletteForTest(name));
            onMain(()->{activity.restorePristineEditorForTest();return null;}); // hermetic: a bench or failed case may leave e.g. an 11 in width
            importPortrait();
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.POSTER_STENCIL));
            check(waitSettled(180_000),"Poster did not settle");
            final int hue=37; // not a multiple of 4: some colors do not survive an inverse rotation
            onMain(()->{activity.vinylHueForTest(hue);return null;});
            check(waitSettled(180_000),"Poster hue render did not settle");
            check(onMain(()->activity.newStyleManualColorsForTest()),"hue edit did not freeze vinyl colors");
            int lossy=0xff000000;
            for(java.util.Random r=new java.util.Random(582);;){
                int c=r.nextInt()|0xff000000;
                if(PaletteHueShift.rotateOne(PaletteHueShift.rotateOne(c,-hue),hue)!=c){lossy=c;break;}
            }
            final int picked=lossy;
            onMain(()->{activity.setNewStyleSwatchForTest(1,picked);return null;});
            check(waitSettled(180_000),"Poster swatch render did not settle");
            final int[] visible=onMain(()->activity.newStyleColorsForTest());
            final int[] bases=onMain(()->activity.newStyleHueBasesForTest());
            check(visible[1]==picked&&PaletteHueShift.rotate(bases,hue)[1]!=picked,"fixture swatch is not hand-picked/lossy");
            check(onMain(()->activity.saveNamedPaletteForTest(name)),"saving the named palette failed");
            SavedVinylPaletteLibrary.Entry stored=onMain(()->activity.namedPaletteForTest(name));
            check(stored!=null&&stored.hueBases!=null&&stored.baseColors.length==9,"stored entry lacks nine-slot hue bases");
            check(java.util.Arrays.equals(stored.baseColors,visible)&&java.util.Arrays.equals(stored.hueBases,bases),"stored swatches/bases differ: "+hex(stored.baseColors));
            check(stored.hueDegrees==0&&stored.referenceDegrees==hue,"stored angle "+stored.hueDegrees+"/"+stored.referenceDegrees);

            // Change hue and a swatch, then apply the saved palette: exact swatches, bases and angle.
            onMain(()->{activity.vinylHueForTest(-60);activity.setNewStyleSwatchForTest(0,0xff112233);return null;});
            check(waitSettled(180_000),"changed Poster did not settle");
            check(!java.util.Arrays.equals(onMain(()->activity.newStyleColorsForTest()),visible),"fixture change had no effect");
            check(onMain(()->activity.applyNamedPaletteForTest(name)),"apply failed");
            check(waitSettled(180_000),"applied Poster did not settle");
            expectSpecialty(visible,bases,hue,"apply");
            check(("saved:"+stored.id).equals(onMain(()->activity.selectedPaletteKeyForTest())),"saved palette not selected");
            int[] rendered=onMain(()->activity.specialtyLayerColorsForTest());
            check(rendered!=null,"no final Poster render");
            for(int i=0;i<9;i++)check(rendered[i]==0||rendered[i]==visible[i],"rendered slot "+(i+1)+" "+Integer.toHexString(rendered[i])+" != "+Integer.toHexString(visible[i]));

            // The hue slider continues from the saved bases; undo/redo keep the exact state.
            onMain(()->{activity.vinylHueForTest(41);return null;});
            check(java.util.Arrays.equals(onMain(()->activity.newStyleColorsForTest()),PaletteHueShift.rotate(bases,41)),"hue move did not continue from saved bases");
            onMain(()->{activity.undoForTest();return null;});
            expectSpecialty(visible,bases,hue,"undo hue move");
            onMain(()->{activity.redoForTest();return null;});
            check(onMain(()->activity.vinylHueDegreesForTest())==41,"redo hue move");
            onMain(()->{activity.undoForTest();return null;});
            check(waitSettled(180_000),"undo render did not settle");

            // Audit 10: Reverse twice is exact, including the hand-picked swatch.
            onMain(()->{activity.reverseVinylPaletteForTest();return null;});
            int[] reversed=onMain(()->activity.newStyleColorsForTest());
            check(!java.util.Arrays.equals(reversed,visible),"reverse had no effect");
            boolean pickedKept=false;for(int c:reversed)pickedKept|=c==picked;
            check(pickedKept,"reverse re-derived the hand-picked swatch");
            onMain(()->{activity.reverseVinylPaletteForTest();return null;});
            expectSpecialty(visible,bases,hue,"reverse twice");
            check(waitSettled(180_000),"reversed Poster did not settle");

            // Another specialty style: same exact state; per-style memory stays separate from the library.
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.LOW_POLY));
            check(waitSettled(180_000),"Low Poly did not settle");
            check(onMain(()->activity.applyNamedPaletteForTest(name)),"cross-style apply failed");
            check(waitSettled(180_000),"Low Poly apply did not settle");
            expectSpecialty(visible,bases,hue,"cross-style apply");
            onMain(()->{activity.vinylHueForTest(-20);return null;});
            check(waitSettled(180_000),"Low Poly hue did not settle");
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.POSTER_STENCIL));
            check(waitSettled(180_000),"Poster (memory) did not settle");
            expectSpecialty(visible,bases,hue,"Poster per-style memory");
            SavedVinylPaletteLibrary.Entry again=onMain(()->activity.namedPaletteForTest(name));
            check(java.util.Arrays.equals(again.baseColors,visible)&&java.util.Arrays.equals(again.hueBases,bases)&&again.referenceDegrees==hue,"library entry changed by editing");

            // Bases-and-angle editor (standard Round Dots): visible colors never change; the lossy
            // hand-picked swatch means the angle cannot be kept exactly, so it applies at 0.
            style(StudioThumbnailRegistry.shape(VinylEngine.ROUND));
            check(waitSettled(120_000),"Round Dots did not settle");
            onMain(()->{activity.spotPresetForTest(0);return null;});
            check(waitSettled(120_000),"spot preset did not settle");
            check(onMain(()->activity.applyNamedPaletteForTest(name)),"standard apply failed");
            check(waitSettled(120_000),"standard apply did not settle");
            int[] layers=onMain(()->activity.layerColorsForTest());
            check(onMain(()->activity.vinylHueDegreesForTest())==0,"inexact angle kept in the standard editor");
            for(int i=0;i<layers.length;i++)check(layers[i]==visible[i],"standard layer "+(i+1)+" "+Integer.toHexString(layers[i])+" != "+Integer.toHexString(visible[i]));
        }finally{
            try{onMain(()->activity.deleteNamedPaletteForTest(name));}catch(Throwable ignored){}
            close();
        }
    }
    private void expectSpecialty(int[] visible,int[] bases,int hue,String why)throws Exception{
        int[] c=onMain(()->activity.newStyleColorsForTest()),b=onMain(()->activity.newStyleHueBasesForTest());
        int h=onMain(()->activity.vinylHueDegreesForTest());
        check(java.util.Arrays.equals(c,visible),why+": swatches "+hex(c)+" != "+hex(visible));
        check(java.util.Arrays.equals(b,bases),why+": hue bases "+hex(b)+" != "+hex(bases));
        check(h==hue,why+": hue "+h+" != "+hue);
    }
    private void touch(float x0,float y0,float x1,float y1){
        long t=SystemClock.uptimeMillis();
        in.sendPointerSync(MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x0,y0,0));
        int steps=x0==x1?0:12;
        for(int i=1;i<=steps;i++){in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,x0+(x1-x0)*i/steps,y0,0));SystemClock.sleep(16);}
        in.sendPointerSync(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x1,y1,0));
        in.waitForIdleSync();
    }
    private static SeekBar firstSeekBar(View v){
        if(v instanceof SeekBar&&v.isShown())return (SeekBar)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){SeekBar s=firstSeekBar(g.getChildAt(i));if(s!=null)return s;}}
        return null;
    }


    /** B12: switching workspaces on settled suite-style artwork starts no render (so no repeated
     * cut-ready stage); B11: the Colors panel then shows ready cut state, not "pending". */
    void b12() throws Exception {
        requireSandbox();launch();
        try{
            importPortrait();
            style(StudioThumbnailRegistry.newStyle(VinylStyleSuite.TRUCHET));
            check(waitSettled(120_000),"Truchet did not settle");
            int before=onMain(()->activity.committedRenderRequestsForTest());
            for(int w:new int[]{3,4,5,2,3}){
                final int ws=w;onMain(()->{activity.selectWorkspaceForTest(ws);return null;});
                in.waitForIdleSync();SystemClock.sleep(500);
                check(onMain(()->activity.specialtyFinalReadyForTest()),"final artwork invalidated by switching to workspace "+w);
            }
            int after=onMain(()->activity.committedRenderRequestsForTest());
            check(after==before,"workspace switches requested "+(after-before)+" render(s) for unchanged artwork");
            String pending=onMain(()->findText(activity.getWindow().getDecorView(),"Cuts pending render"));
            check(pending==null,"Colors panel still says 'Cuts pending render' for finished artwork");
        }finally{close();}
    }
    /** A real registration-layout action must not erase the current shelf. */
    void marksRefresh()throws Exception{
        requireSandbox();launch();
        try{
            importPortrait();
            onMain(()->{activity.openWorkspaceSubtoolForTest(5,1);return null;});
            check(onMain(()->activity.toolForTest()==5),"Marks workspace not opened");
            final String corners="Mark layout: corners",compact="Mark layout: above and below";
            for(int turn=0;turn<2;turn++){
                String before=onMain(()->{
                    View root=activity.getWindow().getDecorView();
                    View action=clickableText(root,corners);
                    if(action!=null&&action.performClick())return corners;
                    action=clickableText(root,compact);
                    return action!=null&&action.performClick()?compact:null;
                });
                check(before!=null,"registration layout action disappeared");
                String expected=before.equals(corners)?compact:corners;
                check(onMain(()->{
                    View root=activity.getWindow().getDecorView();
                    return activity.toolForTest()==5&&clickableText(root,expected)!=null&&
                        clickableText(root,"Reset all four marks")!=null;
                }),"registration layout refresh erased or failed to update the panel");
            }
        }finally{close();}
    }
    private static View clickableText(View v,String prefix){
        if(v instanceof android.widget.TextView&&v.isShown()&&v.isEnabled()&&v.isClickable()&&
                String.valueOf(((android.widget.TextView)v).getText()).startsWith(prefix))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View found=clickableText(g.getChildAt(i),prefix);if(found!=null)return found;
            }
        }
        return null;
    }
    private static String findText(View v,String needle){
        if(v instanceof android.widget.TextView&&v.isShown()&&String.valueOf(((android.widget.TextView)v).getText()).contains(needle))return needle;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){String f=findText(g.getChildAt(i),needle);if(f!=null)return f;}}
        return null;
    }
    // ---------------------------------------------------------------- B6/B7/B9 process death
    /** Phase 1: accepted edits, then the instrumentation ends WITHOUT finishing the activity,
     * so ActivityManager kills the process with no onPause/onStop (foreground process death). */
    Bundle b9set() throws Exception {
        requireSandbox();launch();
        importPortrait();
        style("multilayer.tonal");
        check(waitSettled(120_000),"Tonal did not settle");
        // Imports keep the current width: make sure the 8 in edit is a real accepted edit.
        if(Math.abs(onMain(()->activity.artworkWidthForTest())-203.2f)<.05f){
            onMain(()->{activity.setArtworkWidthForTest(177.8f);return null;});
            check(waitSettled(120_000),"7 in render did not settle");
        }
        onMain(()->{activity.setArtworkWidthForTest(203.2f);return null;});
        check(Math.abs(onMain(()->activity.artworkWidthForTest())-203.2f)<.05f,"8 in edit not accepted");
        check(waitSettled(120_000),"8 in render did not settle");
        // Let the edit's autosave run first (it records the Adjust workspace), then navigate with no
        // further edit: B7 requires the workspace and panel themselves to be autosaved.
        SystemClock.sleep(StudioActivity.EDITOR_AUTOSAVE_DELAY_MS+1000);
        onMain(()->{activity.selectWorkspaceForTest(5);return null;});
        check(waitSettled(120_000),"Export workspace did not settle");
        SystemClock.sleep(StudioActivity.EDITOR_AUTOSAVE_DELAY_MS+1500);
        Bundle b=new Bundle();
        b.putString("workspace",String.valueOf(onMain(()->activity.workspaceForTest())));
        b.putString("tool",String.valueOf(onMain(()->activity.toolForTest())));
        b.putString("style",onMain(()->activity.styleKeyForTest()));
        b.putString("stage1","PASS: b9set (process will be killed by instrumentation end)");
        return b; // activity deliberately NOT finished
    }
    /** Phase 2 (new process): size, style, workspace + panel restored and artwork regenerated. */
    Bundle b9check(Bundle expected) throws Exception {
        requireSandbox();launch();
        try{
            boolean settled=waitSettled(180_000);
            float width=onMain(()->activity.artworkWidthForTest());
            int workspace=onMain(()->activity.workspaceForTest()),tool=onMain(()->activity.toolForTest());
            String style=onMain(()->activity.styleKeyForTest());
            StringBuilder fail=new StringBuilder();
            if(Math.abs(width-203.2f)>.05f)fail.append("B9 width ").append(width).append(" mm, expected 203.2; ");
            if(!settled)fail.append("B6 artwork not regenerated after restart; ");
            if(workspace!=5)fail.append("B7 workspace ").append(workspace).append(", expected 5 (Export); ");
            String expectTool=expected.getString("tool");
            if(expectTool!=null&&!expectTool.equals(String.valueOf(tool)))fail.append("B7 panel tool ").append(tool).append(" != ").append(expectTool).append("; ");
            String expectStyle=expected.getString("style");
            if(expectStyle!=null&&!expectStyle.equals(style))fail.append("style ").append(style).append(" != ").append(expectStyle).append("; ");
            Bundle b=new Bundle();
            b.putString("stage1",fail.length()==0?"PASS: b9check width/style/workspace/panel restored and artwork regenerated":"FAIL: "+fail);
            return b;
        }finally{close();}
    }
}
