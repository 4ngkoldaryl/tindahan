package ph.tapat.test;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.util.*;
import android.graphics.*;

public class Run extends Instrumentation {
 Activity a;StringBuilder steps=new StringBuilder();Throwable failure;
 boolean seed;
 public void onCreate(Bundle b){super.onCreate(b);seed=b!=null&&"seed".equals(b.getString("phase"));start();}
 void log(String s){steps.append(s+" | ");android.util.Log.i("TapatQA",s);}
 void test(Runnable f){
  runOnMainSync(()->{try{f.run();}catch(Throwable t){failure=t;}});
  if(failure!=null)throw new AssertionError(failure);waitForIdleSync();
 }
 void collect(View v,List<TextView> into){
  if(v instanceof TextView)into.add((TextView)v);
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),into);}
 }
 ArrayList<TextView> all(){ArrayList<TextView> l=new ArrayList<>();collect(a.getWindow().getDecorView(),l);return l;}
 TextView find(String text,boolean clickable){
  StringBuilder page=new StringBuilder();
  for(TextView v:all()){String s=v.getText().toString();page.append(s+" / ");if(v.isShown()&&(s.equals(text)||text.equals(v.getContentDescription()))&&(!clickable||v.isClickable()))return v;}
  throw new AssertionError("Missing "+text+" on "+page);
 }
 void tap(String s){test(()->{if(!find(s,true).performClick())throw new AssertionError(s);log(s);});}
 void link(String s){test(()->{View v=find(s,false);while(!v.isClickable())v=(View)v.getParent();v.performClick();log(s);});}
 void check(String s){test(()->{find(s,false);log("verified "+s);});}
 void shot(String name){
  SystemClock.sleep(400);waitForIdleSync();
  test(()->{
   View v=a.findViewById(android.R.id.content);Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
   v.draw(new Canvas(b));
   try(java.io.FileOutputStream o=new java.io.FileOutputStream(new java.io.File(a.getExternalFilesDir(null),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,o);}
   catch(Exception e){throw new RuntimeException(e);}finally{b.recycle();}log("shot "+name);
  });
 }
 void contains(String text){test(()->{
  for(TextView v:all())if(v.isShown()&&v.getText().toString().contains(text)){log("verified "+text);return;}
  throw new AssertionError("Expected "+text+" on "+all().stream().map(t->t.getText().toString()).collect(java.util.stream.Collectors.joining(" / ")));
 });}
 static final String RATE="Add to cost (%)", PRICE="Regular price (₱)", QTY="Regular servings in this batch", COST="Total cooking cost (₱)";
 static final String STORE="Nena's Kitchen", OLD="Chicken Adobo", NEW="Pork Menudo";
 EditText entry(String label){
  View v=a.findViewById(find(label,false).getLabelFor());
  if(!(v instanceof EditText)||!v.isShown())throw new AssertionError("Missing input for "+label);
  return (EditText)v;
 }
 void fill(String label,String value){test(()->{
  EditText e=entry(label);
  if(!e.isEnabled())throw new AssertionError("Disabled input: "+label);
  e.setText(value);log("entered "+label);
 });}
 void expect(String label,String value){test(()->{
  String actual=entry(label).getText().toString();
  if(!actual.equals(value))throw new AssertionError(label+" expected "+value+", saw "+actual);
  log(label+" = "+actual);
 });}
 void scrollShot(String target,String title){
  SystemClock.sleep(150);waitForIdleSync();
  test(()->{
   TextView v=find(target,false);
   View root=v;
   while(!(root instanceof ScrollView))root=(View)root.getParent();
   ScrollView scroll=(ScrollView)root;
   Rect area=new Rect();v.getDrawingRect(area);
   scroll.offsetDescendantRectToMyCoords(v,area);
   scroll.scrollTo(0,Math.max(0,area.top-Math.round(8*v.getResources().getDisplayMetrics().density)));
  });
  shot(title);
 }
 void seed12(){
  check("Your store");fill("Store name",STORE);tap("Open my store");tap("Mixed Store");
  tap("Inventory");tap("Add product");fill("Product name","Sardines");
  fill("How many pieces do you have?","10");fill("How much did you pay in total (₱)?","200");
  expect(RATE,"25");contains("Suggested   ₱25");tap("Save product");check("10 pcs   /   ₱25 per piece");
  tap("Today's menu");tap("New dish");fill("Dish name",OLD);fill(QTY,"35");
  tap("Calculate from ingredients");fill("Ingredient or expense = cost (₱)","Chicken = 350\nSeasoning = 65\nGas = 40");
  expect(COST,"455");contains("Suggested   ₱17");fill(PRICE,"35");
  fill("Half serving price (₱)","15");fill("Large serving price (₱)","50");
  tap("Prepare batch");respond("Add batch");contains("35 servings");
  if(!getTargetContext().getSharedPreferences("qa_only",0).edit().putBoolean("tindahan10",true).commit())
   throw new AssertionError("Could not mark test fixture");
 }
 void respond(String choice){
  UiAutomation ui=getUiAutomation();

  long end=SystemClock.uptimeMillis()+22000;
  while(SystemClock.uptimeMillis()<end){
   SystemClock.sleep(350);
   AccessibilityNodeInfo root=ui.getRootInActiveWindow();
   if(root==null)continue;
   for(AccessibilityNodeInfo item:root.findAccessibilityNodeInfosByText(choice)){
    if(!choice.equalsIgnoreCase(String.valueOf(item.getText()))||!"android.widget.Button".contentEquals(item.getClassName()))continue;
    // A ListView row can be touchable without exposing ACTION_CLICK.
    Rect rect=new Rect();item.getBoundsInScreen(rect);
    if(rect.isEmpty())continue;
    long when=SystemClock.uptimeMillis();
    for(int action:new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}){
     MotionEvent e=MotionEvent.obtain(when,SystemClock.uptimeMillis(),action,rect.exactCenterX(),rect.exactCenterY(),0);
     e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
     try{sendPointerSync(e);}finally{e.recycle();}
    }
    SystemClock.sleep(550);waitForIdleSync();log("Confirmed "+choice);return;
   }
  }
  throw new AssertionError("No dialog option for "+choice+"");
 }
 void absent(String label){
  test(()->{
   for(TextView v:all())if(v.isShown()&&label.contentEquals(v.getText()))throw new AssertionError("Unexpected "+label);
   log("absent "+label);
  });
 }
 void picker(String choice,String photo){
  UiAutomation ui=getUiAutomation();tap("Add item");
  long deadline=SystemClock.uptimeMillis()+20000;
  while(SystemClock.uptimeMillis()<deadline){
   SystemClock.sleep(350);AccessibilityNodeInfo root=ui.getRootInActiveWindow();
   if(root==null)continue;
   boolean allVisible=true;
   for(String opt:new String[]{"Grocery product","Dish","Combo meal","Cancel"})
    if(root.findAccessibilityNodeInfosByText(opt).isEmpty())allVisible=false;
   if(!allVisible)continue;
   for(AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(choice)){
    String desc=String.valueOf(node.getContentDescription());
    if(!desc.startsWith(choice+".")&&!choice.equals(String.valueOf(node.getText())))continue;
    Rect bounds=new Rect();node.getBoundsInScreen(bounds);if(bounds.isEmpty())continue;
    if(photo!=null){
     SystemClock.sleep(600);
     Bitmap b=ui.takeScreenshot();
     try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(a.getExternalFilesDir(null),photo+".png"))){
      b.compress(Bitmap.CompressFormat.PNG,100,out);
     }catch(Exception ex){throw new RuntimeException(ex);}finally{b.recycle();}
     log("shot "+photo);
    }
    long when=SystemClock.uptimeMillis();
    for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
     MotionEvent e=MotionEvent.obtain(when,SystemClock.uptimeMillis(),action,bounds.exactCenterX(),bounds.exactCenterY(),0);
     e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
     try{sendPointerSync(e);}finally{e.recycle();}
    }
    SystemClock.sleep(650);waitForIdleSync();log("selected "+choice);return;
   }
  }
  throw new AssertionError("Missing picker choice "+choice);
 }
 void verify13(){
  check(STORE);contains("Mixed Store");check("Today's menu");check("Combo meals");tap("Cashier");
  absent("Add new product");absent("Add item");absent("Clear cart");check("Add Sardines");check("Add "+OLD);
  scrollShot("Product, dish or barcode","Cashier");
  tap("Add Sardines");check("Clear cart");absent("Add new product");tap("Clear cart");respond("Clear");
  tap("Inventory");check("Add item");check("Scan stock");check("Low stock");check("Expiry");check("Drafts");
  absent("Today's menu");absent("Combo meals");absent("Add product");shot("Inventory");
  picker("Cancel","Light");check("Add item");
  picker("Grocery product",null);check("Product name");tap("Back");check("Add item");
  picker("Dish",null);check("Dish name");tap("Back");check("Add item");
  picker("Combo meal",null);check("Combo name");tap("Back");check("Add item");
  tap("Settings");contains("Version 1.3.1");check("Developed by Daryl Forones");
  scrollShot("Developed by Daryl Forones","CreditLight");
  link("Use dark mode");link("Use larger text");contains("Version 1.3.1");check("Developed by Daryl Forones");
  scrollShot("Developed by Daryl Forones","CreditDark");tap("Back");tap("Inventory");
  shot("InventoryDark");picker("Combo meal","Dark");check("Combo name");
  fill("Combo name","Lunch set");fill("Selling price (₱)","55");fill("Sardines  (piece)","1");fill(OLD+"  (servings)","1");
  tap("Save combo");contains("Lunch set");
  tap("Back");tap("Back");tap("Inventory");picker("Dish",null);fill("Dish name","Rice");fill(QTY,"10");fill(COST,"100");
  tap("Save recipe only");check("Rice");tap("Back");tap("Inventory");picker("Grocery product",null);
  fill("Product name","Tea");fill("How many pieces do you have?","10");
  fill("How much did you pay in total (₱)?","80");tap("Save product");check("Open Tea");
  tap("Settings");link("Business type");tap("Carinderia");tap("Inventory");picker("Dish",null);check("Dish name");tap("Back");
  tap("Settings");link("Business type");tap("Sari-Sari Store");tap("Inventory");tap("Add item");check("Product name");tap("Back");
  check("Add item");check("Open Sardines");absent("Open "+OLD);
 }
 public void onStart(){
  Bundle result=new Bundle();byte[] initial=null;
  Context context=getTargetContext();
  android.util.AtomicFile file=new android.util.AtomicFile(new java.io.File(context.getFilesDir(),"store.json"));
  SharedPreferences prefs=context.getSharedPreferences("display",0);
  Map<String,?> original=prefs.getAll();
  try{
   if(seed){
    if(file.getBaseFile().exists())throw new AssertionError("Seed requires an empty test device");
   }else{
    if(!context.getSharedPreferences("qa_only",0).getBoolean("tindahan10",false))throw new AssertionError("Missing 1.2 test fixture");
    initial=file.readFully();
   }
   a=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName("ph.tapat.pos","ph.tapat.pos.Main").setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();
   if(seed)seed12();else verify13();
   result.putString("result","PASS "+steps);
  }catch(Throwable t){result.putString("failure",steps+" "+android.util.Log.getStackTraceString(t));}
  finally{
   if(initial!=null)try{
    java.io.FileOutputStream out=file.startWrite();out.write(initial);file.finishWrite(out);
    if(!Arrays.equals(initial,file.readFully()))throw new java.io.IOException();
    SharedPreferences.Editor restore=prefs.edit().clear();
    for(Map.Entry<String,?> e:original.entrySet()){
     String key=e.getKey();Object value=e.getValue();
     if(value instanceof Integer)restore.putInt(key,(Integer)value);
     else if(value instanceof Long)restore.putLong(key,(Long)value);
     else if(value instanceof Boolean)restore.putBoolean(key,(Boolean)value);
     else if(value instanceof String)restore.putString(key,(String)value);
     else throw new AssertionError("Unexpected test preferences");
    }
    if(!restore.commit())throw new java.io.IOException();
   }catch(Throwable e){result.putString("failure","Could not restore test fixture "+e);}
  }
  finish(result.containsKey("failure")?1:0,result);
 }
}
