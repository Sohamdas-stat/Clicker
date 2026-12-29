package io.github.sohamdasstat.clicker;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Native Android Views in Java. No WebView, network permission, account or server. */
public final class MainActivity extends Activity {
    private static final int INK=0xff17243b, BG=0xfff1f3f6, MUTED=0xff64748b, BLUE=0xff405bd6;
    private static final int IMPORT=101, EXPORT=102;
    private CounterStore store;
    private LinearLayout root, cards;
    private ScrollView scroller;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private int screenWidth;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu",Locale.ENGLISH);
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("h:mm:ss a",Locale.ENGLISH);

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        screenWidth=getResources().getDisplayMetrics().widthPixels;
        try { store=new CounterStore(new File(getFilesDir(),"clicker.properties").toPath()); }
        catch(IOException e) { new AlertDialog.Builder(this).setTitle("Could not open Clicker").setMessage("Your saved file could not be read. It has not been replaced.").setPositiveButton("Close",(d,w)->finish()).setCancelable(false).show(); return; }
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        root.setPadding(dp(16),0,dp(16),0);
        if(Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(false);
        root.setOnApplyWindowInsetsListener((v,insets)-> {
            if(Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets system=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());
                root.setPadding(dp(16)+system.left,system.top,dp(16)+system.right,system.bottom);
            } else root.setPadding(dp(16),insets.getSystemWindowInsetTop(),dp(16),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        buildHeader();
        scroller=new ScrollView(this); scroller.setFillViewport(true);
        cards=column(); cards.setPadding(0,dp(8),0,dp(12)); scroller.addView(cards);
        root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));
        TextView credit=text("Prepared by @SohamDas",12,MUTED,false); credit.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        credit.setPadding(0,dp(12),0,dp(12)); credit.setMinHeight(dp(48)); credit.setContentDescription("Prepared by SohamDas, open GitHub");
        credit.setOnClickListener(v->openGithub()); root.addView(credit,new LinearLayout.LayoutParams(-1,-2));
        render();
    }
    private void buildHeader() {
        LinearLayout header=row(); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0,dp(12),0,dp(12));
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        header.addView(logo,square(34));
        TextView brand=text("Clicker.",28,INK,true);
        SpannableString title=new SpannableString("Clicker.");
        title.setSpan(new ForegroundColorSpan(BLUE),5,7,0);
        android.graphics.drawable.ColorDrawable dot=new android.graphics.drawable.ColorDrawable(BLUE);
        dot.setBounds(0,0,dp(5),dp(5));
        title.setSpan(new android.text.style.ImageSpan(dot,android.text.style.ImageSpan.ALIGN_BASELINE),7,8,0);
        brand.setPadding(dp(5),0,0,0);
        brand.setSingleLine(true);
        brand.setAutoSizeTextTypeUniformWithConfiguration(12,28,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        brand.setText(title); brand.setContentDescription("Clicker");
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(52),1)); brand.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton calendar=icon(R.drawable.ic_calendar,"Calendar",INK); calendar.setOnClickListener(v->showCalendar(YearMonth.now(),LocalDate.now())); header.addView(calendar,square(48));
        Button add=button("+","Add counter",INK,Color.WHITE); add.setTextSize(26); add.setOnClickListener(v->mutate(()->store.create())); header.addView(add,square(48));
        Button options=button("⋮","App options",Color.TRANSPARENT,INK); options.setTextSize(26); options.setOnClickListener(v->appOptions(options)); header.addView(options,square(40));
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
    }
    private void appOptions(View anchor) {
        PopupMenu popup=new PopupMenu(this,anchor); popup.getMenu().add("Import counters"); popup.getMenu().add("Export backup");
        popup.setOnMenuItemClickListener(item->{
            if(item.getTitle().equals("Import counters")) {
                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(intent,IMPORT);
            } else {
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE);
                intent.putExtra(Intent.EXTRA_TITLE,"clicker-backup-"+LocalDate.now()+".properties"); startActivityForResult(intent,EXPORT);
            }
            return true;
        }); popup.show();
    }
    private void render() {
        if(cards==null) return; int scroll=scroller.getScrollY(); cards.removeAllViews();
        List<CounterStore.Counter> values=store.all();
        if(values.isEmpty()) {
            TextView empty=text("No counters yet. Add your first counter.",16,MUTED,false); empty.setPadding(dp(20),dp(32),dp(20),dp(32));
            empty.setBackground(shape(Color.WHITE,0xffd8dfe8,1,14)); cards.addView(empty);
        } else {
            boolean two=getResources().getConfiguration().screenWidthDp>=700;
            for(int index=0;index<values.size();) {
                LinearLayout line=row(); line.setGravity(Gravity.TOP);
                int available=screenWidth-dp(32); int width=two?(available-dp(16))/2:available;
                for(int slot=0;slot<(two?2:1)&&index<values.size();slot++,index++) {
                    View card=counterCard(values.get(index),width);
                    LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);
                    if(two&&slot==0) params.setMarginEnd(dp(16)); line.addView(card,params);
                }
                if(two&&line.getChildCount()==1) line.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(16); cards.addView(line,lp);
            }
        }
        scroller.post(()->scroller.scrollTo(0,scroll));
    }
    private View counterCard(CounterStore.Counter c,int width) {
        int fill=color(c.color), border=darken(fill); int height=Math.max(dp(190),width/2);
        LinearLayout card=row(); card.setPadding(dp(3),dp(3),dp(3),dp(3)); card.setBackground(shape(fill,border,3,16));
        card.setMinimumHeight(height); card.setContentDescription("Counter "+c.name);
        LinearLayout left=column(); left.setGravity(Gravity.CENTER_VERTICAL); left.setPadding(dp(16),dp(16),dp(12),dp(16));
        TextView name=text(c.name,18,Color.WHITE,true); name.setMaxLines(3); name.setEllipsize(TextUtils.TruncateAt.END);
        name.setAutoSizeTextTypeUniformWithConfiguration(13,18,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        left.addView(name,new LinearLayout.LayoutParams(-1,dp(62)));
        TextView count=text(Long.toString(c.value),44,Color.WHITE,true); count.setSingleLine(true);
        count.setAutoSizeTextTypeUniformWithConfiguration(16,44,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        count.setContentDescription(c.name+" value "+c.value); left.addView(count,new LinearLayout.LayoutParams(-1,dp(58)));
        card.addView(left,new LinearLayout.LayoutParams(0,height-dp(6),1));
        View divider=new View(this); divider.setBackgroundColor(0x45ffffff); card.addView(divider,new LinearLayout.LayoutParams(dp(1),height-dp(6)));
        LinearLayout right=column(); card.addView(right,new LinearLayout.LayoutParams(0,height-dp(6),1));
        LinearLayout tools=row(); tools.setGravity(Gravity.END);
        ImageButton history=icon(R.drawable.ic_history,"History of "+c.name,Color.WHITE); history.setOnClickListener(v->showHistory(c.id)); tools.addView(history,square(42));
        Button menu=button("⋮","Options for "+c.name,Color.TRANSPARENT,Color.WHITE); menu.setTextSize(24); menu.setOnClickListener(v->counterOptions(menu,c.id)); tools.addView(menu,square(42));
        right.addView(tools,new LinearLayout.LayoutParams(-1,dp(42)));
        LinearLayout actions=row(); actions.setGravity(Gravity.CENTER); actions.setPadding(dp(6),0,dp(6),dp(4));
        EditText amount=new EditText(this); amount.setText(Long.toString(c.step)); amount.setTextSize(16); amount.setTextColor(Color.WHITE);
        amount.setGravity(Gravity.CENTER); amount.setSingleLine(true); amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        amount.setSelectAllOnFocus(true); amount.setContentDescription("Amount for "+c.name); amount.setPadding(dp(2),0,dp(2),0);
        amount.setBackground(shape(0x33000000,0x80ffffff,1,8));
        Button minus=button("−","Decrease "+c.name,0x1c000000,Color.WHITE), plus=button("+","Increase "+c.name,0x1c000000,Color.WHITE);
        minus.setTextSize(26); plus.setTextSize(26);
        actions.addView(minus,new LinearLayout.LayoutParams(0,dp(52),1));
        if(c.advanced) {
            LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,dp(52),1.25f); ap.setMargins(dp(5),0,dp(5),0); actions.addView(amount,ap);
        } else { Space space=new Space(this); actions.addView(space,new LinearLayout.LayoutParams(dp(10),1)); }
        actions.addView(plus,new LinearLayout.LayoutParams(0,dp(52),1));
        minus.setOnClickListener(v->adjust(c,amount,false)); plus.setOnClickListener(v->adjust(c,amount,true));
        right.addView(actions,new LinearLayout.LayoutParams(-1,0,1));
        Button advanced=button("Advanced  "+(c.advanced?"ON":"OFF"),"Advanced mode for "+c.name,c.advanced?0x33000000:0x11000000,Color.WHITE);
        advanced.setTextSize(12); advanced.setSelected(c.advanced); advanced.setOnClickListener(v->mutate(()->{
            long step=c.step; if(c.advanced&&!amount.getText().toString().isEmpty()) step=parseAmount(amount);
            store.options(c.id,!c.advanced,step);
        })); right.addView(advanced,new LinearLayout.LayoutParams(-1,Math.max(dp(48),height/3)));
        return card;
    }
    private long parseAmount(EditText field) {
        try { long value=Long.parseLong(field.getText().toString().trim()); if(value<1) throw new NumberFormatException(); return value; }
        catch(NumberFormatException e) { throw new IllegalArgumentException("Enter a positive whole number."); }
    }
    private void adjust(CounterStore.Counter c,EditText input,boolean increase) {
        mutate(()->{
            long amount=c.advanced?parseAmount(input):1;
            if(c.advanced&&amount!=c.step) store.options(c.id,true,amount);
            store.adjust(c.id,increase?amount:-amount);
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        });
    }
    private void counterOptions(View anchor,long id) {
        PopupMenu menu=new PopupMenu(this,anchor); for(String label:new String[]{"Rename counter","Change color","Delete counter"}) menu.getMenu().add(label);
        menu.setOnMenuItemClickListener(item->{
            switch(item.getTitle().toString()) {
                case "Rename counter": rename(id); break;
                case "Change color": chooseColor(id); break;
                case "Delete counter":
                    new AlertDialog.Builder(this).setTitle("Delete counter?").setMessage(store.get(id).name)
                        .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->mutate(()->store.delete(id))).show(); break;
            } return true;
        }); menu.show();
    }
    private void rename(long id) {
        EditText input=new EditText(this); input.setSingleLine(true); input.setText(store.get(id).name); input.selectAll();
        input.setContentDescription("New counter name"); input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(60)});
        LinearLayout box=column(); box.setPadding(dp(24),dp(8),dp(24),0); box.addView(input);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Rename counter").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(mutate(()->store.rename(id,input.getText().toString()))) dialog.dismiss();
        })); dialog.show();
    }
    private void chooseColor(long id) {
        LinearLayout box=column(); box.setPadding(dp(16),dp(8),dp(16),dp(16));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Change color").setView(box).setNegativeButton("Cancel",null).create();
        String selected=store.get(id).color;
        LinearLayout line=row();
        for(int i=0;i<CounterStore.COLORS.length;i++) {
            if(i%3==0) {line=row();box.addView(line,new LinearLayout.LayoutParams(-1,-2));}
            String key=CounterStore.COLORS[i];
            Button choice=button(key.equals(selected)?"✓":"",key+" color",color(key),Color.WHITE);
            choice.setTextSize(22);
            choice.setOnClickListener(v->{if(mutate(()->store.color(id,key))) dialog.dismiss();});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);
            lp.setMargins(dp(5),dp(5),dp(5),dp(5));
            line.addView(choice,lp);
        } dialog.show();
    }
    private void showHistory(long id) {
        CounterStore.Counter c=store.get(id); LinearLayout content=column(); content.setPadding(dp(20),dp(8),dp(20),dp(16));
        TreeMap<LocalDate,ArrayList<CounterStore.Change>> days=new TreeMap<>();
        for(LocalDate day:c.daily.keySet()) days.put(day,new ArrayList<>());
        for(CounterStore.Change change:c.changes) days.computeIfAbsent(change.at.toLocalDate(),k->new ArrayList<>()).add(change);
        if(days.isEmpty()) content.addView(text("No changes yet.",15,MUTED,false));
        for(Map.Entry<LocalDate,ArrayList<CounterStore.Change>> entry:days.descendingMap().entrySet()) {
            TextView heading=text(entry.getKey().format(DATE),14,MUTED,true); heading.setPadding(0,dp(16),0,dp(8)); content.addView(heading);
            long sum=0; ArrayList<CounterStore.Change> changes=entry.getValue();
            for(int i=changes.size()-1;i>=0;i--) { CounterStore.Change change=changes.get(i);sum+=change.delta;content.addView(tableRow(change.at.format(TIME),signed(change.delta),change.delta)); }
            CounterStore.Daily daily=c.daily.get(entry.getKey());
            if(daily!=null&&daily.edits>changes.size()) content.addView(tableRow("Earlier daily total",signed(daily.net-sum),daily.net-sum));
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(c.name+" · History").setView(scroll).setPositiveButton("Close",null).create();
        dialog.show();limitDialog(dialog,520);
    }
    private void showCalendar(YearMonth initial,LocalDate selected) {
        LinearLayout content=column(); content.setPadding(dp(16),dp(4),dp(16),dp(12));
        ScrollView scroll=new ScrollView(this);scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Calendar").setView(scroll).setPositiveButton("Close",null).create();
        renderCalendar(content,initial,selected);dialog.show();limitDialog(dialog,440);
    }
    private void renderCalendar(LinearLayout content,YearMonth month,LocalDate selected) {
        content.removeAllViews();LinearLayout nav=row();nav.setGravity(Gravity.CENTER_VERTICAL);
        Button prev=button("‹","Previous month",Color.TRANSPARENT,INK), next=button("›","Next month",Color.TRANSPARENT,INK);
        prev.setOnClickListener(v->renderCalendar(content,month.minusMonths(1),selected));next.setOnClickListener(v->renderCalendar(content,month.plusMonths(1),selected));
        nav.addView(prev,square(48));TextView title=text(month.format(DateTimeFormatter.ofPattern("MMMM uuuu",Locale.ENGLISH)),16,INK,true);title.setGravity(Gravity.CENTER);
        nav.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));nav.addView(next,square(48));content.addView(nav);
        LinearLayout labels=row();for(String label:new String[]{"M","T","W","T","F","S","S"}) {TextView t=text(label,12,MUTED,false);t.setGravity(Gravity.CENTER);labels.addView(t,new LinearLayout.LayoutParams(0,dp(32),1));}content.addView(labels);
        int offset=month.atDay(1).getDayOfWeek().getValue()-1, total=offset+month.lengthOfMonth();
        List<CounterStore.Counter> values=store.all();
        for(int week=0;week<(total+6)/7;week++) {
            LinearLayout line=row();
            for(int weekday=0;weekday<7;weekday++) {
                int number=week*7+weekday-offset+1;
                if(number<1||number>month.lengthOfMonth()) {line.addView(new Space(this),new LinearLayout.LayoutParams(0,dp(44),1));continue;}
                LocalDate day=month.atDay(number);boolean marked=false;for(CounterStore.Counter c:values) if(c.daily.containsKey(day)) marked=true;
                Button b=button(Integer.toString(number)+(marked?"·":""),day.toString(),day.equals(selected)?INK:0xfff1f3f6,day.equals(selected)?Color.WHITE:INK);
                b.setTextSize(12);b.setOnClickListener(v->renderCalendar(content,month,day));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);lp.setMargins(dp(1),dp(1),dp(1),dp(1));line.addView(b,lp);
            }content.addView(line);
        }
        TextView date=text(selected.format(DATE),15,INK,true);date.setPadding(0,dp(18),0,dp(10));content.addView(date);
        if(selected.isBefore(store.trackingStart())||selected.isAfter(LocalDate.now())) content.addView(text("No record.",15,MUTED,false));
        else if(values.isEmpty()) content.addView(text("No counters yet.",15,MUTED,false));
        else {
            content.addView(tableRow("Counter","Net change",0));
            for(CounterStore.Counter c:values) {CounterStore.Daily day=c.daily.get(selected);long net=day==null?0:day.net;content.addView(tableRow(c.name,signed(net),net));}
        }
    }
    private LinearLayout tableRow(String name,String value,long delta) {
        LinearLayout row=row();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(10),0,dp(10));
        TextView left=text(name,14,INK,false);row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        TextView right=text(value,15,delta>0?0xff116144:delta<0?0xffae2d4b:MUTED,true);right.setGravity(Gravity.END);row.addView(right);
        return row;
    }
    @Override protected void onActivityResult(int request,int result,Intent intent) {
        super.onActivityResult(request,result,intent);if(result!=RESULT_OK||intent==null||intent.getData()==null)return;
        Uri uri=intent.getData();
        if(request==IMPORT) new AlertDialog.Builder(this).setTitle("Import counters?").setMessage("Imported counters will be added alongside your current counters.").setNegativeButton("Cancel",null).setPositiveButton("Import",(d,w)->transfer(uri,true)).show();
        else if(request==EXPORT)transfer(uri,false);
    }
    private void transfer(Uri uri,boolean importing) {
        Toast.makeText(this,importing?"Importing…":"Saving backup…",Toast.LENGTH_SHORT).show();
        io.execute(()->{
            try {
                String message;
                if(importing) {
                    try(InputStream input=getContentResolver().openInputStream(uri)) {
                        if(input==null) throw new IOException();
                        ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
                        while((n=input.read(buffer))!=-1) {bytes.write(buffer,0,n);if(bytes.size()>10*1024*1024)throw new IOException("Backup is larger than 10 MB.");}
                        int count=store.importFrom(new ByteArrayInputStream(bytes.toByteArray()));message="Imported "+count+" counters.";
                    }
                } else try(OutputStream output=getContentResolver().openOutputStream(uri,"wt")) {if(output==null)throw new IOException();store.exportTo(output);message="Backup saved.";}
                String done=message;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){render();Toast.makeText(this,done,Toast.LENGTH_LONG).show();}});
            } catch(Exception e) {runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())error(e);});}
        });
    }
    private interface Action { void run() throws Exception; }
    private boolean mutate(Action action) {
        try {action.run();render();return true;}catch(Exception e){error(e);return false;}
    }
    private void error(Exception e) {
        String message=e instanceof ArithmeticException?"This change would exceed the counter's number limit.":e instanceof IOException?"Could not save or read the file. "+(e.getMessage()==null?"Please try again.":e.getMessage()):e.getMessage();
        new AlertDialog.Builder(this).setTitle("Unable to complete action").setMessage(message).setPositiveButton("OK",null).show();
    }
    private void openGithub() {try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Sohamdas-stat")));}catch(ActivityNotFoundException e){Toast.makeText(this,"No browser is available.",Toast.LENGTH_SHORT).show();}}
    private void limitDialog(AlertDialog dialog,int maxDp) {Window window=dialog.getWindow();if(window!=null)window.setLayout(Math.min(screenWidth-dp(32),dp(maxDp)),-2);}
    private int dp(float value) {return Math.round(value*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private LinearLayout.LayoutParams square(int size){return new LinearLayout.LayoutParams(dp(size),dp(size));}
    private TextView text(String value,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button button(String label,String description,int background,int foreground){
        Button b=new Button(this);b.setText(label);b.setTextColor(foreground);b.setTextSize(14);b.setAllCaps(false);b.setContentDescription(description);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(4),0,dp(4),0);
        b.setBackground(shape(background,background==Color.TRANSPARENT?Color.TRANSPARENT:0x45ffffff,1,9));return b;
    }
    private ImageButton icon(int resource,String description,int tint){ImageButton b=new ImageButton(this);b.setImageResource(resource);b.setImageTintList(android.content.res.ColorStateList.valueOf(tint));b.setContentDescription(description);b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setBackground(shape(Color.TRANSPARENT,Color.TRANSPARENT,0,8));return b;}
    private GradientDrawable shape(int fill,int border,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(stroke>0)d.setStroke(dp(stroke),border);return d;}
    private int color(String name){
        switch(name){
            case "teal":return 0xff007971;
            case "green":return 0xff227346;
            case "ocean":return 0xff076489;
            case "blue":return 0xff3459c9;
            case "indigo":return 0xff4338a4;
            case "purple":return 0xff783fa9;
            case "plum":return 0xff973972;
            case "rose":return 0xffbc3255;
            case "brick":return 0xffad4034;
            case "amber":return 0xff995508;
            case "slate":return 0xff485e76;
            case "navy":return 0xff1e3558;
            default:return 0xff3459c9;
        }
    }
    private int darken(int c){return Color.rgb((int)(Color.red(c)*.65),(int)(Color.green(c)*.65),(int)(Color.blue(c)*.65));}
    private String signed(long value){return value>0?"+"+value:Long.toString(value);}
    @Override protected void onDestroy(){io.shutdown();super.onDestroy();}
}
