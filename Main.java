package local.floatlite;
import android.app.*;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.net.Uri;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.*;
import java.io.*;
import java.util.*;

public class Main extends Activity {
    SharedPreferences prefs;
    EditText note;
    TextView size;
    Button show;
    int sp;
    static boolean editing;
    Button choose,manage;
    Set<String> visible(){
        return new HashSet<>(prefs.getStringSet("visible",Collections.emptySet()));
    }
    void applyWindows(Set<String> keys){
        prefs.edit().putStringSet("visible",keys).apply();
        manage.setText("管理悬浮 · "+keys.size());
        if(keys.isEmpty())stopService(new Intent(this,Bubble.class));
        else if(Settings.canDrawOverlays(this))startForegroundService(new Intent(this,Bubble.class));
        else startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
    }
    void manageWindows(){
        saveDraft();
        Set<String> keys=visible();
        String[] labels=new String[ids.size()];
        boolean[] checked=new boolean[ids.size()];
        for(int j=0;j<ids.size();j++){
            labels[j]=(j+1)+"  "+title(ids.get(j));
            checked[j]=keys.contains(ids.get(j));
        }
        new AlertDialog.Builder(this).setTitle("勾选同时悬浮的条目")
            .setMultiChoiceItems(labels,checked,(dialog,index,on)->{
                if(on)keys.add(ids.get(index));else keys.remove(ids.get(index));
            }).setNegativeButton("取消",null).setPositiveButton("应用",(dialog,which)->{
                keys.removeIf(k->!k.startsWith("p") && prefs.getString(k,"").trim().isEmpty());
                applyWindows(keys);
                if(!keys.isEmpty() && Settings.canDrawOverlays(this))moveTaskToBack(true);
            }).show();
    }
    ImageView photo;
    SeekBar slider;
    RadioGroup alignment;
    TextView hint;
    ArrayList<String> ids=new ArrayList<>();
    String current;
    boolean importing;

    String title(String key){
        if(key.startsWith("p"))return "图片 · "+prefs.getString(key,"");
        String value=prefs.getString(key,"").trim().replace('\n',' ');
        return value.isEmpty()?"新文案":value.substring(0,Math.min(value.length(),24));
    }
    void saveDraft(){
        if(current==null || current.startsWith("p"))return;
        prefs.edit().putString(current,note.getText().toString())
            .putInt("sp"+current,sp).putBoolean("right"+current,alignment.getCheckedRadioButtonId()==103).apply();
    }
    void select(String key){
        current=key;
        prefs.edit().putString("items",String.join(",",ids)).putString("selected",key).apply();
        choose.setText("切换条目  ·  "+(ids.indexOf(key)+1)+" / "+ids.size()+"  ▾");
        boolean image=key.startsWith("p");
        for(View v:new View[]{note,slider,size,alignment})v.setVisibility(image?View.GONE:View.VISIBLE);
        photo.setVisibility(image?View.VISIBLE:View.GONE);
        photo.setImageDrawable(null);
        if(image){
            Bitmap bitmap=BitmapFactory.decodeFile(getFileStreamPath(key).getPath());
            photo.setImageBitmap(bitmap);
            if(bitmap==null)Toast.makeText(this,"图片读取失败，请重新添加",Toast.LENGTH_LONG).show();
        }else{
            note.setText(prefs.getString(key,""));
            slider.setProgress(prefs.getInt("sp"+key,prefs.getInt("sp",20)));
            alignment.check(prefs.getBoolean("right"+key,prefs.getBoolean("right",false))?103:102);
        }
        hint.setText(image?"双指缩放图片，单指拖动。轻点收起或展开。":"轻点收起或展开，按住拖动，长文可上下滚动。");
    }
    void addText(){
        saveDraft();
        if(current!=null && !current.startsWith("p") && note.getText().length()==0){
            note.requestFocus();
            return;
        }
        String key="t"+UUID.randomUUID();
        ids.add(key);
        select(key);
    }
    void removeCurrent(){
        String old=current;
        Set<String> keys=visible();
        keys.remove(old);
        ids.remove(old);
        current=null;
        if(ids.isEmpty())addText();else select(ids.get(0));
        SharedPreferences.Editor cleanup=prefs.edit().remove(old);
        for(String prefix:new String[]{"zoom","small","x","y","sp","right"})cleanup.remove(prefix+old);
        cleanup.apply();
        applyWindows(keys);
        if(old.startsWith("p"))deleteFile(old);
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=7 || result!=RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData();
        importing=true;
        show.setEnabled(false);
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        new Thread(()->{
            String key="p"+UUID.randomUUID();
            try{
                BitmapFactory.Options opts=new BitmapFactory.Options();
                opts.inJustDecodeBounds=true;
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    BitmapFactory.decodeStream(in,null,opts);
                }
                if(opts.outWidth<=0 || opts.outHeight<=0)throw new IOException();
                opts.inJustDecodeBounds=false;
                opts.inSampleSize=1;
                while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>2048)opts.inSampleSize*=2;
                Bitmap bitmap;
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    bitmap=BitmapFactory.decodeStream(in,null,opts);
                }
                if(bitmap==null)throw new IOException();
                try(FileOutputStream out=openFileOutput(key,MODE_PRIVATE)){
                    if(!bitmap.compress(Bitmap.CompressFormat.WEBP,95,out))throw new IOException();
                }
                bitmap.recycle();
                runOnUiThread(()->{
                    if(isDestroyed()){deleteFile(key);return;}
                    saveDraft();
                    prefs.edit().putString(key,android.text.format.DateFormat.format("MM-dd HH:mm:ss",new Date()).toString()).apply();
                    ids.add(key);
                    select(key);
                });
            }catch(Exception ex){
                deleteFile(key);
                runOnUiThread(()->Toast.makeText(this,"无法读取这张图片，请换一张",Toast.LENGTH_LONG).show());
            }finally{
                runOnUiThread(()->{
                    importing=false;
                    show.setEnabled(true);
                    setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                });
            }
        }).start();
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable box(int color){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(16));
        return d;
    }
    TextView label(String s,int n){
        TextView v=new TextView(this);
        v.setText(s);
        v.setTextSize(n);
        v.setTextColor(0xff17352f);
        v.setPadding(0,dp(12),0,dp(12));
        return v;
    }
    Button button(String s,boolean primary){
        Button b=new Button(this);
        b.setText(s);
        b.setTextSize(16);
        b.setTextColor(primary?0xffffffff:0xff146655);
        b.setBackground(box(primary?0xff116957:0xffe1eee8));
        return b;
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("note",0);
        sp=prefs.getInt("sp",20);
        getWindow().setStatusBarColor(0xff116957);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff4f7f4);
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(22),dp(24),dp(22),dp(20));
        scroll.addView(page);
        choose=button("",false);
        page.addView(choose,-1,dp(46));
        LinearLayout actions=new LinearLayout(this);
        Button add=button("＋文案",false);
        Button pick=button("＋图片",false);
        Button remove=button("删除",false);
        for(Button b:new Button[]{add,pick,remove}){
            b.setMinWidth(0);
            b.setPadding(0,0,0,0);
            LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,dp(44),1);
            cell.setMargins(dp(2),dp(8),dp(2),dp(8));
            actions.addView(b,cell);
        }
        page.addView(actions);
        photo=new ImageView(this);
        page.addView(photo,-1,dp(220));
        note=new EditText(this);
        note.setSaveEnabled(false);
        note.setHint("输入要悬浮的文字");
        note.setText(prefs.getString("text",""));
        note.setGravity(Gravity.TOP|Gravity.START);
        note.setBackground(box(0xffffffff));
        note.setPadding(dp(16),dp(14),dp(16),dp(14));
        page.addView(note,-1,dp(210));
        size=label("",16);
        page.addView(size);
        slider=new SeekBar(this);
        slider.setMin(5);
        slider.setMax(60);
        slider.setProgress(sp);
        preview();
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){sp=value;preview();}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        page.addView(slider,-1,dp(48));
        alignment=new RadioGroup(this);
        alignment.setOrientation(LinearLayout.HORIZONTAL);
        RadioButton left=new RadioButton(this);
        RadioButton right=new RadioButton(this);
        left.setId(102);
        right.setId(103);
        left.setText("左对齐");
        right.setText("右对齐");
        alignment.addView(left,new LinearLayout.LayoutParams(0,dp(48),1));
        alignment.addView(right,new LinearLayout.LayoutParams(0,dp(48),1));
        alignment.setOnCheckedChangeListener((group,id)->
            note.setGravity(Gravity.TOP | (id==right.getId()?Gravity.RIGHT:Gravity.LEFT)));
        alignment.check(prefs.getBoolean("right",false)?right.getId():left.getId());
        page.addView(alignment);
        note.setTextColor(0xffed1010);
        hint=label("",14);
        page.addView(hint);
        show=button("显示悬浮文字",true);
        page.addView(show,-1,dp(54));
        page.addView(new View(this),-1,dp(12));
        Button stop=button("全部关闭",false);
        manage=button("管理悬浮",false);
        LinearLayout row=new LinearLayout(this);
        row.addView(manage,new LinearLayout.LayoutParams(0,dp(48),1.3f));
        row.addView(new View(this),dp(8),1);
        row.addView(stop,new LinearLayout.LayoutParams(0,dp(48),1));
        page.addView(row);
        manage.setOnClickListener(v->manageWindows());
        setContentView(scroll);
        if(!prefs.contains("items")){
            prefs.edit().putString("t0",prefs.getString("text","")).putString("showing","t0").apply();
        }
        if(!prefs.contains("visible")){
            String old=prefs.getString("showing","");
            Set<String> keys=new HashSet<>();
            if(!old.isEmpty() && !prefs.getString(old,"").isEmpty())keys.add(old);
            prefs.edit().putStringSet("visible",keys).putInt("x"+old,prefs.getInt("x",dp(16)))
                .putInt("y"+old,prefs.getInt("y",dp(100))).putBoolean("small"+old,prefs.getBoolean("small",false)).apply();
        }
        manage.setText("管理悬浮 · "+visible().size());
        ids.addAll(Arrays.asList(prefs.getString("items","t0").split(",")));
        select(prefs.getString("selected",ids.get(0)));
        choose.setOnClickListener(v->{
            saveDraft();
            String[] names=new String[ids.size()];
            for(int j=0;j<names.length;j++)names[j]=(j+1)+"  "+title(ids.get(j));
            new AlertDialog.Builder(this).setTitle("切换条目").setItems(names,(dialog,index)->select(ids.get(index))).show();
        });
        add.setOnClickListener(v->addText());
        remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("删除当前条目？")
            .setNegativeButton("取消",null).setPositiveButton("删除",(dialog,which)->removeCurrent()).show());
        pick.setOnClickListener(v->{
            if(!importing)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),7);
        });
        show.setOnClickListener(v->{
            if(!Settings.canDrawOverlays(this)){
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
                return;
            }
            boolean image=current.startsWith("p");
            if(image && photo.getDrawable()==null)return;
            if(!image && note.getText().toString().trim().isEmpty()){note.setError("请先输入文字");return;}
            saveDraft();
            Set<String> keys=visible();
            keys.add(current);
            prefs.edit().putBoolean("small"+current,false).apply();
            applyWindows(keys);
            moveTaskToBack(true);
        });
        stop.setOnClickListener(v->{
            applyWindows(Collections.emptySet());
            Toast.makeText(this,"悬浮窗已关闭",Toast.LENGTH_SHORT).show();
        });
    }
    void preview(){note.setTextSize(sp);size.setText("字号    "+sp+" sp");}
    protected void onPause(){
        saveDraft();
        editing=false;
        if(Bubble.active!=null)Bubble.active.setEditing(false);
        super.onPause();
    }
    protected void onResume(){
        editing=true;
        if(Bubble.active!=null)Bubble.active.setEditing(true);
        super.onResume();
        show.setText(Settings.canDrawOverlays(this)?"加入悬浮 / 更新当前条目":"允许显示在其他应用上层");
    }
}
