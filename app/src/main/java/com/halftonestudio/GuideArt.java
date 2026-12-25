package com.halftonestudio;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/**
 * Small looping illustrations for the guides, drawn in code from the practice flower's five vinyl
 * colors: no bitmaps, video or network. Decorative only. Shows one still frame when animations are
 * turned off on the device.
 */
final class GuideArt extends View {
    static final int BUILD=0,LIGHT=1,SNIP=2,MAT=3,STYLE=4,LINES=5,CELLS=6,RENDER=7,SWATCH=8,SHEETS=9,CUT=10,MARKS=11,SEND=12,WEED=13,SAVE=14;
    static final int SCENES=15;
    private static final int[] VINYL={0xffD0D8D5,0xff5E8E78,0xffF0BD7C,0xffD45A76,0xff553B43};
    private static final int[] ALTERNATE={0xffE9E2F2,0xff3F5F8F,0xffF2D06B,0xff8E6BC0,0xff2B2F55};
    private static final long LOOP_MS=4200,FRAME_MS=33;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF r=new RectF();
    private final float d;
    private int scene;
    private long started=SystemClock.uptimeMillis();

    GuideArt(Context context,int scene){
        super(context);this.scene=scene;d=getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void setScene(int next){scene=next;started=SystemClock.uptimeMillis();invalidate();}

    private static float clamp(float v){return Math.max(0,Math.min(1,v));}
    /** Eased progress of t through [from,to]. */
    private static float ease(float t,float from,float to){float x=clamp((t-from)/(to-from));return x*x*(3-2*x);}
    private static int alpha(int color,float a){return (color&0xffffff)|(Math.round(255*clamp(a))<<24);}
    private static int mix(int a,int b,float t){
        int out=0xff000000;
        for(int s=0;s<24;s+=8){int x=a>>s&255,y=b>>s&255;out|=Math.round(x+(y-x)*t)<<s;}
        return out;
    }
    private void fill(int color){p.setPathEffect(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
    private void line(int color,float width){p.setPathEffect(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width*d);p.setColor(color);}
    private void box(Canvas c,float l,float t,float rr,float b,float radius){r.set(l,t,rr,b);c.drawRoundRect(r,radius*d,radius*d,p);}

    /** One vinyl sheet of the practice flower, in a w by 1.25w frame at x,y. */
    private void sheet(Canvas c,int layer,float x,float y,float w,int color,float a){
        fill(alpha(color,a));float cx=x+w/2,cy=y+w*.45f,u=w/100;
        switch(layer){
            case 0:box(c,x,y,x+w,y+w*1.25f,4);break;
            case 1:
                c.save();c.clipRect(x,y,x+w,y+w*1.25f);c.drawOval(x+u*6,y+u*88,x+u*94,y+u*160,p);c.restore();
                c.drawRect(cx-u*2,cy,cx+u*2,y+u*92,p);
                c.drawOval(cx-u*27,cy+u*17,cx,cy+u*30,p);c.drawOval(cx,cy+u*24,cx+u*28,cy+u*38,p);break;
            case 2:c.drawCircle(x+u*73,y+u*27,u*16,p);petals(c,cx,cy,u,1);break;
            case 3:petals(c,cx,cy,u,0);break;
            default:c.drawCircle(cx,cy,u*11,p);
        }
    }
    private void petals(Canvas c,float cx,float cy,float u,int odd){
        for(int i=odd;i<6;i+=2){c.save();c.rotate(i*60,cx,cy);c.drawOval(cx-u*8,cy-u*31,cx+u*8,cy-u*4,p);c.restore();}
    }
    private void flower(Canvas c,float x,float y,float w,int[] colors,float a,boolean background){
        for(int i=background?0:1;i<5;i++)sheet(c,i,x,y,w,colors[i],a);
    }
    /** Corners of the snip outline around the flower and its leaves, in percent of the frame width. */
    static final float[] OUTLINE={50,8,66,12,80,27,84,45,75,60,84,69,82,81,62,86,40,86,26,76,21,63,25,55,16,42,21,24,35,12};
    static void outline(Path out,float x,float y,float w){
        out.reset();out.moveTo(x+OUTLINE[0]*w/100,y+OUTLINE[1]*w/100);
        for(int i=2;i<OUTLINE.length;i+=2)out.lineTo(x+OUTLINE[i]*w/100,y+OUTLINE[i+1]*w/100);
        out.close();
    }
    /** Fingertip with a press ring; press is 0 (hovering) to 1 (down). */
    static void finger(Canvas c,Paint p,float density,float x,float y,float press,float a){
        p.setPathEffect(null);p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(StudioTheme.ACCENT,.30f*press*a));c.drawCircle(x,y,(14+12*press)*density,p);
        p.setColor(alpha(0xffffffff,.92f*a));c.drawCircle(x,y,(13-3*press)*density,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*density);p.setColor(alpha(0xff0D1117,.55f*a));c.drawCircle(x,y,(13-3*press)*density,p);
    }
    private void slider(Canvas c,float l,float rr,float y,float v){
        line(StudioTheme.OUTLINE_STRONG,3);c.drawLine(l,y,rr,y,p);line(StudioTheme.ACCENT,3);c.drawLine(l,y,l+(rr-l)*v,y,p);
        fill(StudioTheme.ACCENT_INK);c.drawCircle(l+(rr-l)*v,y,6*d,p);
    }
    private void mark(Canvas c,float x,float y,int color){line(color,1.6f);float s=4*d;c.drawLine(x-s,y,x+s,y,p);c.drawLine(x,y-s,x,y+s,p);}

    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        boolean moving=ValueAnimator.areAnimatorsEnabled();
        float t=moving?((SystemClock.uptimeMillis()-started)%LOOP_MS)/(float)LOOP_MS:.72f;
        float w=getWidth(),h=getHeight(),fw=h*.70f,x=(w-fw)/2,y=h*.06f,fh=fw*1.25f;
        // Each loop fades out at the end so the restart never jumps.
        float a=moving?1-ease(t,.94f,1f):1;
        switch(scene){
            case BUILD:
                for(int i=0;i<5;i++){float in=ease(t,.04f+i*.12f,.18f+i*.12f);sheet(c,i,x,y-(1-in)*h*.35f,fw,VINYL[i],in*a);}
                break;
            case SHEETS:{
                float open=ease(t,.05f,.3f)-ease(t,.62f,.85f),sw=fw*.62f,step=Math.min(sw*1.12f,(w-sw)/4-2*d);
                for(int i=0;i<5;i++){float sx=w/2-sw/2+(i-2)*step*open,sy=(h-sw*1.25f)/2;
                    line(alpha(StudioTheme.OUTLINE_STRONG,open*a),1);box(c,sx,sy,sx+sw,sy+sw*1.25f,4);sheet(c,i,sx,sy,sw,VINYL[i],a);}
                break;}
            case LIGHT:{
                float v=.5f+.42f*(float)Math.sin(t*Math.PI*2);int[] lit=new int[5];
                for(int i=0;i<5;i++)lit[i]=v<.5f?mix(VINYL[i],0xff101418,(.5f-v)*1.3f):mix(VINYL[i],0xffffffff,(v-.5f)*.9f);
                flower(c,x,0,fw*.86f,lit,1,true);slider(c,w/2-w*.22f,w/2+w*.22f,h-9*d,v);break;}
            case SNIP:{
                float gone=ease(t,.62f,.78f);sheet(c,0,x,y,fw,VINYL[0],(1-gone)*a);flower(c,x,y,fw,VINYL,a,false);
                outline(path,x,y,fw);android.graphics.PathMeasure m=new android.graphics.PathMeasure(path,false);
                float at=ease(t,.05f,.55f);Path part=new Path();m.getSegment(0,m.getLength()*at,part,true);
                line(alpha(StudioTheme.ACCENT_INK,a),2);p.setPathEffect(new DashPathEffect(new float[]{6*d,4*d},0));c.drawPath(part,p);p.setPathEffect(null);
                float[] q=new float[2];m.getPosTan(m.getLength()*at,q,null);if(at<1)finger(c,p,d,q[0],q[1],.6f,a);break;}
            case MAT:{
                float s=h*.9f,l=(w-s)/2,top=h*.05f,size=.98f-.34f*ease(t,.2f,.6f);boolean fits=size<.8f;
                fill(0xff20405a);box(c,l,top,l+s,top+s,6);line(0x445CD6E8,1);
                for(int i=1;i<12;i++){float g=s*i/12;c.drawLine(l+g,top,l+g,top+s,p);c.drawLine(l,top+g,l+s,top+g,p);}
                float ah=s*size*1.12f,aw=ah/1.25f;flower(c,l+(s-aw)/2,top+(s-ah)/2,aw,VINYL,a,true);
                line(alpha(fits?0xff90E5BB:0xffF39A99,a),2.5f);box(c,l+(s-aw)/2-3*d,top+(s-ah)/2-3*d,l+(s+aw)/2+3*d,top+(s+ah)/2+3*d,5);break;}
            case STYLE:{
                float mix=ease(t,.12f,.42f)-ease(t,.72f,.92f);flower(c,x,y,fw,VINYL,1,true);
                c.save();c.clipRect(x,y,x+fw*mix,y+fh);fill(StudioTheme.SURFACE);c.drawRect(x,y,x+fw,y+fh,p);dots(c,x,y,fw,1);c.restore();
                if(mix>.01f&&mix<.99f){line(StudioTheme.ACCENT_INK,2);c.drawLine(x+fw*mix,y,x+fw*mix,y+fh,p);}break;}
            case CELLS:dots(c,x,y,fw,.55f+.45f*(float)Math.sin(t*Math.PI));break;
            case LINES:{
                float amount=.35f+.65f*(float)Math.sin(t*Math.PI);
                for(int i=0;i<15;i++){float ly=y+fh*(i+.5f)/15;
                    for(int k=0;k<30;k++){float lx=x+fw*k/30,dx=(k/30f-.5f),dy=((i+.5f)/15-.36f)*1.25f,tone=clamp(1-(float)Math.sqrt(dx*dx+dy*dy)*2.1f);
                        line(StudioTheme.ACCENT_INK,.8f+4.6f*tone*amount);p.setStrokeCap(Paint.Cap.BUTT);c.drawLine(lx,ly,lx+fw/30+1,ly,p);}}
                break;}
            case RENDER:{
                float v=.25f+.5f*ease(t,.08f,.35f);boolean busy=t>.38f&&t<.7f;float done=ease(t,.66f,.76f);
                float s=fw*.86f;
                c.save();dots(c,w/2-s/2,0,s,1-done);c.restore();flower(c,w/2-s/2,0,s,VINYL,done*a,true);
                slider(c,w/2-w*.22f,w/2+w*.22f,h-9*d,v);
                if(t<.38f)finger(c,p,d,w/2-w*.22f+w*.44f*v,h-9*d,1,1);
                if(busy){fill(StudioTheme.ACCENT);float bw=w*.16f,bx=w/2-w*.22f+(w*.44f-bw)*((t*6)%1);box(c,bx,h-22*d,bx+bw,h-19*d,2);}break;}
            case SWATCH:{
                float swap=ease(t,.35f,.5f)-ease(t,.86f,.96f);int[] now=new int[5];for(int i=0;i<5;i++)now[i]=mix(VINYL[i],ALTERNATE[i],swap);
                float s=fw*.80f,left=w/2-s-14*d;flower(c,left,h*.08f,s,now,1,true);
                float sx=w/2+16*d,cell=h*.17f;for(int i=0;i<5;i++){fill(now[i]);box(c,sx,h*.05f+i*cell,sx+cell*2.1f,h*.05f+(i+.82f)*cell,5);}
                finger(c,p,d,sx+cell*1.5f,h*.05f+3.45f*cell+(1-ease(t,.12f,.3f))*h*.2f,ease(t,.28f,.33f)-ease(t,.42f,.5f),1);break;}
            case CUT:{
                fill(StudioTheme.SURFACE);box(c,x,y,x+fw,y+fh,5);sheet(c,3,x,y,fw,VINYL[3],.9f);
                outline(path,x,y,fw);android.graphics.PathMeasure m=new android.graphics.PathMeasure(path,false);float[] q=new float[2];Path part=new Path();
                float at=ease(t,.02f,.88f);m.getSegment(0,m.getLength()*at,part,true);line(alpha(StudioTheme.ACCENT_INK,a),2);c.drawPath(part,p);
                m.getPosTan(m.getLength()*at,q,null);fill(alpha(0xffF2F7FB,a));path.reset();path.moveTo(q[0],q[1]);path.lineTo(q[0]-5*d,q[1]-15*d);path.lineTo(q[0]+5*d,q[1]-15*d);path.close();c.drawPath(path,p);
                box(c,q[0]-6*d,q[1]-34*d,q[0]+6*d,q[1]-14*d,3);break;}
            case MARKS:{
                float gap=(1-ease(t,.1f,.55f))*fw*.85f,ok=ease(t,.55f,.65f);
                for(int k=0;k<2;k++){float ox=x+(k==0?-gap:gap)*.6f;if(k==0){sheet(c,0,ox,y,fw,VINYL[0],a);sheet(c,1,ox,y,fw,VINYL[1],a);}else for(int i=2;i<5;i++)sheet(c,i,ox,y,fw,VINYL[i],a);
                    int color=alpha(mix(0xffFFC39E,0xff90E5BB,ok),a);float m=8*d;
                    mark(c,ox-m,y,color);mark(c,ox+fw+m,y,color);mark(c,ox-m,y+fh,color);mark(c,ox+fw+m,y+fh,color);}
                break;}
            case SEND:{
                float ph=h*.8f,pw=ph*.52f,px=w/2-w*.30f-pw/2,py=h*.1f,mw=h*.95f,mx=w/2+w*.24f-mw/2,my=h*.42f;
                line(StudioTheme.OUTLINE_STRONG,2);box(c,px,py,px+pw,py+ph,9);flower(c,px+pw*.17f,py+ph*.2f,pw*.66f,VINYL,1,true);
                fill(StudioTheme.SURFACE_HIGH);box(c,mx,my,mx+mw,my+h*.34f,9);line(StudioTheme.OUTLINE_STRONG,2);box(c,mx,my,mx+mw,my+h*.34f,9);
                fill(0xff20405a);box(c,mx+mw*.12f,my+h*.27f,mx+mw*.88f,my+h*.27f+h*.22f*ease(t,.7f,.9f)+3*d,3);
                for(int i=0;i<4;i++){float at=ease(t,.06f+i*.13f,.34f+i*.13f);if(at<=0||at>=1)continue;
                    float fx=px+pw+(mx-px-pw)*at,fy=h*.45f-(float)Math.sin(at*Math.PI)*h*.25f;fill(VINYL[i+1]);box(c,fx-9*d,fy-11*d,fx+9*d,fy+11*d,3);}
                break;}
            case WEED:{
                float peel=ease(t,.12f,.6f);fill(0xffEDEFF0);box(c,x,y,x+fw,y+fh,5);sheet(c,3,x,y,fw,VINYL[3],1);
                // Waste vinyl: the sheet minus the petals, lifting off from the lower left.
                c.save();c.translate(peel*fw*1.05f,peel*h*.02f);c.rotate(peel*16,x+fw,y+fh);path.reset();r.set(x,y,x+fw,y+fh);path.addRoundRect(r,5*d,5*d,Path.Direction.CW);
                float cx=x+fw/2,cy=y+fw*.45f,u=fw/100;Path petal=new Path();android.graphics.Matrix turn=new android.graphics.Matrix();
                for(int i=0;i<6;i+=2){petal.reset();petal.addOval(cx-u*8,cy-u*31,cx+u*8,cy-u*4,Path.Direction.CCW);turn.setRotate(i*60,cx,cy);petal.transform(turn);path.addPath(petal);}
                path.setFillType(Path.FillType.EVEN_ODD);fill(alpha(VINYL[3],(1-ease(t,.5f,.66f))));c.drawPath(path,p);path.setFillType(Path.FillType.WINDING);c.restore();break;}
            case SAVE:{
                float s=fw*.55f,drop=ease(t,.1f,.5f),bw=h*1.05f,bx=(w-bw)/2,by=h*.42f;fill(StudioTheme.ACCENT_FILL);box(c,bx,by-h*.09f,bx+bw*.42f,by+h*.2f,6);
                box(c,bx,by,bx+bw,h*.95f,8);flower(c,w/2-s/2,-h*.04f+drop*h*.36f,s,VINYL,1-ease(t,.42f,.52f),true);
                fill(StudioTheme.ACCENT_SOFT);box(c,bx,by+h*.13f,bx+bw,h*.95f,8);
                float tick=ease(t,.55f,.7f)*a;line(alpha(0xff90E5BB,tick),4);path.reset();path.moveTo(w/2-12*d,h*.74f);path.lineTo(w/2-3*d,h*.82f);path.lineTo(w/2+14*d,h*.64f);c.drawPath(path,p);break;}
            default:break;
        }
        if(moving&&isShown())postInvalidateDelayed(FRAME_MS);
    }
    /** The flower as a grid of dots whose size follows size (0..1). */
    private void dots(Canvas c,float x,float y,float w,float size){
        if(size<=.01f)return;
        int n=13;float cell=w/n;
        for(int j=0;j<n*5/4;j++)for(int i=0;i<n;i++){
            float gx=(i+.5f)/n*100-50,gy=(j+.5f)/n*100-45;double rr=Math.hypot(gx,gy);
            int k=rr<11?4:rr<31?(((int)Math.floor((Math.toDegrees(Math.atan2(gx,-gy))+390)/60)%2)==0?3:2):Math.hypot(gx-23,gy+18)<16?2:gy>43||Math.abs(gx)<3&&gy>0?1:0;
            fill(VINYL[k]);c.drawCircle(x+(i+.5f)*cell,y+(j+.5f)*cell,cell*(k==0?.26f:.46f)*size,p);
        }
    }
}
