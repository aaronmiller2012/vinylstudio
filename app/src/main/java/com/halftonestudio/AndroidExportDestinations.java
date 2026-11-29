package com.halftonestudio;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Build 572 Android destinations for {@link MultiFilePublisher}. No broad storage permission is
 * used: on Android 10+ files go through {@link MediaStore.Downloads} as files this app owns; a
 * folder the user picked with the Storage Access Framework (required on Android 8–9, optional
 * elsewhere) is used through its persisted tree grant. Neither path can overwrite an existing
 * file: MediaStore and document providers create new documents, and each save has its own run
 * folder.
 */
final class AndroidExportDestinations {
    private AndroidExportDestinations(){}

    static boolean mediaStoreAvailable(){return Build.VERSION.SDK_INT>=29;}

    /** Download/VinylStudio/&lt;project&gt;/&lt;run&gt;/ through MediaStore (API 29+). */
    static MultiFilePublisher.Destination downloads(Context context,String project,String run){
        if(!mediaStoreAvailable())throw new IllegalStateException("MediaStore Downloads requires Android 10");
        final ContentResolver resolver=context.getContentResolver();
        final String relative=ExportFolders.relativePath(project,run);
        final String label=ExportFolders.label(project,run);
        return new MultiFilePublisher.Destination(){
            @Override public String label(){return label;}
            @Override public long freeBytes(){
                try{return new StatFs(Environment.getExternalStorageDirectory().getPath()).getAvailableBytes();}
                catch(RuntimeException unknown){return -1;}
            }
            @Override public MultiFilePublisher.Target create(String name,String mime) throws IOException {
                ContentValues v=new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
                v.put(MediaStore.MediaColumns.MIME_TYPE,mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH,relative);
                v.put(MediaStore.MediaColumns.IS_PENDING,1);
                final Uri uri;
                try{uri=resolver.insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),v);}
                catch(RuntimeException provider){throw new IOException("Selected storage location is unavailable",provider);}
                if(uri==null)throw new IOException("Selected storage location is unavailable");
                return target(resolver,uri,name,true);
            }
        };
    }

    /** A user-chosen folder (persisted SAF tree): &lt;tree&gt;/&lt;project&gt;/&lt;run&gt;/. */
    static MultiFilePublisher.Destination tree(Context context,Uri tree,String treeLabel,String project,String run){
        final ContentResolver resolver=context.getContentResolver();
        final String label=(treeLabel==null||treeLabel.isEmpty()?"Chosen folder":treeLabel)+"/"+project+"/"+run;
        return new MultiFilePublisher.Destination(){
            private Uri runFolder;
            @Override public String label(){return label;}
            @Override public MultiFilePublisher.Target create(String name,String mime) throws IOException {
                try{
                    if(runFolder==null){
                        Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
                        Uri projectFolder=childDirectory(resolver,tree,root,project);
                        if(projectFolder==null)projectFolder=DocumentsContract.createDocument(resolver,root,DocumentsContract.Document.MIME_TYPE_DIR,project);
                        if(projectFolder==null)throw new IOException("Selected storage location is unavailable");
                        runFolder=DocumentsContract.createDocument(resolver,projectFolder,DocumentsContract.Document.MIME_TYPE_DIR,run);
                        if(runFolder==null)throw new IOException("Selected storage location is unavailable");
                    }
                    Uri doc=DocumentsContract.createDocument(resolver,runFolder,mime,name);
                    if(doc==null)throw new IOException("Selected storage location is unavailable");
                    return target(resolver,doc,name,false);
                }catch(SecurityException|IllegalArgumentException|IllegalStateException lost){
                    throw new IOException("Selected storage location is unavailable (permission lost)",lost);
                }
            }
        };
    }

    private static Uri childDirectory(ContentResolver resolver,Uri tree,Uri parent,String name){
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(parent));
        try(Cursor c=resolver.query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null)){
            if(c==null)return null;
            while(c.moveToNext())if(name.equals(c.getString(1))&&DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))
                return DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0));
        }catch(RuntimeException unreadable){return null;}
        return null;
    }

    private static MultiFilePublisher.Target target(ContentResolver resolver,Uri uri,String requested,boolean pending){
        return new MultiFilePublisher.Target(){
            private String name=requested;
            @Override public String name(){return name;}
            @Override public OutputStream openOutput() throws IOException {
                try{OutputStream out=resolver.openOutputStream(uri,"w");
                    if(out==null)throw new IOException("Selected storage location is unavailable");return out;}
                catch(SecurityException|IllegalArgumentException lost){throw new IOException("Selected storage location is unavailable",lost);}
            }
            @Override public InputStream openInput() throws IOException {
                try{return resolver.openInputStream(uri);}
                catch(SecurityException|IllegalArgumentException lost){throw new IOException("Saved file cannot be read back",lost);}
            }
            @Override public void commit() throws IOException {
                if(pending){
                    ContentValues v=new ContentValues();v.put(MediaStore.MediaColumns.IS_PENDING,0);
                    try{if(resolver.update(uri,v,null,null)!=1)throw new IOException("Saved file could not be published");}
                    catch(RuntimeException provider){throw new IOException("Saved file could not be published",provider);}
                }
                // Providers may rename on collision ("L01-Black-000000 (1).svg"); report the real name.
                try(Cursor c=resolver.query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)name=c.getString(0);
                }catch(RuntimeException ignored){/* the requested name stays */}
            }
            @Override public void discard(){
                try{
                    if(pending)resolver.delete(uri,null,null);
                    else DocumentsContract.deleteDocument(resolver,uri);
                }catch(Exception unsupported){android.util.Log.w("VinylExport","Incomplete file could not be removed",unsupported);}
            }
        };
    }
}
