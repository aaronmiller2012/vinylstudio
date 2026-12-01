package com.halftonestudio;

import android.graphics.*;
import android.os.Handler;
import android.widget.ImageView;
import android.util.LruCache;
import android.util.Log;
import java.io.*;
import java.lang.ref.WeakReference;
import java.util.concurrent.*;

/** Thumbnail encoding and bounded, weak-view asynchronous loading for gallery cards. */
final class StudioProjectThumbnails implements AutoCloseable {
    private final Handler ui;
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(6*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    // Bounded queue. Never silently discard a visible request: each attached
    // binding retries after capacity becomes available. Detached cards release work.
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,0L,
        TimeUnit.MILLISECONDS,new ArrayBlockingQueue<Runnable>(32),r->{
            Thread t=new Thread(r,"VinylThumbs");t.setPriority(Thread.NORM_PRIORITY-1);return t;
        },new ThreadPoolExecutor.AbortPolicy());
    // Main-thread-only registry with weak keys AND weak view references in values.
    private final java.util.WeakHashMap<ImageView,Binding> bindings=new java.util.WeakHashMap<>();
    private volatile boolean closed;

    StudioProjectThumbnails(Handler main){ui=main;}

    /** Rasterize the same physical composite used for artwork export, at card scale. */
    static Bitmap renderPage(ArtworkDocumentExport.Page page){
        float scale=360f/Math.max(page.widthMm,page.heightMm);
        int w=Math.max(1,Math.round(page.widthMm*scale));
        int h=Math.max(1,Math.round(page.heightMm*scale));
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        boolean complete=false;
        try{
            Canvas canvas=new Canvas(image);
            canvas.scale(w/page.widthMm,h/page.heightMm);
            page.drawing.draw(canvas);
            complete=true;
            return image;
        }finally{if(!complete)image.recycle();}
    }

    static byte[] encode(Bitmap source) throws IOException {
        if(source==null)throw new IOException("Cannot preview an empty project");
        final int side=360;
        Bitmap thumb=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
        try{
            Canvas canvas=new Canvas(thumb);canvas.drawColor(0xff182029);
            float scale=Math.min((side-16f)/source.getWidth(),(side-16f)/source.getHeight());
            float w=source.getWidth()*scale,h=source.getHeight()*scale;
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(source,null,new RectF((side-w)/2,(side-h)/2,(side+w)/2,(side+h)/2),paint);
            ByteArrayOutputStream out=new ByteArrayOutputStream(48_000);
            if(!thumb.compress(Bitmap.CompressFormat.JPEG,86,out))throw new IOException("Preview JPEG failed");
            return out.toByteArray();
        }finally{thumb.recycle();}
    }

    /** Main-thread entry point. Rebinding retires the exact previous request. */
    void bind(StudioProjectLibrary library,String id,long modified,ImageView view){
        Binding previous=bindings.remove(view);
        if(previous!=null)previous.retire();
        if(closed)return;
        Binding binding=new Binding(library,id,modified,view);
        bindings.put(view,binding);
        view.setTag(binding);
        view.addOnAttachStateChangeListener(binding);
        Bitmap hit=cache.get(binding.key);
        if(hit!=null&&!hit.isRecycled()){
            binding.complete=true;view.setImageBitmap(hit);return;
        }
        view.setImageResource(android.R.drawable.ic_menu_gallery);
        binding.submit();
    }
    private final class Binding implements Runnable,android.view.View.OnAttachStateChangeListener{
        final StudioProjectLibrary library;
        final String id,key;
        final long modified;
        final WeakReference<ImageView> target;
        volatile boolean retired;
        // These fields and all View access are confined to the UI thread.
        boolean inFlight,complete;
        final Runnable retry=()->submit();
        Binding(StudioProjectLibrary library,String id,long modified,ImageView view){
            this.library=library;this.id=id;this.modified=modified;
            key=id+":"+modified;target=new WeakReference<>(view);
        }
        void submit(){
            ui.removeCallbacks(retry);
            ImageView view=target.get();
            if(closed||retired||complete||inFlight||view==null||view.getTag()!=this)return;
            Bitmap hit=cache.get(key);
            if(hit!=null&&!hit.isRecycled()){
                complete=true;view.setImageBitmap(hit);return;
            }
            try{inFlight=true;worker.execute(this);}
            catch(RejectedExecutionException busy){
                inFlight=false;
                // A detached/recycled card needs no retry until it becomes visible again.
                if(!closed&&!retired&&view.isAttachedToWindow())ui.postDelayed(retry,75L);
            }
        }
        @Override public void onViewAttachedToWindow(android.view.View v){submit();}
        @Override public void onViewDetachedFromWindow(android.view.View v){
            ui.removeCallbacks(retry);
            if(worker.remove(this))inFlight=false;
        }
        void retire(){
            retired=true;
            ui.removeCallbacks(retry);worker.remove(this);
            ImageView view=target.get();
            if(view!=null)view.removeOnAttachStateChangeListener(this);
        }
        @Override public void run(){
            if(retired||closed)return;
            Bitmap decoded=null;
            try{
                File file=library.preview(id);
                BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
                BitmapFactory.decodeFile(file.getAbsolutePath(),bounds);
                int edge=Math.max(bounds.outWidth,bounds.outHeight);
                if(bounds.outWidth<1||bounds.outHeight<1||edge>12000||
                   (long)bounds.outWidth*bounds.outHeight>48_000_000L)
                    throw new IOException("Invalid thumbnail dimensions");
                BitmapFactory.Options options=new BitmapFactory.Options();
                int sample=1;
                while(edge/sample>480&&sample<128)sample*=2;
                options.inSampleSize=sample;
                options.inPreferredConfig=Bitmap.Config.RGB_565;
                decoded=BitmapFactory.decodeFile(file.getAbsolutePath(),options);
            }catch(IOException|RuntimeException failure){Log.w("VinylLibrary","Thumbnail unavailable",failure);}
            catch(OutOfMemoryError memory){Log.w("VinylLibrary","Thumbnail omitted: memory pressure",memory);}
            final Bitmap ready=decoded;
            if(!ui.post(()->{
                inFlight=false;
                ImageView view=target.get();
                if(closed||retired||view==null||view.getTag()!=this){
                    if(ready!=null)ready.recycle();return;
                }
                // Missing/corrupt assets remain placeholders until a repair or rebind.
                complete=true;
                if(ready!=null){cache.put(key,ready);view.setImageBitmap(ready);}
            })&&ready!=null)ready.recycle();
        }
    }
    void remove(String id){
        for(String key:cache.snapshot().keySet())if(key.startsWith(id+":"))cache.remove(key);
        // Refresh live cards even when a repair leaves the project modified time unchanged.
        java.util.ArrayList<Binding> refresh=new java.util.ArrayList<>(bindings.values());
        for(Binding binding:refresh){
            ImageView view=binding.target.get();
            if(id.equals(binding.id)&&view!=null&&bindings.get(view)==binding)
                bind(binding.library,id,binding.modified,view);
        }
    }
    void evictAll(){
        for(Binding binding:new java.util.ArrayList<>(bindings.values()))binding.retire();
        bindings.clear();worker.getQueue().clear();cache.evictAll();
    }
    @Override public void close(){closed=true;evictAll();worker.shutdownNow();}
}
