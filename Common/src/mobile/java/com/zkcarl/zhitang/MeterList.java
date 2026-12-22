/*      This file is part of Zhitang (知糖), a proprietary Android CGM application.   */
/*      Copyright (c) zkcarl. All rights reserved.                                   */
/*                                                                                   */
package com.zkcarl.zhitang;

import static android.graphics.Color.YELLOW;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static com.zkcarl.zhitang.Applic.backgroundcolor;
import static com.zkcarl.zhitang.Applic.isWearable;
import static com.zkcarl.zhitang.BluetoothGlucoseMeter.getExistingGatt;
import static com.zkcarl.zhitang.Natives.getCalibrator;
import static com.zkcarl.zhitang.Natives.getInvertColors;
import static com.zkcarl.zhitang.NumberView.smallScreen;
import static com.zkcarl.zhitang.RingTones.EnableControls;
import static com.zkcarl.zhitang.settings.Settings.removeContentView;
import static com.zkcarl.zhitang.util.getbutton;
import static com.zkcarl.zhitang.util.getlabel;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

import com.zkcarl.zhitang.Layout;
import com.zkcarl.zhitang.MainActivity;
import com.zkcarl.zhitang.Natives;
import com.zkcarl.zhitang.util;

import static android.graphics.Color.RED;
import static android.widget.LinearLayout.VERTICAL;

public class MeterList {
//  static private final String LOG_ID ="MeterList";
static final class MeterView extends Layout{
   int meterIndex;
   TextView text;
   CheckBox active;
   void setdata(int index) {
         meterIndex=index;
         String name=Natives.GlucoseMeterDeviceName(index);
         String addr=Natives.GlucoseMeterDeviceAddress( index);
         boolean a=Natives.GlucoseMeterGetActive(index);
         long lastused=Natives.GlucoseMeterGetLastTime(index);
         String addtext=name+"\n"+addr+(lastused>0L?("\n"+text.getContext().getString(R.string.last)+bluediag.datestr(lastused)):"");
         if(a) {
            Context context=getContext();
            var gatt=getExistingGatt(index);
            if(gatt!=null) {
                gatt.view=this;
                if(gatt.connectedTime>gatt.disconnectedTime) {
                    addtext+="\n"+context.getString(R.string.isconnected)+": "+bluediag.datestr(gatt.connectedTime);
                    if(gatt.receivedTime==0L)
                        addtext+=gatt.isBonded?"\nBonded":"\nNot bonded";
                    }
                else {  
                    if(gatt.disconnectedTime>0L) {
                        addtext+="\n"+context.getString(R.string.isdisconnected)+": "+bluediag.datestr(gatt.disconnectedTime);
                        if(gatt.receivedTime==0L)
                            addtext+=gatt.isBonded?"\nWas bonded":"\nWas not bonded";
                        }

                      }
                if(gatt.receivedTime>0L) {
                    addtext+="\n"+context.getString(gatt.newvalues?R.string.newdata:R.string.nonewdata)+": "+bluediag.datestr(gatt. receivedTime);
                        }
                  }
            }
        text.setText(addtext);
         active.setChecked(a);
        }
    MeterView(MainActivity act,TextView t,CheckBox b) {
        super(act,(l,w,h)->{
             return new int[] {w,h};
               },new View[]{t},new View[]{b});
        text=t;
        active=b;
        meterIndex=-1;
        active.setOnCheckedChangeListener( (buttonView,  isChecked) -> {
            if(meterIndex>=0) {
                if(Natives.GlucoseMeterSetActive(meterIndex,isChecked)) {
                    if(isChecked) {
                           var gatt=BluetoothGlucoseMeter.addDevice(meterIndex,null);
                           if(gatt!=null) gatt.view=this;
                            }
                     else
                            BluetoothGlucoseMeter.removeDevice(meterIndex);
                    }
                }
                } );
        active.setText(R.string.active);
        float density=GlucoseCurve.metrics.density;
        var marg=getMargins(active);
        marg.leftMargin=0;
        marg.rightMargin=(int)(density*10);
        int pad=(int)(5.0*density);
        setPadding(pad,pad,pad,(int)(density*8.0));

        setLayoutParams(new ViewGroup.LayoutParams(WRAP_CONTENT , ViewGroup.LayoutParams.WRAP_CONTENT));

        }

    MeterView(MainActivity act) {
        this(act,new TextView(act),new CheckBox(act));
        }
    };
   static  class MeterListViewHolder extends RecyclerView.ViewHolder {
       public MeterListViewHolder(MeterView view) {
         super(view);
        }
   }


public static  class MeterListViewAdapter extends RecyclerView.Adapter<MeterListViewHolder> {
        MeterListViewAdapter() {
            }

       @NonNull
      @Override
       public MeterListViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
           MeterView view=new MeterView((MainActivity)parent.getContext());
           return new MeterListViewHolder(view);
       }


      @Override
      public void onBindViewHolder(final MeterListViewHolder holder, int pos) {
         MeterView text=(MeterView)holder.itemView;
         text.setdata(pos);
          }
           @Override
       public int getItemCount() {
            return Natives.GlucoseMeterCount();

           }

   }
static public void show(MainActivity act, View parent) {
     if(Natives.staticnum()) {
            if(parent!=null)
                 EnableControls(parent,false);
            help.help(R.string.staticnum,act,l->{if(parent!=null)
                    EnableControls(parent,true);});
;
            return;
            }
     if(parent!=null) parent.setVisibility(GONE);
      RecyclerView recycle = new RecyclerView(act);
      recycle.setHasFixedSize(true);
      recycle.setLayoutParams(new ViewGroup.LayoutParams(   ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      var lin=new GridLayoutManager(act,2);
      recycle.setLayoutManager(lin);
      var meteradapt = new MeterListViewAdapter();
      recycle.setAdapter(meteradapt);
      var close=getbutton(act,R.string.closename);
      close.setOnClickListener( v -> { 
            MainActivity.doonback();
            });
      var devices=getbutton(act,R.string.finddevices);
      devices.setOnClickListener( v -> { 
            DeviceList.show(act,meteradapt);
            });
       var help=getbutton(act,R.string.helpname);
        View[] firstrow=new View[]{help,devices,close};
      Layout layout=new Layout(act,(x,w,h)->{
             return new int[] {w,h};
               },new View[]{recycle},firstrow); 
        help.setOnClickListener(v-> com.zkcarl.zhitang.help.help(R.string.GlucoseMeterList,act));
       layout.setBackgroundColor(backgroundcolor);
        float density=GlucoseCurve.metrics.density;
    layout.setPadding((int)(density*5.0)+MainActivity.systembarLeft,MainActivity.systembarTop,MainActivity.systembarRight+(int)(density*8.0),MainActivity.systembarBottom);

     act.addContentView(layout, new ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT));
      MainActivity.setonback(()-> {
           BluetoothGlucoseMeter.zeroViews();
           removeContentView(layout);
            parent.setVisibility(VISIBLE);
        });
      }

}
