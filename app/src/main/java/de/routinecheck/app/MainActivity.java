package de.routinecheck.app;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG=0xff0b121c,CARD=0xff14212e,BORDER=0xff273b4d,TEAL=0xff56e5cc,
        LIGHT=0xffecf4f8,MUTED=0xffa0b6c8,PURPLE=0xffc4b5fd,INK=0xff071b1c;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy",Locale.GERMANY);
    private static final DateTimeFormatter SHORT=DateTimeFormatter.ofPattern("dd.MM.",Locale.GERMANY);
    private TrackerStore store;
    private int tab=0;
    private LocalDate selected=LocalDate.now();
    private LocalDate lastToday=LocalDate.now();
    private ScrollView scroll;
    private LinearLayout body;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        try{store=new TrackerStore(this);}
        catch(Exception ex){
            new AlertDialog.Builder(this).setTitle("Daten nicht lesbar").setMessage("Das Protokoll konnte nicht geöffnet werden. Vorhandene Daten wurden nicht verändert.")
                .setPositiveButton("Schließen",(d,w)->finish()).show();return;
        }
        show(false);
    }
    @Override protected void onResume(){
        super.onResume();
        if(store!=null){
            try{store=new TrackerStore(this);}catch(Exception e){return;}
            if(!lastToday.equals(LocalDate.now())){
                if(selected.equals(lastToday))selected=LocalDate.now();
                lastToday=LocalDate.now();
            }
            show(true);
            RoutineWidget.refresh(this);
        }
    }
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private GradientDrawable box(int bg,int border,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setCornerRadius(dp(radius));
        if(border!=0)d.setStroke(dp(1),border); return d;
    }
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String value,float size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(true);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private void margin(LinearLayout parent,View child,int top,int bottom){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);lp.bottomMargin=dp(bottom);parent.addView(child,lp);
    }
    private void gap(LinearLayout parent,int n){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(-1,dp(n)));}
    private Button btn(String label,int color,int bg,int border,Runnable run){
        Button b=new Button(this);b.setText(label);b.setTextSize(15);b.setTextColor(color);b.setAllCaps(false);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(dp(9),dp(8),dp(9),dp(8));b.setBackground(box(bg,border,12));
        b.setOnClickListener(v->run.run());return b;
    }
    private LinearLayout panel(){
        LinearLayout p=col();p.setBackground(box(CARD,BORDER,18));p.setPadding(dp(14),dp(12),dp(14),dp(12));return p;
    }
    private void changeTab(int next){
        if(next==0)selected=LocalDate.now();
        tab=next;show(false);
    }
    private void show(boolean keepScroll){
        int saved=keepScroll&&scroll!=null?scroll.getScrollY():0;
        LinearLayout root=col();root.setBackgroundColor(BG);
        if(Build.VERSION.SDK_INT>=30){
            root.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets s=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(s.left,s.top,s.right,s.bottom);return insets;
            });
        }else root.setFitsSystemWindows(true);

        LinearLayout header=row();header.setPadding(dp(18),dp(10),dp(18),dp(10));
        LinearLayout label=col();label.addView(text("Routine-Check",26,LIGHT,true));
        label.addView(text("Dein persönliches Protokoll",13,MUTED,false));
        header.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        Button add=btn("+ Eintrag",INK,TEAL,0,()->editDialog(null));
        header.addView(add,new LinearLayout.LayoutParams(-2,dp(46)));root.addView(header);

        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        body=col();body.setPadding(dp(18),dp(8),dp(18),dp(18));scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(tab==0)dayView();else if(tab==1)weekView();else manageView();

        LinearLayout footer=col();footer.setBackgroundColor(BG);footer.setPadding(dp(14),dp(8),dp(14),dp(9));
        LinearLayout nav=row();
        String[] tabs={"Tag","Woche","Einträge"};
        for(int i=0;i<tabs.length;i++){
            int index=i;
            Button b=btn(tabs[i],tab==i?INK:MUTED,tab==i?TEAL:CARD,tab==i?0:BORDER,()->changeTab(index));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);if(i>0)lp.leftMargin=dp(6);
            nav.addView(b,lp);
        }
        footer.addView(nav);root.addView(footer);
        setContentView(root);root.requestApplyInsets();
        if(saved>0)scroll.post(()->scroll.scrollTo(0,saved));
    }
    private void dateNav(String title,String subtitle,Runnable prev,Runnable next,boolean canNext){
        LinearLayout bar=row();
        Button left=btn("‹",LIGHT,CARD,BORDER,prev);
        left.setContentDescription("Vorheriger Zeitraum");
        bar.addView(left,new LinearLayout.LayoutParams(dp(42),dp(44)));
        LinearLayout dates=col();dates.setGravity(Gravity.CENTER);TextView t=text(title,19,LIGHT,true);t.setGravity(Gravity.CENTER);
        TextView s=text(subtitle,13,MUTED,false);s.setGravity(Gravity.CENTER);
        dates.addView(t);dates.addView(s);
        LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(0,-2,1);dl.leftMargin=dp(6);dl.rightMargin=dp(6);bar.addView(dates,dl);
        Button right=btn("›",canNext?LIGHT:MUTED,CARD,BORDER,next);right.setEnabled(canNext);right.setAlpha(canNext?1f:0.4f);
        right.setContentDescription("Nächster Zeitraum");bar.addView(right,new LinearLayout.LayoutParams(dp(42),dp(44)));
        margin(body,bar,4,12);
    }
    private void dayView(){
        LocalDate today=LocalDate.now();
        dateNav(selected.equals(today)?"Heute":selected.format(DateTimeFormatter.ofPattern("EEEE",Locale.GERMANY)),
            selected.format(DateTimeFormatter.ofPattern("d. MMMM yyyy",Locale.GERMANY)),
            ()->{selected=selected.minusDays(1);show(false);},
            ()->{if(selected.isBefore(LocalDate.now()))selected=selected.plusDays(1);show(false);},selected.isBefore(today));
        ArrayList<JSONObject> scheduled=new ArrayList<>(),other=new ArrayList<>();
        int count=0;
        for(JSONObject e:store.entries()){
            if(!TrackerStore.existsOn(e,selected))continue;
            if(TrackerStore.planned(e,selected)){scheduled.add(e);if(TrackerStore.marked(e,selected))count++;}
            else other.add(e);
        }
        if(store.entries().isEmpty()){empty("Noch keine Einträge","Lege einen Namen und deinen eigenen Rhythmus fest.");return;}
        LinearLayout summary=panel();summary.addView(text("Dokumentiert",14,MUTED,false));
        LinearLayout numbers=row();numbers.addView(text(count+" / "+scheduled.size(),30,TEAL,true),new LinearLayout.LayoutParams(0,-2,1));
        TextView desc=text("für diesen Tag geplant",14,MUTED,false);desc.setGravity(Gravity.END);numbers.addView(desc,new LinearLayout.LayoutParams(-2,-2));
        summary.addView(numbers);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(Math.max(1,scheduled.size()));progress.setProgress(count);progress.setProgressTintList(ColorStateList.valueOf(TEAL));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(BORDER));summary.addView(progress,new LinearLayout.LayoutParams(-1,dp(8)));
        margin(body,summary,0,16);
        if(scheduled.isEmpty())margin(body,text("Keine Einträge für diesen Tag geplant.",16,MUTED,false),0,8);
        else section("Geplant");
        for(JSONObject e:scheduled)dayCard(e,true);
        if(!other.isEmpty()){
            section("Weitere Einträge");
            for(JSONObject e:other)dayCard(e,false);
        }
        margin(body,text("Ein Häkchen dokumentiert nur, was du tatsächlich erfasst hast.",13,MUTED,false),13,4);
    }
    private void dayCard(JSONObject e,boolean planned){
        boolean marked=TrackerStore.marked(e,selected);
        LinearLayout holder=panel();holder.setBackground(box(marked?0xff152d30:CARD,marked?TEAL:BORDER,16));
        LinearLayout line=row();
        LinearLayout words=col();
        words.addView(text(TrackerStore.name(e),18,LIGHT,true));
        words.addView(text(TrackerStore.rhythm(e,selected)+(planned?"":" · nicht geplant"),13,MUTED,false));
        if(marked)words.addView(text("Erfasst",13,TEAL,true));
        line.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        Button check=btn(marked?"✓":"○",marked?INK:TEAL,marked?TEAL:BG,marked?0:TEAL,()->toggle(e,selected));
        check.setTextSize(22);check.setContentDescription((marked?"Häkchen entfernen: ":"Erfassung markieren: ")+TrackerStore.name(e));
        line.addView(check,new LinearLayout.LayoutParams(dp(51),dp(49)));
        holder.addView(line);holder.setOnClickListener(v->toggle(e,selected));
        margin(body,holder,0,9);
    }
    private void toggle(JSONObject e,LocalDate d){
        try{store.toggle(e,d);show(true);}
        catch(Exception ex){toast("Speichern fehlgeschlagen. Bitte erneut versuchen.");}
    }
    private LocalDate monday(LocalDate d){return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));}
    private void weekView(){
        LocalDate start=monday(selected),today=LocalDate.now(),end=start.plusDays(6),current=monday(today);
        dateNav("Wochenübersicht",start.format(SHORT)+" – "+end.format(SHORT)+" "+end.getYear(),
            ()->{selected=start.minusWeeks(1);show(false);},
            ()->{if(start.isBefore(current))selected=start.plusWeeks(1);show(false);},start.isBefore(current));
        if(store.entries().isEmpty()){empty("Noch keine Einträge","Deine Wochenübersicht erscheint nach dem ersten Eintrag.");return;}
        margin(body,text("✓ erfasst  ·  ○ geplant  ·  – nicht geplant",13,MUTED,false),0,12);
        boolean has=false;
        for(JSONObject e:store.entries()){
            if(TrackerStore.created(e).isAfter(end))continue;has=true;
            LinearLayout card=panel();
            card.addView(text(TrackerStore.name(e),18,LIGHT,true));
            card.addView(text(TrackerStore.rhythm(e,selected),13,MUTED,false));
            gap(card,10);
            LinearLayout dayNames=row(),dayButtons=row();
            for(int i=0;i<7;i++){
                LocalDate date=start.plusDays(i);boolean active=TrackerStore.existsOn(e,date)&&!date.isAfter(today);
                boolean done=TrackerStore.marked(e,date),planned=TrackerStore.planned(e,date);
                TextView day=text(TrackerStore.SHORT_DAYS[i]+"\n"+date.getDayOfMonth()+".",12,date.equals(today)?TEAL:MUTED,date.equals(today));day.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams textLp=new LinearLayout.LayoutParams(0,-2,1);
                if(i>0)textLp.leftMargin=dp(3);dayNames.addView(day,textLp);
                Button cell=btn(done?"✓":planned?"○":"–",done?INK:planned?TEAL:MUTED,done?TEAL:BG,done?0:planned?TEAL:BORDER,()->toggle(e,date));
                cell.setTextSize(19);cell.setPadding(0,0,0,0);
                cell.setEnabled(active);if(!active)cell.setAlpha(0.5f);
                cell.setContentDescription(TrackerStore.name(e)+", "+date.format(DATE)+", "+(done?"erfasst":planned?"geplant":"nicht geplant"));
                LinearLayout.LayoutParams cellLp=new LinearLayout.LayoutParams(0,dp(43),1);if(i>0)cellLp.leftMargin=dp(3);dayButtons.addView(cell,cellLp);
            }
            card.addView(dayNames);gap(card,4);card.addView(dayButtons);margin(body,card,0,10);
        }
        if(!has)margin(body,text("Für diese Woche sind keine Einträge vorhanden.",16,MUTED,false),8,0);
        margin(body,text("Tippe auf einen vergangenen oder heutigen Tag, um die Erfassung zu ändern.",13,MUTED,false),12,2);
    }
    private void manageView(){
        section("Deine Einträge");
        if(store.entries().isEmpty()){empty("Noch keine Einträge","Mit einem Eintrag startest du dein Protokoll.");return;}
        for(JSONObject e:store.entries()){
            LinearLayout card=panel();card.addView(text(TrackerStore.name(e),19,LIGHT,true));
            card.addView(text(TrackerStore.rhythm(e,LocalDate.now()),14,TEAL,false));
            LinearLayout actions=row();
            Button edit=btn("Bearbeiten",LIGHT,BG,BORDER,()->editDialog(e));
            Button del=btn("Löschen",0xffffa7a7,BG,BORDER,()->confirmDelete(e));
            LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(44),1);
            LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,dp(44),1);b.leftMargin=dp(7);
            actions.addView(edit,a);actions.addView(del,b);margin(card,actions,10,0);margin(body,card,0,10);
        }
        margin(body,text("Alle Einträge und Häkchen bleiben auf diesem Gerät. Die App hat keinen Internetzugriff. Beim Deinstallieren werden die lokalen Daten gelöscht.",13,MUTED,false),14,4);
    }
    private void empty(String title,String message){
        LinearLayout panel=panel();panel.setPadding(dp(18),dp(26),dp(18),dp(22));
        panel.addView(text("✓",32,TEAL,true));panel.addView(text(title,21,LIGHT,true));
        margin(panel,text(message,16,MUTED,false),5,14);
        panel.addView(btn("Eintrag hinzufügen",INK,TEAL,0,()->editDialog(null)),new LinearLayout.LayoutParams(-1,dp(48)));
        margin(body,panel,8,8);
    }
    private void section(String s){margin(body,text(s,14,MUTED,true),5,9);}
    private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void confirmDelete(JSONObject item){
        new AlertDialog.Builder(this).setTitle("Eintrag löschen?")
            .setMessage("„"+TrackerStore.name(item)+"“ und alle dazugehörigen Häkchen werden dauerhaft aus diesem Gerät entfernt.")
            .setNegativeButton("Abbrechen",null).setPositiveButton("Löschen",(d,w)->{
                try{store.delete(item);show(false);}catch(Exception e){toast("Löschen fehlgeschlagen.");}
            }).show();
    }
    private void editDialog(JSONObject entry){
        ScrollView sv=new ScrollView(this);LinearLayout form=col();form.setPadding(dp(20),dp(8),dp(20),dp(8));sv.addView(form);
        form.addView(text("Name",15,LIGHT,true));
        EditText name=new EditText(this);name.setSingleLine(true);name.setTextSize(18);name.setTextColor(LIGHT);
        name.setHint("Name deines Eintrags");name.setHintTextColor(MUTED);name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        name.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if(entry!=null)name.setText(TrackerStore.name(entry));form.addView(name);
        margin(form,text("Dein Rhythmus",15,LIGHT,true),16,4);
        RadioGroup radio=new RadioGroup(this);radio.setOrientation(RadioGroup.VERTICAL);
        String[] modes={"Täglich","1× pro Woche","Eigene Wochentage"};
        int[] modeIds=new int[3];
        for(int i=0;i<3;i++){RadioButton r=new RadioButton(this);r.setId(View.generateViewId());modeIds[i]=r.getId();
            r.setText(modes[i]);r.setTextColor(LIGHT);r.setTextSize(16);r.setButtonTintList(ColorStateList.valueOf(TEAL));radio.addView(r);}
        form.addView(radio);
        LocalDate today=LocalDate.now();
        boolean[] chosen=entry==null?new boolean[]{true,true,true,true,true,true,true}:TrackerStore.days(entry,today);
        int count=0;for(boolean v:chosen)if(v)count++;
        final int[] mode={count==7?0:count==1?1:2};
        radio.check(modeIds[mode[0]]);
        LinearLayout weekdaySection=col();
        margin(weekdaySection,text("Wochentag auswählen",14,MUTED,false),6,4);
        LinearLayout dayRow=row();Button[] days=new Button[7];
        Runnable restyle=()->{
            weekdaySection.setVisibility(mode[0]==0?View.GONE:View.VISIBLE);
            for(int i=0;i<7;i++)if(days[i]!=null){days[i].setTextColor(chosen[i]?INK:MUTED);days[i].setBackground(box(chosen[i]?TEAL:BG,chosen[i]?0:BORDER,10));}
        };
        for(int i=0;i<7;i++){
            int n=i;Button b=btn(TrackerStore.SHORT_DAYS[i],MUTED,BG,BORDER,()->{
                if(mode[0]==1){Arrays.fill(chosen,false);chosen[n]=true;}
                else chosen[n]=!chosen[n];restyle.run();
            });b.setTextSize(14);b.setPadding(0,0,0,0);days[i]=b;
            b.setContentDescription(TrackerStore.LONG_DAYS[i]);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);
            if(i>0)lp.leftMargin=dp(4);dayRow.addView(b,lp);
        }
        weekdaySection.addView(dayRow);form.addView(weekdaySection);
        radio.setOnCheckedChangeListener((g,id)->{
            int old=mode[0];mode[0]=id==modeIds[0]?0:id==modeIds[1]?1:2;
            if(mode[0]==0)Arrays.fill(chosen,true);
            else if(mode[0]==1){Arrays.fill(chosen,false);chosen[today.getDayOfWeek().getValue()-1]=true;}
            else if(old==0)Arrays.fill(chosen,false);
            restyle.run();
        });
        restyle.run();
        final LocalDate[] start={today};
        if(entry==null){
            margin(form,text("Protokollbeginn",15,LIGHT,true),16,4);
            final Button[] startButton=new Button[1];
            startButton[0]=btn(start[0].format(DATE),LIGHT,BG,BORDER,()->{
                DatePickerDialog picker=new DatePickerDialog(this,(d,y,m,day)->{
                    start[0]=LocalDate.of(y,m+1,day);startButton[0].setText(start[0].format(DATE));
                },start[0].getYear(),start[0].getMonthValue()-1,start[0].getDayOfMonth());
                picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();
            });form.addView(startButton[0],new LinearLayout.LayoutParams(-1,dp(46)));
        }else margin(form,text("Rhythmusänderungen gelten ab heute; frühere Häkchen bleiben erhalten.",13,MUTED,false),10,0);
        margin(form,text("Nur zur Dokumentation. Keine Einnahme- oder Dosierungsempfehlung.",13,MUTED,false),12,4);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(entry==null?"Eintrag hinzufügen":"Eintrag bearbeiten")
            .setView(sv).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=name.getText().toString().trim();if(value.isEmpty()){name.setError("Name bitte eingeben");return;}
            int n=0;for(boolean s:chosen)if(s)n++;
            if(n==0){toast("Wähle mindestens einen Wochentag.");return;}
            try{
                if(entry==null)store.add(value,chosen,start[0]);else store.edit(entry,value,chosen,LocalDate.now());
                dialog.dismiss();show(false);
            }catch(Exception e){toast("Speichern fehlgeschlagen. Bitte erneut versuchen.");}
        }));
        dialog.show();
    }
}
