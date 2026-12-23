package local.floatlite;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.Configuration;
import android.provider.Settings;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Bubble extends Service {
    static Bubble active;
    WindowManager wm;
    SharedPreferences prefs;
    final Map<String,Overlay> windows=new LinkedHashMap<>();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("float","悬浮文字",NotificationManager.IMPORTANCE_LOW));
        PendingIntent edit=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,"float").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("轻悬文正在运行").setContentText("点此管理悬浮条目").setContentIntent(edit).setOngoing(true).build());
        if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
        prefs=getSharedPreferences("note",0);
        wm=getSystemService(WindowManager.class);
        active=this;
        Set<String> wanted=prefs.getStringSet("visible",Collections.emptySet());
        for(String key:new ArrayList<>(windows.keySet())){
            if(!wanted.contains(key))windows.remove(key).close();
        }
        for(String key:prefs.getString("items","").split(",")){
            if(!wanted.contains(key))continue;
            Overlay overlay=windows.get(key);
            if(overlay==null){
                overlay=new Overlay(key,windows.size());
                windows.put(key,overlay);
            }
            overlay.render();
        }
        setEditing(Main.editing);
        if(windows.isEmpty()){stopSelf();return START_NOT_STICKY;}
        return START_STICKY;
    }
    void setEditing(boolean editing){
        for(Overlay item:windows.values())item.panel.setVisibility(editing?View.INVISIBLE:View.VISIBLE);
    }
    public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);
        for(Overlay item:windows.values())item.render();
    }
    public void onDestroy(){
        active=null;
        for(Overlay item:windows.values())item.close();
        windows.clear();
        super.onDestroy();
    }
    class Overlay {
        WindowManager.LayoutParams params;
        Panel panel;
        TextView text;
        Bitmap image;
        String key;
        float zoom;
        boolean small,attached;
        Overlay(String id,int index){
            key=id;
            params=new WindowManager.LayoutParams(-2,-2,2038,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
            params.gravity=Gravity.TOP|Gravity.LEFT;
            params.x=prefs.getInt("x"+key,dp(12+index%4*36));
            params.y=prefs.getInt("y"+key,dp(40+index%6*76));
            panel=new Panel();
            text=new OutlinedText();
            panel.addView(text);
            small=prefs.getBoolean("small"+key,false);
            zoom=prefs.getFloat("zoom"+key,0.55f);
        }
        void close(){
            if(attached)wm.removeView(panel);
            image=null;
        }
        void render(){
            if(small)image=null;
            else if(key.startsWith("p") && image==null){
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                String path=getFileStreamPath(key).getPath();
                BitmapFactory.decodeFile(path,options);
                options.inJustDecodeBounds=false;
                options.inSampleSize=1;
                while((long)options.outWidth*options.outHeight/options.inSampleSize/options.inSampleSize>1800000)
                    options.inSampleSize*=2;
                image=BitmapFactory.decodeFile(path,options);
            }
            Point bounds=new Point();
            wm.getDefaultDisplay().getSize(bounds);
            int width=Math.max(dp(40),bounds.x-dp(12));
            int height=Math.max(dp(40),bounds.y-dp(64));
            GradientDrawable bg=new GradientDrawable();
            bg.setColor(small?0xe6203432:Color.TRANSPARENT);
            bg.setShape(GradientDrawable.OVAL);
            panel.setBackground(small?new InsetDrawable(bg,dp(6)):null);
            panel.setPadding(0,0,0,0);
            int side=prefs.getBoolean("right"+key,false)?Gravity.RIGHT:Gravity.LEFT;
            text.setGravity(small?Gravity.CENTER:Gravity.CENTER_VERTICAL|side);
            text.setTextColor(0xffed1010);
            text.setTextSize(small?5:prefs.getInt("sp"+key,20));
            text.setText(small?"":prefs.getString(key,""));
            int pad=small?0:dp(10);
            text.setPadding(pad,pad,pad,pad);
            text.setMinHeight(dp(28));
            text.setMinWidth(dp(28));
            text.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.AT_MOST),0);
            params.width=small?dp(28):text.getMeasuredWidth();
            params.height=small?dp(28):Math.min(text.getMeasuredHeight(),height*2/3);
            text.setVisibility(image==null?View.VISIBLE:View.GONE);
            if(image!=null && !small){
                float scale=Math.min((float)width/image.getWidth(),(float)height/image.getHeight())*zoom;
                params.width=Math.max(dp(28),Math.round(image.getWidth()*scale));
                params.height=Math.max(dp(28),Math.round(image.getHeight()*scale));
            }
            panel.invalidate();
            panel.maxX=width-params.width;
            panel.maxY=height-params.height;
            panel.clamp();
            if(attached)wm.updateViewLayout(panel,params);
            else{wm.addView(panel,params);attached=true;}
        }
        class OutlinedText extends TextView {
            OutlinedText(){super(Bubble.this);}
            @Override protected void onDraw(Canvas canvas){
                if(!small && getLayout()!=null){
                    Paint paint=getPaint();
                    int color=paint.getColor();
                    float width=paint.getStrokeWidth();
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeJoin(Paint.Join.ROUND);
                    paint.setStrokeWidth(Math.max(1.5f,Math.min(dp(2),getTextSize()*0.12f)));
                    paint.setColor(Color.WHITE);
                    canvas.save();
                    canvas.translate(getCompoundPaddingLeft(),getTotalPaddingTop());
                    getLayout().draw(canvas);
                    canvas.restore();
                    paint.setColor(color);
                    paint.setStrokeWidth(width);
                    paint.setStyle(Paint.Style.FILL);
                }
                super.onDraw(canvas);
            }
        }
        class Panel extends ScrollView {
            int maxX,maxY,x,y,startScroll;
            float downX,downY;
            long time;
            int mode;
            int slop=ViewConfiguration.get(Bubble.this).getScaledTouchSlop();
            Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
            float distance,initialZoom;
            Panel(){super(Bubble.this);setVerticalScrollBarEnabled(false);}
            @Override protected void dispatchDraw(Canvas canvas){
                if(image==null || small){super.dispatchDraw(canvas);return;}
                float ratio=Math.min((float)getWidth()/image.getWidth(),(float)getHeight()/image.getHeight());
                canvas.save();
                canvas.translate((getWidth()-image.getWidth()*ratio)/2,(getHeight()-image.getHeight()*ratio)/2);
                canvas.scale(ratio,ratio);
                canvas.drawBitmap(image,0,0,filter);
                canvas.restore();
            }
            void clamp(){
                params.x=Math.max(0,Math.min(maxX,params.x));
                params.y=Math.max(0,Math.min(maxY,params.y));
            }
            public boolean dispatchTouchEvent(MotionEvent e){
                if(image!=null && !small && e.getPointerCount()>=2){
                    float span=(float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));
                    if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){
                        mode=3;
                        distance=Math.max(1,span);
                        initialZoom=zoom;
                    }else if(mode==3 && e.getActionMasked()==MotionEvent.ACTION_MOVE){
                        zoom=Math.max(0.15f,Math.min(1f,initialZoom*span/distance));
                        render();
                    }
                    return true;
                }
                int dx=Math.round(e.getRawX()-downX),dy=Math.round(e.getRawY()-downY);
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        downX=e.getRawX();downY=e.getRawY();
                        x=params.x;y=params.y;time=e.getEventTime();
                        startScroll=getScrollY();mode=0;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if(mode==0 && Math.hypot(dx,dy)>slop){
                            boolean scroll=image==null && !small && text.getHeight()>getHeight() && Math.abs(dy)>Math.abs(dx) && e.getEventTime()-time<300;
                            mode=scroll?2:1;
                        }
                        if(mode==2)scrollTo(0,startScroll-dy);
                        if(mode==1){
                            params.x=x+dx;params.y=y+dy;clamp();
                            wm.updateViewLayout(this,params);
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                        if(mode==3)prefs.edit().putFloat("zoom"+key,zoom).apply();
                        if(mode==0 && Math.hypot(dx,dy)<=slop && e.getEventTime()-time<400){
                            small=!small;
                            scrollTo(0,0);
                            render();
                        }
                        prefs.edit().putBoolean("small"+key,small).putInt("x"+key,params.x).putInt("y"+key,params.y).apply();
                }
                return true;
            }
        }
    }
}
