package com.halftonestudio;

import android.app.Instrumentation;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Build 572 on-device export qualification. Drives the REAL StudioActivity export path for every
 * style in the live picker inventory: final render → Export page "Save SVGs" (MediaStore
 * Downloads, read-back verified by the app) → "Send to Cricut" on the SAME prepared bundle
 * (no regeneration) → independent MediaStore read-back here. Files this run created are deleted
 * at the end; nothing else in Downloads is touched.
 *
 * Run (perf build): am instrument -w -r -e vinylExport all -e photos astronaut.png -e widthIn 4 \
 *   com.halftonestudio.perf.test/com.halftonestudio.StageOneInstrumentation
 */
final class DeviceExportQualification {
    private final Instrumentation in;private final Bundle args;private final File dir;
    private StudioActivity activity;
    private final List<Uri> created=new ArrayList<>();

    DeviceExportQualification(Instrumentation in,Bundle args){
        this.in=in;this.args=args;
        dir=new File(in.getTargetContext().getExternalFilesDir(null),"export-qual");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
    }
    private String arg(String k,String d){String v=args.getString(k);return v==null||v.isEmpty()?d:v;}

    Bundle run(){
        Bundle out=new Bundle();int cases=0,failures=0,qualified=0,inspection=0;
        try{
            new File(dir,"results.jsonl").delete();
            Intent launch=in.getTargetContext().getPackageManager().getLaunchIntentForPackage(in.getTargetContext().getPackageName());
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity=(StudioActivity)in.startActivitySync(launch);in.waitForIdleSync();
            onMain(()->{activity.restorePristineEditorForTest();return null;});
            String[][] inventory=onMain(()->activity.stylePickerInventoryForTest());
            List<String> keys=new ArrayList<>();String spec=arg("vinylExport","all");
            for(String[] row:inventory){
                if(keys.contains(row[2]))continue;
                if(spec.equals("all")){keys.add(row[2]);continue;}
                for(String s:spec.split(","))if(row[2].equals(s.trim())||(s.endsWith("*")&&row[2].startsWith(s.substring(0,s.length()-1)))){keys.add(row[2]);break;}
            }
            File photo=new File(new File(in.getTargetContext().getExternalFilesDir(null),"bench"),arg("photos","astronaut.png"));
            final Bitmap bitmap=onMain(()->activity.decodePhotoForTest(Uri.fromFile(photo)));
            onMain(()->{activity.importPhotoForTest(bitmap,"1".equals(arg("circle","0")));activity.selectWorkspaceForTest(1);return null;});
            long timeout=Long.parseLong(arg("timeoutS","300"))*1000L;
            waitSettled(timeout);
            final float mm=Float.parseFloat(arg("widthIn","4"))*25.4f;
            onMain(()->{activity.setArtworkWidthForTest(mm);return null;});waitSettled(timeout);
            // 582: -e outputDevice <id> (e.g. 5 = Silhouette Basic DXF, 4 = printer PDF); session only.
            final int device=Integer.parseInt(arg("outputDevice","-1"));
            if(device>=0)onMain(()->{activity.outputDeviceForTest(device);return null;});
            for(String key:keys){
                cases++;
                String json=exportCase(key,timeout);
                if(json.contains("\"ok\":false"))failures++;
                if(json.contains("\"qualified\":true"))qualified++;else if(json.contains("INSPECTION_ONLY")||json.contains("qualified=false"))inspection++;
                emit(out,json);
            }
        }catch(Throwable fatal){android.util.Log.e("VinylExportQual","fatal",fatal);out.putString("export.fatal",String.valueOf(fatal));failures++;}
        finally{
            int removed=cleanup();
            emit(out,"{\"event\":\"cleanup\",\"deletedOwnFiles\":"+removed+"}");
            if(activity!=null){activity.runOnUiThread(activity::finish);in.waitForIdleSync();}
        }
        out.putString("stage1",(failures==0?"PASS":"FAIL")+": export "+cases+" styles, "+qualified+" qualified, "+inspection+" inspection-only, "+failures+" failures");
        return out;
    }

    private String exportCase(String key,long timeout) throws Exception {
        if("private".equals(arg("exportDest","public")))return privateCase(key,timeout);
        boolean activated=onMain(()->activity.activateStyleForTest(key));
        boolean settled=activated&&waitSettled(timeout);
        // Specialty cut-ready stages (e.g. stipple dots) finish after the render; give them time.
        String files="",cricut="",state="";long filesMs=-1,cricutMs=-1;List<String> saved=new ArrayList<>();
        int verified=0;boolean ok=settled;String problem=settled?"":"render did not settle";
        if(settled){
            for(int attempt=0;attempt<3;attempt++){
                long t0=SystemClock.elapsedRealtime();
                onMain(()->{activity.exportToForTest(StudioActivity.DEST_FILES);return null;});
                waitExport(timeout);filesMs=SystemClock.elapsedRealtime()-t0;
                files=onMain(()->activity.exportResultForTest());
                if(!files.startsWith("NOT_STARTED")&&!files.equals("NOT_READY"))break;
                SystemClock.sleep(3000);waitSettled(timeout);
            }
            saved=onMain(()->activity.exportSavedForTest());
            state=onMain(()->activity.exportStateForTest());
            if(files.startsWith("SAVED")){
                verified=verifyInMediaStore(saved);
                if(verified!=saved.size()){ok=false;problem="MediaStore read-back "+verified+"/"+saved.size();}
                long t1=SystemClock.elapsedRealtime();
                onMain(()->{activity.exportToForTest(StudioActivity.DEST_CRICUT);return null;});
                waitExport(timeout);cricutMs=SystemClock.elapsedRealtime()-t1;
                cricut=onMain(()->activity.exportResultForTest());
                List<String> cricutSaved=onMain(()->activity.exportSavedForTest());
                int cv=verifyInMediaStore(cricutSaved);
                if(!cricut.startsWith("CRICUT_")||cv!=cricutSaved.size()||cricutSaved.isEmpty()){ok=false;problem="Cricut handoff: "+cricut;}
            }else if(!files.startsWith("INSPECTION_ONLY")){ok=false;problem="Save SVGs: "+files;}
        }
        onMain(()->{activity.discardExportForTest();return null;});
        return String.format(Locale.US,"{\"event\":\"export\",\"style\":\"%s\",\"ok\":%b,\"qualified\":%b,\"filesMs\":%d,\"cricutMs\":%d,"+
            "\"saved\":%d,\"mediaStoreVerified\":%d,\"files\":\"%s\",\"cricut\":\"%s\",\"state\":\"%s\",\"names\":\"%s\",\"problem\":\"%s\"}",
            esc(key),ok,files.startsWith("SAVED"),filesMs,cricutMs,saved.size(),verified,esc(files),esc(cut(cricut,240)),esc(state),
            esc(String.join(";",saved)),esc(problem));
    }
    /** A complete PNG ends with IEND; a complete PDF ends with %%EOF. */
    private static boolean complete(File f,boolean pdf){
        try(java.io.RandomAccessFile r=new java.io.RandomAccessFile(f,"r")){
            long n=r.length();if(n<16)return false;
            byte[] tail=new byte[(int)Math.min(32,n)];r.seek(n-tail.length);r.readFully(tail);
            String t=new String(tail,java.nio.charset.StandardCharsets.ISO_8859_1);
            return pdf?t.contains("%%EOF"):t.contains("IEND");
        }catch(java.io.IOException e){return false;}
    }
    private static String cut(String s,int n){return s.length()>n?s.substring(0,n):s;}

    /** 582 directive: no exports in public Downloads during testing. The same final render and
     * the same sealed, verified bundle as "Save SVGs" (DEST_FILES), kept in this app's own
     * external files folder (export-qual/<width>in/<style>) for host-side geometry checks. */
    private String privateCase(String key,long timeout) throws Exception {
        boolean activated=onMain(()->activity.activateStyleForTest(key));
        boolean settled=activated&&waitSettled(timeout);
        String result="",state="",status="";long ms=-1;List<String> kept=new ArrayList<>();
        boolean ok=settled;String problem=settled?"":"render did not settle";
        final String device=arg("outputDevice","-1");
        final String folder="export-qual/"+arg("widthIn","4")+"in"+(device.startsWith("-")?"":"-device"+device)+"/"+key.replaceAll("[^A-Za-z0-9._-]","_");
        if(settled){
            onMain(()->{activity.privateExportFolderForTest(folder);return null;});
            for(int attempt=0;attempt<3;attempt++){
                long t0=SystemClock.elapsedRealtime();
                onMain(()->{activity.exportToForTest(StudioActivity.DEST_PRIVATE_FOR_TEST);return null;});
                waitExport(timeout);ms=SystemClock.elapsedRealtime()-t0;
                result=onMain(()->activity.exportResultForTest());
                if(!result.startsWith("NOT_STARTED")&&!result.equals("NOT_READY"))break;
                SystemClock.sleep(3000);waitSettled(timeout);
            }
            kept=onMain(()->activity.exportSavedForTest());
            state=onMain(()->activity.exportStateForTest());
            if(!result.startsWith("PRIVATE ")){ok=false;problem="prepare: "+result;}
        }else status=onMain(()->activity.statusTextForTest());
        onMain(()->{activity.discardExportForTest();return null;});
        // 582: -e documents 1 also writes the PNG and PDF artwork documents (picker code path).
        StringBuilder docs=new StringBuilder();
        if(settled&&"1".equals(arg("documents","0")))for(boolean pdf:new boolean[]{false,true}){
            final String rel=folder+"/artwork-document."+(pdf?"pdf":"png");
            File doc=new File(in.getTargetContext().getExternalFilesDir(null),rel);
            //noinspection ResultOfMethodCallIgnored
            doc.delete();
            long t0=SystemClock.elapsedRealtime();
            onMain(()->{activity.artworkDocumentForTest(rel,pdf);return null;});
            boolean done=false;long last=-1;
            while(SystemClock.elapsedRealtime()-t0<Math.min(timeout,180_000L)){
                long len=doc.length();
                if(len>0&&len==last&&complete(doc,pdf)){done=true;break;}
                last=len;SystemClock.sleep(500);
            }
            if(!done){ok=false;problem+=(problem.isEmpty()?"":"; ")+(pdf?"PDF":"PNG")+" artwork document not written";}
            docs.append(String.format(Locale.US,"%s%s=%d bytes/%d ms",docs.length()==0?"":";",pdf?"pdf":"png",doc.length(),SystemClock.elapsedRealtime()-t0));
        }
        return String.format(Locale.US,"{\"event\":\"export\",\"style\":\"%s\",\"ok\":%b,\"qualified\":%b,\"prepareMs\":%d,"+
            "\"files\":\"%s\",\"state\":\"%s\",\"folder\":\"%s\",\"names\":\"%s\",\"documents\":\"%s\",\"status\":\"%s\",\"problem\":\"%s\"}",
            esc(key),ok,result.contains("qualified=true"),ms,esc(result),esc(state),esc(folder),esc(String.join(";",kept)),
            esc(docs.toString()),esc(cut(status,300)),esc(problem));
    }

    /** Independent read-back: the app-owned Downloads rows with these names, newest first. */
    private int verifyInMediaStore(List<String> names){
        if(Build.VERSION.SDK_INT<29||names.isEmpty())return 0;
        ContentResolver r=in.getTargetContext().getContentResolver();
        Uri table=MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        int ok=0;
        for(String name:names){
            try(Cursor c=r.query(table,new String[]{MediaStore.MediaColumns._ID,MediaStore.MediaColumns.SIZE,MediaStore.MediaColumns.RELATIVE_PATH},
                    MediaStore.MediaColumns.DISPLAY_NAME+"=? AND "+MediaStore.MediaColumns.RELATIVE_PATH+" LIKE ?",
                    new String[]{name,"Download/"+ExportFolders.APP_FOLDER+"/%"},MediaStore.MediaColumns.DATE_ADDED+" DESC")){
                if(c==null||!c.moveToFirst())continue;
                Uri uri=ContentUris.withAppendedId(table,c.getLong(0));
                if(!created.contains(uri))created.add(uri);
                long size=0;MessageDigest d=MessageDigest.getInstance("SHA-256");
                try(InputStream s=r.openInputStream(uri)){byte[] b=new byte[32768];int n;while((n=s.read(b))!=-1){size+=n;d.update(b,0,n);}}
                if(size>0&&size==c.getLong(1))ok++;
            }catch(Exception unreadable){android.util.Log.w("VinylExportQual","read-back "+name,unreadable);}
        }
        return ok;
    }
    private int cleanup(){
        if("1".equals(arg("keepFiles","0")))return 0;
        int n=0;ContentResolver r=in.getTargetContext().getContentResolver();
        for(Uri u:created)try{n+=r.delete(u,null,null);}catch(RuntimeException ignored){}
        return n;
    }

    private void waitExport(long timeoutMs) throws Exception {
        long end=SystemClock.elapsedRealtime()+timeoutMs;SystemClock.sleep(150);
        while(SystemClock.elapsedRealtime()<end){
            boolean busy=onMain(()->activity.exportBusyForTest());
            String r=onMain(()->activity.exportResultForTest());
            if(!busy&&!r.isEmpty())return;
            SystemClock.sleep(100);
        }
    }
    private boolean waitSettled(long timeoutMs) throws Exception {
        long end=SystemClock.elapsedRealtime()+timeoutMs;Thread.sleep(120);int stable=0;
        while(SystemClock.elapsedRealtime()<end){
            boolean s=onMain(()->activity.renderSettledForTest());
            stable=s?stable+1:0;if(stable>=2)return true;Thread.sleep(40);
        }
        return false;
    }
    private void emit(Bundle out,String json){
        android.util.Log.i("VinylExportQual",json);
        Bundle status=new Bundle();status.putString("export",json);in.sendStatus(1,status);
        try(FileWriter w=new FileWriter(new File(dir,"results.jsonl"),true)){w.write(json+"\n");}catch(IOException ignored){}
    }
    private interface Call<T>{T call() throws Exception;}
    private <T> T onMain(Call<T> c) throws Exception {
        final Object[] box=new Object[1];final Exception[] err=new Exception[1];
        in.runOnMainSync(()->{try{box[0]=c.call();}catch(Exception e){err[0]=e;}});
        if(err[0]!=null)throw err[0];
        @SuppressWarnings("unchecked") T v=(T)box[0];return v;
    }
    private static String esc(String s){
        if(s==null)return "";
        StringBuilder b=new StringBuilder();
        for(char ch:s.toCharArray()){if(ch=='"'||ch=='\\')b.append('\\').append(ch);else if(ch<0x20)b.append(' ');else b.append(ch);}
        return b.toString();
    }
}
