package com.halftonestudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.LruCache;
import android.view.View;
import java.io.InputStream;

/**
 * Style picker picture, keyed by StudioThumbnailRegistry. Every picture is the output of the style's own
 * engine for the same photo, on black (assets/style-thumbs, made by tests/run-style-thumbnails.sh).
 * A picture is read the first time its tile is drawn, so tiles that never scroll into view cost nothing.
 */
// Created only from code with its required collaborators; never inflated from XML.
@android.annotation.SuppressLint("ViewConstructor")
public final class StudioStylePreview extends View {
    static final String FOLDER="style-thumbs/";
    static final int BACKGROUND=0xff000000;
    /** About fifty decoded 320 x 180 pictures. Used on the UI thread only. */
    private static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>(6<<20){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF area=new RectF();
    private final String key;
    private boolean unreadable;

    public StudioStylePreview(Context context,String thumbnailKey){
        super(context);
        key=thumbnailKey==null?"":thumbnailKey;
        if(!StudioThumbnailRegistry.isKnown(key))
            throw new IllegalArgumentException("Unregistered style thumbnail: "+key);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private Bitmap picture(){
        Bitmap b=CACHE.get(key);
        if(b!=null||unreadable)return b;
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inPreferredConfig=Bitmap.Config.RGB_565;o.inScaled=false;
        try(InputStream in=getContext().getAssets().open(FOLDER+key+".png")){b=BitmapFactory.decodeStream(in,null,o);}
        catch(java.io.IOException missing){android.util.Log.w("VinylStudio","Style picture unavailable: "+key,missing);}
        if(b==null)unreadable=true;else CACHE.put(key,b);
        return b;
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        canvas.drawColor(BACKGROUND);
        Bitmap b=picture();if(b==null)return;
        // Whole picture, never stretched; the black surround continues the picture's own background.
        float scale=Math.min(getWidth()/(float)b.getWidth(),getHeight()/(float)b.getHeight());
        float w=b.getWidth()*scale,h=b.getHeight()*scale,x=(getWidth()-w)/2,y=(getHeight()-h)/2;
        area.set(x,y,x+w,y+h);canvas.drawBitmap(b,null,area,paint);
    }
}
