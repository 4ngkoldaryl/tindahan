package ph.tapat.pos;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.widget.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.text.*;
import android.util.AtomicFile;
import android.bluetooth.*;
import android.net.Uri;
import org.json.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.io.*;
import java.math.*;
import static ph.tapat.pos.Book.*;

public class Main extends Activity {
 Book book; LinearLayout root,body,bottom;ScrollView scroll;SharedPreferences prefs;
 int bg,fg,surface,muted,green,soft,stroke,red,hero=0xff234d41,cream=0xffffdc99,white=Color.WHITE;
 int tab;boolean large;boolean dark;boolean busy;String current="";int screenId;String preBarcode="";boolean preRetail;
 interface Act{void run()throws Exception;}
 ArrayList<Line> cart=new ArrayList<>();
 static final String[] titles={"Home","Cashier","Inventory","History"};
 static final int[] icons={R.drawable.ic_home,R.drawable.ic_cart,R.drawable.ic_box,R.drawable.ic_clock};
 LocalDate chosen=LocalDate.now();int period=0,kind=0;String query="";int stockMode=0;
 String nice(LocalDate d){return d.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy",Locale.US));}
 String from(){return (period==2?chosen.withDayOfMonth(1):period==1?chosen.minusDays(6):chosen).toString();}
 String until(){return (period==2?chosen.withDayOfMonth(chosen.lengthOfMonth()):chosen).toString();}
 String shop(){return book.db.optString("shop","Tindahan");}
 void theme(){
  large=prefs.getBoolean("large",false);dark=prefs.getBoolean("dark",false);bg=dark?0xff182321:0xfff6f3eb;fg=dark?0xfff4f1e8:0xff1c302a;
  surface=dark?0xff223330:0xfffffdf8;muted=dark?0xffcad9d2:0xff43554e;
  green=dark?0xffade1c9:0xff195646;soft=dark?0xff304b42:0xffdceae1;stroke=dark?0xff536b63:0xffc3cfc6;red=dark?0xffffb6a8:0xffa6362d;
  root.setBackgroundColor(bg);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(surface);
  getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=27?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  prefs=getSharedPreferences("display",0);root=new LinearLayout(this);root.setOrientation(1);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  setContentView(root);theme();
  try{
   AtomicFile file=new AtomicFile(new File(getFilesDir(),"store.json"));String initial=null;
   try{initial=new String(file.readFully(),"UTF-8");}catch(FileNotFoundException e){if(file.getBaseFile().exists())throw e;}
   book=new Book(initial,s->{FileOutputStream out=file.startWrite();try{out.write(s.getBytes("UTF-8"));file.finishWrite(out);}catch(Exception e){file.failWrite(out);throw e;}});
   if(book.db.has("shop"))open("Home");else welcome();
  }catch(Exception e){pad(root,24,48);txt(root,"Could not open store data. Keep this installation and your backup.",19,fg,true);}
 }
 void run(Act a){try{if(!busy&&!isFinishing())a.run();}catch(Exception e){error(e);}}
 void error(Exception e){toast(e instanceof IllegalArgumentException&&e.getMessage()!=null?e.getMessage():e instanceof java.time.DateTimeException?"Use a valid date.":"Could not complete that action. Check your details and storage.");}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 void pad(View v,int h,int w){v.setPadding(dp(h),dp(w),dp(h),dp(w));}
 void gap(LinearLayout b,int n){boolean h=b.getOrientation()==0;b.addView(new Space(this),h?dp(n):1,h?1:dp(n));}
 void grow(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 LinearLayout box(LinearLayout p,boolean horizontal){
  LinearLayout b=new LinearLayout(this);b.setOrientation(horizontal?0:1);if(horizontal)b.setGravity(Gravity.CENTER_VERTICAL);
  if(p!=null)p.addView(b,-1,-2);return b;
 }
 GradientDrawable shape(int color,int border,int radius){
  GradientDrawable s=new GradientDrawable();s.setColor(color);s.setCornerRadius(dp(radius));if(border!=0)s.setStroke(dp(1),border);return s;
 }
 TextView txt(LinearLayout b,String text,int size,int color,boolean bold){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size+(large&&size>=15&&size<=22?2:0));v.setTextColor(color);v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));v.setLineSpacing(dp(1),1);b.addView(v,-1,-2);return v;
 }
 void small(LinearLayout b,String s){txt(b,s,16,muted,false);}
 void title(String t){txt(body,t,27,fg,true);gap(body,13);}
 void section(String s){gap(body,18);txt(body,s,19,fg,true);gap(body,8);}
 void line(LinearLayout b){View v=new View(this);v.setBackgroundColor(stroke);b.addView(v,-1,dp(1));}
 void pair(LinearLayout b,String a,String z,boolean bold){
  LinearLayout row=box(b,true);pad(row,0,7);grow(txt(row,a,bold?18:16,fg,bold));gap(row,6);
  TextView t=txt(row,z,bold?19:16,bold?green:fg,true);t.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));t.setMaxWidth(dp(172));t.setGravity(Gravity.END);
 }
 void icon(TextView v,int res,int color,boolean top){
  Drawable d=getDrawable(res).mutate();d.setTint(color);int size=dp(top?27:23);d.setBounds(0,0,size,size);
  v.setCompoundDrawables(top?null:d,top?d:null,null,null);v.setCompoundDrawablePadding(dp(top?5:7));
 }
 void clickable(View v,int fill,int edge,int radius,Act a){
  v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x332e9d7c),shape(fill,edge,radius),null));
  v.setFocusable(true);v.setOnClickListener(w->{if(w.isAttachedToWindow())run(a);});
 }
 TextView btn(LinearLayout b,String label,int style,Act a){
  int color=style==1?white:style==3?red:green;
  TextView v=txt(b,label,style==1?18:16,color,true);
  v.setGravity(Gravity.CENTER);v.setMinHeight(dp(style==1?56:50));pad(v,10,10);
  clickable(v,style==1?0xff215c4c:style==2?soft:surface,style==0||style==3?stroke:0,11,a);v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   public void onInitializeAccessibilityNodeInfo(View view,android.view.accessibility.AccessibilityNodeInfo n){super.onInitializeAccessibilityNodeInfo(view,n);n.setClassName(Button.class.getName());}
  });return v;
 }
 TextView action(String label,Act a){gap(body,12);return btn(body,label,1,a);}
 TextView alt(String label,Act a){gap(body,9);return btn(body,label,0,a);}
 void duo(LinearLayout parent,String a,Act f,String b,Act g){
  LinearLayout r=box(parent,true);grow(btn(r,a,2,f));gap(r,8);grow(btn(r,b,2,g));
 }
 LinearLayout card(LinearLayout p){LinearLayout c=box(p,false);c.setBackground(shape(surface,stroke,12));pad(c,15,12);return c;}
 void link(LinearLayout parent,String a,String d,Act f){
  LinearLayout r=box(parent,true);pad(r,2,12);r.setMinimumHeight(dp(58));LinearLayout l=box(r,false);grow(l);
  txt(l,a,17,fg,true);if(!d.isEmpty())small(l,d);
  TextView arrow=txt(r,"",14,green,false);arrow.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));icon(arrow,R.drawable.ic_arrow,muted,false);arrow.setImportantForAccessibility(2);
  clickable(r,0,0,6,f);line(parent);
 }
 EditText field(LinearLayout b,String label,String val,int type){
  gap(b,11);TextView lab=txt(b,label,15,fg,true);gap(b,5);EditText e=new EditText(this);
  e.setId(View.generateViewId());lab.setLabelFor(e.getId());e.setInputType(type==0?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES:type==1?8194:type==2?2:129);
  e.setSingleLine();e.setTextSize(large?20:18);e.setTextColor(fg);e.setHintTextColor(muted);e.setBackground(shape(surface,stroke,9));e.setText(val);e.setMinHeight(dp(52));pad(e,12,9);
  e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(type==0?64:65)});e.setOnFocusChangeListener((v,on)->v.setBackground(shape(surface,on?green:stroke,9)));
  b.addView(e,-1,-2);return e;
 }
 String str(EditText e){return e.getText().toString().trim();}
 long value(EditText e,int d){return str(e).isEmpty()?0:parse(str(e),d);}
 void watch(EditText e,Runnable a){e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence c,int i,int b,int a){}public void onTextChanged(CharSequence c,int i,int a,int b){}public void afterTextChanged(Editable s){a.run();}});}
 AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT);}
 void confirm(String title,String msg,String yes,Act f){dialog().setTitle(title).setMessage(msg).setNegativeButton("Cancel",null).setPositiveButton(yes,(d,w)->run(f)).show();}
 void pick(String title,String[] options,java.util.function.IntConsumer f){dialog().setTitle(title).setItems(options,(d,i)->run(()->f.accept(i))).setNegativeButton("Cancel",null).show();}
 void hide(){View v=getCurrentFocus();if(v!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);}
 void frame(boolean nav,boolean nested){
  stopLookup();activeLookup=null;hide();root.removeAllViews();
  if(current.equals("Backup")||current.equals("Hold")||current.equals("Orders")||current.equals("Credit")||current.equals("Customer")||current.equals("Checkout"))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
  if(!current.equals("Cashier")){refreshList=null;refreshTiles=null;removed=null;cashQuery="";}
  if(!current.equals("Setup")){
   LinearLayout bar=box(root,true);pad(bar,12,3);
   if(nested){
    TextView up=btn(bar,"Back",2,this::back);icon(up,R.drawable.ic_back,green,false);up.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));gap(bar,10);
   }else{
    ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.shop);bar.addView(logo,dp(33),dp(33));gap(bar,10);
   }
   TextView n=txt(bar,shop(),18,fg,true);n.setSingleLine();n.setEllipsize(TextUtils.TruncateAt.END);grow(n);
   if(!nested){
    gap(bar,8);btn(bar,"Settings",2,()->open("Settings")).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
   }
   line(root);
  }
  scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  body=box(null,false);pad(body,17,16);scroll.addView(body,-1,-2);
  bottom=box(root,false);
  if(nav){
   line(root);LinearLayout r=box(root,true);r.setBackgroundColor(surface);pad(r,5,5);
   for(int i=0;i<4;i++){int j=i;boolean selected=i==tab;
    TextView v=txt(r,titles[i],14,selected?(dark?fg:white):muted,true);
    v.setGravity(Gravity.CENTER);v.setMinHeight(dp(68));v.setSelected(selected);
    v.setSingleLine();v.setHorizontallyScrolling(false);
    v.setAutoSizeTextTypeUniformWithConfiguration(12,large?16:15,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
    v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
     public void onInitializeAccessibilityNodeInfo(View view,android.view.accessibility.AccessibilityNodeInfo n){super.onInitializeAccessibilityNodeInfo(view,n);n.setClassName(Button.class.getName());}
    });
    icon(v,icons[i],v.getCurrentTextColor(),true);v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,i==2?1.19f:1f));clickable(v,selected?(dark?0xff356153:0xff24594b):surface,0,12,()->{if(tab!=j){if(j==2){query="";stockMode=0;}if(j==3){chosen=LocalDate.now();period=kind=0;}open(titles[j]);}});
   }
  }
 }
 void welcome(){
  current="Setup";frame(false,false);gap(body,34);
  ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.shop);body.addView(logo,dp(78),dp(78));gap(body,22);
  txt(body,"Your store",32,fg,true);gap(body,7);small(body,"This name appears in the app, on receipts and in reports.");gap(body,14);
  EditText n=field(body,"Store name","",0);n.setHint("e.g. Nena’s Store");action("Open my store",()->{book.setup(str(n));open("Business");});
  gap(body,17);small(body,"Sales work offline. Optional online barcode names can be turned off in Settings.");
 }
 @Override public void onBackPressed(){if(book==null||current.equals("Setup")||current.equals("Home"))moveTaskToBack(true);else run(this::back);}
 void back()throws Exception{
  if(addingFromInventory){open("Inventory");return;}
  switch(current){
   case "Waste":case "Forecast":open(extraOrigin);break;
   case "Drafts":open("Inventory");break;
   case "Item":case "Batches":if(fromDrafts)open("Drafts");else open(dish(book.item(screenId))?"Dish":"Restock",screenId);break;
   case "Hold":case "Orders":open("Cashier");break;
   case "Dish":case "Combos":open("Menu");break;
   case "Combo":open("Combos");break;
   case "Menu":open(titles[tab]);break;
   case "Checkout":case "Quantity":open("Cashier");break;
   case "Product":if(screenId>=0)open("Restock",screenId);else open(titles[tab]);break;
   case "Price":if(tab==1)open("Cashier");else open("Settings");break;
   case "Restock":open("Inventory");break;
   case "Customer":open("Credit");break;
   case "Receipt":open(titles[tab]);break;
   case "Backup":case "Rename":open("Settings");break;
   default:open("Home");
  }
 }
 void open(String page)throws Exception{open(page,-1);}
 boolean fromDrafts;
 String extraOrigin="Inventory";
 void open(String page,int id)throws Exception{
  if(page.equals("Waste")||page.equals("Forecast"))extraOrigin=current.equals("Restock")?"Inventory":current;
  if(!current.equals("Batches"))fromDrafts=current.equals("Drafts");
  addingFromInventory=current.equals("Inventory")&&id<0&&(page.equals("Dish")||page.equals("Combo"));
  current=page;screenId=id;int main=Arrays.asList(titles).indexOf(page);
  if(main>=0)tab=main;frame(main>=0,main<0);
  switch(page){
   case "Batches":batches(id);break;case "Drafts":drafts();break;case "Item":itemPage(id);break;
   case "Business":business();break;case "Menu":menu();break;case "Dish":dishPage(id);break;
   case "Combo":comboPage(id);break;case "Combos":combos();break;
   case "Hold":holdForm();break;case "Orders":orders();break;case "Close":closing();break;
   case "Waste":wastePage(id);break;case "Forecast":forecast();break;
   case "Home":home();break;case "Cashier":cashier();break;case "Inventory":inventory();break;case "History":history();break;
   case "Product":product(id);break;case "Restock":restock(id);break;case "Price":price();break;
   case "Checkout":checkout();break;case "Receipt":receipt(id);break;
   case "Credit":credit();break;case "Customer":customer(id);break;
   case "Expense":expense();break;case "Settings":settings();break;
   case "Backup":backup();break;case "Rename":rename();break;
  }
 }
 void home(){
  small(body,nice(LocalDate.now())+"   ·   "+modes[book.mode()]);gap(body,9);
  Report r=book.report(today(),today());LinearLayout heroBox=box(body,false);pad(heroBox,19,17);heroBox.setBackground(shape(hero,0,16));
  txt(heroBox,"Today's sales",17,0xffe0f1eb,true);gap(heroBox,3);TextView sale=txt(heroBox,cash(r.sales),36,white,true);sale.setAutoSizeTextTypeUniformWithConfiguration(20,36,1,2);sale.setSingleLine();sale.setMinHeight(dp(51));
  gap(heroBox,5);txt(heroBox,"Estimated profit   "+cash(r.profit()),17,cream,true);
  gap(body,12);TextView sell=btn(body,"Start a sale",1,()->open("Cashier"));icon(sell,R.drawable.ic_cart,white,false);
  if(!book.db.has("mode"))link(body,"Choose business type","Sari-Sari Store, Carinderia or Mixed Store",()->open("Business"));
  if(book.kitchen()){gap(body,9);duo(body,"Today's menu",()->open("Menu"),"Combo meals",()->open("Combos"));}
  if(book.holds().length()>0)link(body,"Open orders",""+book.holds().length()+" saved",()->open("Orders"));
  link(body,"Close day","Sales, cash count and remaining stock",()->open("Close"));
  if(!book.hasItems()&&!book.kitchen()){
   section("Set up your shelves");small(body,"Add your first product by name or barcode. You can sell by piece, pack, weight or volume.");
   alt("Add first product",()->open("Product"));
  }
  section("Today's overview");LinearLayout c=card(body);
  pair(c,"Sales completed",""+r.count,false);pair(c,"Paid on sales",cash(r.sales-r.credit),false);pair(c,"Sold on credit",cash(r.credit),false);pair(c,"Debt collected",cash(r.collections),false);
  pair(c,"Expenses",cash(r.expenses),false);
  link(body,"Customer credit",cash(book.totalDebt())+" outstanding",()->open("Credit"));
  int low=0,near=0,dead=0;
  for(int i=0;i<book.products().length();i++){if(!active(book.item(i))||combo(book.item(i))||dish(book.item(i))&&!book.kitchen())continue;if(book.stock(i)<=book.item(i).optLong("low"))low++;if(book.amount(i,1)>0)dead++;if(book.amount(i,2)>0)near++;}
  if(stockMode==0)alt("Drafts",()->open("Drafts"));link(body,"Smart restock","Plan the next 3 days",()->open("Forecast"));
  link(body,"Shopping list",low+" low or out of stock",()->{stockMode=1;query="";open("Inventory");});
  link(body,"Expiry check",near+" expiring soon  ·  "+dead+" expired",()->{stockMode=2;query="";open("Inventory");});
  link(body,"Record an expense","Store costs other than purchases",()->open("Expense"));
  small(body,"Profit uses the cost of items sold and expenses. Credit sales count toward sales.");
 }
 String scanPurpose="";EditText barcode;ImageView photoView;String photo="";TextView saleTotal;
 void scan(String purpose){
  scanPurpose=purpose;
  if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.CAMERA},70);
  else startActivityForResult(new Intent(this,Scan.class).putExtra("repeat",purpose.equals("sale")),71);
 }
 public void onRequestPermissionsResult(int request,String[] p,int[] granted){
  super.onRequestPermissionsResult(request,p,granted);
  if(granted.length==0||granted[0]!=0){toast("Permission declined. You can still use manual entry.");return;}
  if(request==70)scan(scanPurpose);if(request==76)run(()->print(screenId));
 }
 void add(Line l)throws Exception{
  ArrayList<Line> next=new ArrayList<>(cart);appendItem(next,l);book.verify(next);cart=next;removed=null;cashQuery="";
 }
 void scanned(String code,boolean retail)throws Exception{
  if(scanPurpose.equals("code")){if(activeLookup!=null){barcode.setText(code);activeLookup.fromScan(retail);}return;}
  int id=book.find(code);
  if(id>=0&&!active(book.item(id))){toast("Restore this product in Inventory → Drafts first.");return;}
  if(id<0){
   preBarcode=code;preRetail=retail;open("Product");return;
  }
  if(scanPurpose.equals("price")){showPrice(id);return;}
  if(scanPurpose.equals("stock")){query="";stockMode=0;tab=2;open("Restock",id);return;}
  selectItem(id);
 }
 void selectItem(int i)throws Exception{
  JSONObject it=book.item(i);
  if(dish(it)){chooseDish(i);return;}
  if(scale(it)==1&&it.optLong("pack")==0){add(new Line(i,1,it.getLong("price")));open("Cashier");}
  else quantityPage(i);
 }
 void quantityPage(int i){
  current="Quantity";screenId=i;frame(false,true);
  JSONObject it=book.item(i);title(it.optString("name"));long price=it.optLong("price"),pack=it.optLong("pack");
  small(body,cash(price)+" per "+units[it.optInt("unit")]+"   ·   "+quantity(it,book.stock(i))+" available");
  boolean bulk=scale(it)>1;boolean kg=it.optInt("unit")==1;
  boolean[] second={false};String one=bulk?(kg?"Grams":"Milliliters"):"Pieces",two=bulk?"By amount":"Packs of "+pack;
  gap(body,14);LinearLayout mode=box(body,true);
  TextView a=btn(mode,one,1,()->{});grow(a);gap(mode,8);TextView b=btn(mode,two,2,()->{});grow(b);
  EditText n=field(body,one,bulk?"":"1",1);TextView label=(TextView)body.getChildAt(body.indexOfChild(n)-2);
  gap(body,16);TextView summary=txt(body,"",22,green,true);
  java.util.function.Supplier<Line> resolve=()->{
   long qty,amt;
   if(second[0]&&bulk){amt=value(n,2);qty=byAmount(it,amt);}
   else{long v=value(n,0);qty=second[0]?Math.multiplyExact(v,pack):v;amt=second[0]?rounded(it.optLong("packPrice"),v,1):rounded(price,qty,scale(it));}
   return bulk?new Line(i,qty,amt):new Line(i,qty,amt,second[0]?pack:1,second[0]?it.optLong("packPrice"):price);
  };
  Runnable calc=()->{try{Line l=resolve.get();summary.setText(quantity(it,l.units)+"   ·   "+cash(l.price));}catch(Exception e){summary.setText("Check the amount");}};
  java.util.function.IntConsumer set=k->{
   second[0]=k==1;label.setText(k==0?one:bulk?"Amount in pesos":"Number of packs");
   n.setText(bulk?"":"1");a.setTextColor(k==0?white:green);b.setTextColor(k==1?white:green);
   a.setBackground(shape(k==0?hero:soft,0,10));b.setBackground(shape(k==1?hero:soft,0,10));calc.run();
  };
  a.setOnClickListener(v->set.accept(0));b.setOnClickListener(v->set.accept(1));watch(n,calc);set.accept(0);
  if(bulk)small(body,"Check the measured quantity. By amount uses the nearest "+(kg?"gram.":"milliliter."));
  else small(body,"Pack price "+cash(it.optLong("packPrice")));
  action("Add to cart",()->{add(resolve.get());open("Cashier");});
 }
 void showPrice(int i){JSONObject it=book.item(i);String s=cash(it.optLong("price"))+" per "+units[it.optInt("unit")]+(it.optLong("pack")>0?"\n"+cash(it.optLong("packPrice"))+" per pack of "+it.optLong("pack"):"")+"\n"+quantity(it,book.stock(i))+" available";
  dialog().setTitle(it.optString("name")).setMessage(s).setPositiveButton("Close",null).show();}
 void price(){title("Check a price");btn(body,"Scan barcode",1,()->scan("price"));browse(2);}
 boolean match(int id,String q){
  JSONObject it=book.item(id);
  return it.optString("name").toLowerCase(Locale.ROOT).contains(q.trim().toLowerCase(Locale.ROOT))||it.optString("code").contains(q.trim());
 }
 void thumb(LinearLayout row,JSONObject it){
  String p=it.optString("image");if(p.isEmpty())return;
  try{byte[] raw=android.util.Base64.decode(p,0);Bitmap bmp=BitmapFactory.decodeByteArray(raw,0,raw.length);if(bmp!=null){ImageView v=new ImageView(this);v.setImageBitmap(bmp);row.addView(v,dp(46),dp(46));gap(row,10);}}catch(Exception ignored){}
 }
 Runnable refreshList;
 void browse(int mode){
  EditText search=field(body,book.kitchen()?"Product, dish or barcode":"Product name or barcode",mode==1?query:mode==0?cashQuery:"",0);
  search.setHint(book.kitchen()?"Search by name or barcode":"Search products");LinearLayout list=box(body,false);int[] limit={12,12,12};Runnable[] display={null};
  display[0]=()->{
   String q=str(search);if(mode==1)query=q;if(mode==0)cashQuery=q;list.removeAllViews();int found=0;
   ArrayList<Integer> ids=new ArrayList<>();
   long[] free=mode==0?book.available(cart):null;
   for(int i=0;i<book.products().length();i++){
    JSONObject it=book.item(i);
    if(active(it)&&match(i,q)&&(mode==0?book.listed(i):!combo(it)&&(book.kitchen()||!dish(it))))ids.add(i);
   }
   if(mode==0)ids.sort((x,y)->Boolean.compare(book.item(y).optBoolean("favorite"),book.item(x).optBoolean("favorite")));
   for(int g=0;g<3;g++){
    int group=g,shown=0;String category=new String[]{"Dishes","Groceries","Combo meals"}[g];
    for(int i:ids){
     JSONObject it=book.item(i);if((dish(it)?0:combo(it)?2:1)!=group)continue;
     long have=free==null?book.stock(i):free[i],low=it.optLong("low"),soon=book.amount(i,2),old=book.amount(i,1);
     if(mode==1&&(stockMode==1&&have>low||stockMode==2&&old+soon==0))continue;
     if(shown==0&&book.kitchen()){gap(list,17);txt(list,category,20,green,true);gap(list,6);line(list);}
     if(++shown>limit[group]){btn(list,"More "+category.toLowerCase(Locale.US),2,()->{limit[group]+=12;display[0].run();});break;}
     found++;
     boolean sold=mode==0&&(have==0||dish(it)&&have==1&&it.optLong("half")==0);
    LinearLayout row=box(list,true);pad(row,1,12);row.setMinimumHeight(dp(68));thumb(row,it);
    LinearLayout left=box(row,false);grow(left);txt(left,(it.optBoolean("favorite")?"★  ":"")+it.optString("name"),18,fg,true);
    String unit=combo(it)?"combo":units[it.optInt("unit")];
    if(mode==1&&stockMode==1)txt(left,(dish(it)?"Prepare ":"Buy ")+quantity(it,Math.max(1,it.optLong("target")-have)),16,green,true);
    txt(left,(have==0?"Out of stock":quantity(it,have)+(have<=low?"  ·  Low":""))+"   /   "+cash(it.optLong("price"))+" per "+unit,15,have<=low?red:muted,false);
    if(mode==1&&soon+old>0)txt(left,(soon>0?quantity(it,soon)+" due within 7 days  ":"")+(old>0?quantity(it,old)+" expired":""),15,red,false);
    if(sold){txt(row,"Sold out",15,red,true).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));line(list);continue;}
    TextView button=btn(row,mode==0?"Add":mode==1?"Open":"Price",2,()->{});button.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
    Act choose=()->{if(mode==0)selectItem(i);else if(mode==1)open(dish(it)?"Dish":"Restock",i);else showPrice(i);};
    clickable(row,0,0,6,choose);button.setOnClickListener(v->run(choose));button.setContentDescription(button.getText()+" "+it.optString("name"));line(list);
   }
   }
   if(found==0){gap(list,14);small(list,!book.hasItems()?"Your inventory is empty.":mode==1&&stockMode==1?"No low-stock items here.":mode==1&&stockMode==2?"No expiry alerts here.":"No products found.");}
  };
  if(mode==0)refreshList=display[0];
  watch(search,()->{Arrays.fill(limit,12);display[0].run();});display[0].run();
 }
 Line removed;
 int removedIndex;
 String cashQuery="";
 Runnable refreshTiles;
 TextView checkoutButton;
 void keepCartPosition()throws Exception{
  int y=scroll.getScrollY();open("Cashier");
  ScrollView currentScroll=scroll;
  currentScroll.post(()->{if(currentScroll==scroll)scroll.scrollTo(0,y);});
 }
 void cashier(){
  title("Cashier");LinearLayout r=box(body,true);
  TextView scan=btn(r,"Scan",1,()->scan("sale"));icon(scan,R.drawable.ic_scan,white,false);grow(scan);gap(r,9);
  grow(btn(r,"Check price",2,()->open("Price")));
  orderButtons();pad(bottom,14,6);
  if(removed!=null){
   LinearLayout note=box(bottom,true);
   TextView noteLabel=txt(note,book.item(removed.id).optString("name")+" removed",15,fg,true);
   noteLabel.setMaxLines(2);noteLabel.setEllipsize(TextUtils.TruncateAt.END);grow(noteLabel);gap(note,6);
   TextView undo=btn(note,"Undo",2,()->{cart=book.undoRemoval(cart,removedIndex,removed);removed=null;keepCartPosition();});
   undo.setMinWidth(dp(82));undo.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));gap(bottom,5);
  }
  if(!cart.isEmpty()){
   section("Your cart");LinearLayout c=card(body);
   checkoutButton=btn(bottom,"Checkout    "+cash(book.total(cart)),1,()->open("Checkout"));
   for(int i=0;i<cart.size();i++){
    if(i>0){gap(c,13);line(c);gap(c,13);}
    cartRow(c,i);
   }
  }
  LinearLayout quick=box(body,false);
  refreshTiles=()->{quick.removeAllViews();quickSell(quick);};
  refreshTiles.run();
  browse(0);
  if(!cart.isEmpty()&&book.activeHold<0)alt("Clear cart",()->confirm("Clear cart?","No stock has been deducted.","Clear",()->{cart.clear();removed=null;open("Cashier");}));
 }
 void cartRow(LinearLayout c,int idx){
  Line l=cart.get(idx);JSONObject it=book.item(l.id);String name=it.optString("name");
  boolean measured=scale(it)>1;
  String step=dish(it)?(l.step==1?"half serving":l.step==2?"regular serving":"large serving"):combo(it)?"combo":measured?quantity(it,l.step):l.step==1?"piece":"pack of "+l.step;
  txt(c,name,18,fg,true);
  gap(c,3);txt(c,cash(l.stepPrice)+" per "+step,16,muted,false);
  gap(c,8);LinearLayout controls=box(c,true);
  TextView less=btn(controls,"−",0,()->{});
  TextView count=txt(controls,"",21,fg,true);count.setGravity(Gravity.CENTER);count.setMinWidth(dp(43));
  count.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));count.setMaxWidth(dp(128));
  TextView more=btn(controls,"+",2,()->{});
  for(TextView key:new TextView[]{less,more}){
   key.setTextSize(27);pad(key,1,2);key.setLayoutParams(new LinearLayout.LayoutParams(dp(54),dp(52)));
  }
  gap(controls,6);TextView amount=txt(controls,"",19,green,true);grow(amount);amount.setGravity(Gravity.END);
  amount.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  TextView info=txt(c,"",15,muted,false);
  Runnable refresh=()->{
   Line a=cart.get(idx);long n=a.units/a.step;
   String quantity=quantity(it,a.units);
   count.setText(" "+n+" ");count.setTextSize(n>6_000_000?15:21);count.setContentDescription(quantity);
   less.setContentDescription("Decrease "+name);more.setContentDescription("Increase "+name);
   amount.setText(cash(a.price));
   boolean constrained=large||getResources().getConfiguration().fontScale>1.15f||getResources().getConfiguration().screenWidthDp<350||amount.getText().length()>7||n>99;
   amount.setVisibility(constrained?8:0);
   info.setVisibility(measured||a.step!=1||constrained?0:8);
   info.setText(quantity+(constrained?"   ·   "+cash(a.price):""));
   checkoutButton.setText("Checkout    "+cash(book.total(cart)));
  };
  refresh.run();
  for(int dir:new int[]{-1,1}){
   TextView key=dir==1?more:less;
   key.setOnClickListener(v->run(()->{
    if(!v.isAttachedToWindow())return;
    Line old=cart.get(idx);
    ArrayList<Line> next=book.changed(cart,idx,dir);
    boolean deleted=next.size()<cart.size(),hadUndo=removed!=null;
    cart=next;removed=deleted?old:null;removedIndex=idx;
    if(deleted||hadUndo)keepCartPosition();else{refresh.run();refreshTiles.run();refreshList.run();}
   }));
  }
 }

 // Only the new form opened from Add item goes straight back to Inventory.
 boolean addingFromInventory;
 Dialog itemPicker;
 void sizeItemPicker(){
  if(itemPicker==null)return;
  int width=getResources().getDisplayMetrics().widthPixels;
  itemPicker.getWindow().setLayout(Math.min(dp(440),width-dp(32)),ViewGroup.LayoutParams.WRAP_CONTENT);
 }
 @Override public void onConfigurationChanged(Configuration configuration){
  super.onConfigurationChanged(configuration);sizeItemPicker();
 }
 void addItem(){
  if(itemPicker!=null)return;
  hide();
  if(!book.kitchen()){run(()->open("Product"));return;}
  Dialog picker=new Dialog(this,dark?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
  picker.setTitle("Add item");
  picker.setCanceledOnTouchOutside(true);
  ScrollView pane=new ScrollView(this);
  LinearLayout content=box(null,false);pad(content,16,16);
  pane.addView(content,-1,-2);
  TextView heading=txt(content,"Add item",23,fg,true);
  if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
  gap(content,12);
  itemChoice(content,picker,"Grocery product","Sell by piece, weight or volume",R.drawable.ic_grocery,"Product");
  itemChoice(content,picker,"Dish","Save a recipe or prepare servings",R.drawable.ic_dish,"Dish");
  itemChoice(content,picker,"Combo meal","Sell two or more items together",R.drawable.ic_meal,"Combo");
  gap(content,4);btn(content,"Cancel",2,picker::dismiss);
  picker.setContentView(pane);
  Window w=picker.getWindow();
  w.setBackgroundDrawable(shape(bg,stroke,18));w.setDimAmount(0.5f);
  w.getDecorView().setClipToOutline(true);
  picker.setOnDismissListener(d->{if(itemPicker==picker)itemPicker=null;});
  itemPicker=picker;sizeItemPicker();picker.show();
 }
 void itemChoice(LinearLayout parent,Dialog picker,String name,String hint,int graphic,String page){
  LinearLayout row=box(parent,true);pad(row,12,13);row.setMinimumHeight(dp(76));
  ImageView symbol=new ImageView(this);symbol.setImageResource(graphic);symbol.setColorFilter(green);
  symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  row.addView(symbol,dp(29),dp(29));gap(row,12);
  LinearLayout words=box(row,false);grow(words);
  txt(words,name,18,fg,true);gap(words,3);txt(words,hint,15,muted,false);
  gap(row,4);ImageView arrow=new ImageView(this);arrow.setImageResource(R.drawable.ic_arrow);arrow.setColorFilter(green);
  arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(arrow,dp(21),dp(21));
  clickable(row,surface,stroke,12,()->{
   if(!picker.isShowing())return;
   picker.dismiss();open(page);
  });
  row.setContentDescription(name+". "+hint);
  row.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   public void onInitializeAccessibilityNodeInfo(View view,android.view.accessibility.AccessibilityNodeInfo node){
    super.onInitializeAccessibilityNodeInfo(view,node);node.setClassName(Button.class.getName());
   }
  });
  gap(parent,10);
 }
 void inventory(){
  title(stockMode==1?"Shopping list":stockMode==2?"Expiry check":"Inventory");
  if(stockMode==0){
   LinearLayout actions=box(body,true);
   TextView add=btn(actions,"Add item",1,this::addItem);grow(add);gap(actions,8);
   TextView scan=btn(actions,"Scan stock",2,()->scan("stock"));grow(scan);scan.setMinHeight(dp(56));
   if(getResources().getConfiguration().screenWidthDp>=350&&!large&&getResources().getConfiguration().fontScale<=1.05f){
    icon(add,R.drawable.ic_plus,white,false);icon(scan,R.drawable.ic_scan,green,false);
   }
  }
  else btn(body,"All products",2,()->{stockMode=0;query="";open("Inventory");});
  gap(body,8);duo(body,"Low stock",()->{query="";stockMode=1;open("Inventory");},"Expiry",()->{query="";stockMode=2;open("Inventory");});if(stockMode==0)alt("Drafts",()->open("Drafts"));link(body,"Smart restock","Suggested quantities and days left",()->open("Forecast"));browse(1);
 }
 void chooseDay(LocalDate start,java.util.function.Consumer<LocalDate> f){
  new DatePickerDialog(this,(p,y,m,d)->f.accept(LocalDate.of(y,m+1,d)),start.getYear(),start.getMonthValue()-1,start.getDayOfMonth()).show();
 }
 String[] expiry(){
  String[] date={""};gap(body,10);TextView ex=btn(body,"Set expiry date (optional)",0,()->{});
  ex.setOnClickListener(v->chooseDay(LocalDate.now().plusMonths(1),d->{date[0]=d.toString();ex.setText("Expires "+nice(d));}));
  ex.setOnLongClickListener(v->{date[0]="";ex.setText("Set expiry date (optional)");return true;});return date;
 }
 // Only a scanned or explicitly submitted GTIN is looked up. Screen and text guards
 // prevent a late network reply from overwriting a new scan or a manual edit.
 boolean online(){return prefs.getBoolean("lookup",false);}
 String lookupLabel(){return !prefs.contains("lookup")?"Choose online or offline when you first look up a new barcode.":online()?"Online names on · Check each new match against the package.":"Online names off · Manual entry is available.";}
 interface Search {String name(String code)throws IOException;}
 Search search=Catalog::lookup;
 final java.util.concurrent.ExecutorService lookups=java.util.concurrent.Executors.newSingleThreadExecutor();
 java.util.concurrent.Future<?> lastLookup;
 int generation;
 Lookup activeLookup;
 void stopLookup(){
  generation++;if(lastLookup!=null)lastLookup.cancel(true);lastLookup=null;
 }
 final class Lookup{
  final EditText name,code;
  final int existing;
  final TextView status,apply,notice,verify;TextView review;final LinearLayout choice;
  String suggestion="",automatic="";boolean filling=false,accepted=false;
  Lookup(EditText n,EditText c,int id,LinearLayout host,TextView note){
   notice=note;name=n;code=c;existing=id;
   status=txt(host,"",15,muted,false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   status.setVisibility(8);
   choice=box(host,false);choice.setVisibility(8);
   gap(choice,8);duo(choice,"Use online names",()->decide(true),"Stay offline",()->decide(false));
   apply=btn(host,"Use found name",2,()->{if(!suggestion.isEmpty())use(suggestion);});apply.setVisibility(8);
   review=btn(host,"Name matches package",1,()->{
    if(automatic.isEmpty()||!str(name).equals(automatic))return;
    accepted=true;review.setVisibility(8);message("Name checked against the package.",green);
   });review.setVisibility(8);
   verify=btn(host,"Check with GS1 Philippines",0,()->{
    String number=str(code);if(!Catalog.valid(number))return;
    confirm("Check the barcode","Copy "+number+" and open GS1 Philippines in your browser? Paste the code into Enter GTIN and tap Verify. Return here to check the name.","Copy and open",()->{
     ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Product barcode",number));
     startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://id.gs1ph.org/")));
    });
   });verify.setVisibility(8);
   watch(n,()->{
    if(!filling&&!automatic.isEmpty()){
     accepted=false;
     if(str(name).equals(automatic)){review.setVisibility(0);message("Check the name, size and flavor before saving.",fg);}
     else{review.setVisibility(8);message("Using your own name. Check the package before saving.",muted);}
    }
   });
   watch(code,()->{
    stopLookup();choice.setVisibility(8);review.setVisibility(8);verify.setVisibility(8);accepted=false;suggestion="";apply.setVisibility(8);status.setVisibility(8);
    boolean clear=!automatic.isEmpty()&&str(name).equals(automatic);automatic="";if(clear)name.setText("");
   });
  }
  void decide(boolean enable){
   prefs.edit().putBoolean("lookup",enable).apply();choice.setVisibility(8);notice.setText(lookupLabel());load();
  }
  void message(String s,int color){status.setText(s);status.setTextColor(color);status.setVisibility(0);}
  void use(String s){
   filling=true;name.setText(s);filling=false;automatic=s;
   accepted=false;apply.setVisibility(8);review.setVisibility(0);
   message("Does the name, size and flavor match? Correct the name above if needed.\nOpen Food Facts contributors · ODbL 1.0",fg);
  }
  void fromScan(boolean retail){
   if(retail||book.find(str(code))>=0)load();
   else message("Code entered offline. Type the name, or tap Find product name if this is a public retail barcode.",muted);
  }
  void load(){
   stopLookup();final int request=generation;String key=str(code);
   suggestion="";apply.setVisibility(8);
   int found=book.find(key);
   if(found>=0){
    if(!active(book.item(found))){message("This barcode is reserved in Inventory → Drafts.",red);return;}
    if(found==existing)message("Already saved on this phone.",green);
    else{String title=book.item(found).optString("name");
     message("Already in inventory: "+title+". Open the product to add stock.",red);
     confirm("Already in inventory",title+" has this barcode. Open it to receive stock? Unsaved edits will be discarded.","Open product",()->{tab=2;open("Restock",found);});}
    return;
   }
   if(!Catalog.valid(key)){message("Enter a valid retail barcode, or type the product name yourself.",muted);return;}
   if(!prefs.contains("lookup")){
    message("Find names online? Open Food Facts will receive new barcodes and connection details. Prices and sales stay here. Change this in Settings.",fg);
    choice.setVisibility(0);
    choice.post(()->{if(choice.isShown()&&activeLookup==this)choice.requestRectangleOnScreen(new android.graphics.Rect(0,0,choice.getWidth(),choice.getHeight()),true);});return;
   }
   if(!online()){message("Online names are off. Enter the name or turn lookup on in Settings.",muted);return;}
   verify.setVisibility(0);message("Looking up the product name…",green);
   lastLookup=lookups.submit(()->{
    String response="",error="";
    try{response=search.name(key);}
    catch(Catalog.RateLimited e){error="Lookup is busy. Try again later or type the name.";}
    catch(Exception e){error="Could not connect. Type the name or try again.";}
    final String result=response,problem=error;
    runOnUiThread(()->{
     if(request!=generation||isDestroyed()||isFinishing()||activeLookup!=this||!key.equals(str(code)))return;
     if(!problem.isEmpty()){message(problem,muted);return;}
     if(result.isEmpty()){message("No match found. Type the name once to save it on this phone.",muted);return;}
     if(str(name).isEmpty()||str(name).equals(automatic))use(result);
     else{
      suggestion=result;message("Found "+result+"\nOpen Food Facts contributors · ODbL 1.0",green);
      apply.setVisibility(0);
     }
    });
   });
  }
 }
 TextView labelFor(EditText e){
  LinearLayout p=(LinearLayout)e.getParent();return (TextView)p.getChildAt(p.indexOfChild(e)-2);
 }
 String unitName(int unit){return unit==0?"piece":unit==1?"kg":"liter";}
 String measure(int unit,long qty){
  if(unit==0)return qty+(qty==1?" piece":" pieces");
  return qty<1000?qty+(unit==1?" g":" mL"):decimal(qty,3)+(unit==1?" kg":" L");
 }
 // Keep the same controls and rounding choices on the grocery and recipe forms.
 final class RateControls {
  final EditText markup;
  final TextView round;
  long step;
  RateControls(LinearLayout parent,int percent,long cents){
   markup=field(parent,"Add to cost (%)",String.valueOf(percent),2);
   markup.setSelectAllOnFocus(true);
   step=cents;
   gap(parent,8);round=btn(parent,roundTitle(),0,()->{});
  }
  String roundTitle(){return "Round up to "+cash(step)+"   ▾";}
  int percent(){return Pricing.parseMarkup(str(markup));}
  void bind(Runnable refresh){
   watch(markup,refresh);
   round.setOnClickListener(v->run(()->pick("Round suggested price up to",new String[]{"₱0.01","₱0.50","₱1"},n->{
    step=new long[]{1,50,100}[n];round.setText(roundTitle());refresh.run();
   })));
  }
 }
 final class PriceGuide {
  final EditText qty,size,paid,delivery,price;
  final int[] unit;
  final int productId;
  final boolean fresh,receiving;
  final TextView head,advice,projection,auto;
  final RateControls rates;
  boolean manual,writing;
  PriceGuide(int[] unit,JSONObject existing,EditText count,EditText size,EditText cost){
   this.unit=unit;productId=screenId;fresh=existing==null;receiving=!fresh&&count!=null;
   qty=count;this.size=size;paid=cost;
   if(cost!=null){
    delivery=field(body,"Extra cost for this stock (₱, optional)","",1);delivery.setHint("Delivery or other fees");
    small(body,"Include each cost once. Leave blank if already counted.");
   }else delivery=null;
   section("Selling price");
   LinearLayout c=box(body,false);pad(c,14,13);c.setBackground(shape(soft,0,14));
   head=txt(c,"",16,fg,true);gap(c,5);
   advice=txt(c,"",23,green,true);
   gap(c,7);rates=new RateControls(c,prefs.getInt("markup",25),prefs.getLong("step",100));
   manual=!fresh;
   price=field(body,"",fresh?"":decimal(existing.optLong("price"),2),1);
   price.setHint("Type a price or use the suggestion");
   gap(body,7);auto=btn(body,"Use suggested price",2,()->{manual=false;refresh();});
   gap(body,9);projection=txt(body,"",16,green,true);projection.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   rates.bind(this::refresh);
   for(EditText e:new EditText[]{qty,size,paid,delivery})if(e!=null)watch(e,this::refresh);
   watch(price,()->{if(!writing){manual=true;refresh();}});
   refresh();
  }
  int scale(){return unit[0]==0?1:1000;}
  long count(){if(qty==null)return 0;return Math.multiplyExact(value(qty,unit[0]==0?0:3),size==null?1:value(size,0));}
  long fee(){return delivery==null?0:value(delivery,2);}
  long totalCost(){return paid==null?0:Math.addExact(value(paid,2),fee());}
  Pricing get(){
   long q=count(),cost=totalCost();int m=rates.percent();
   require(q<=1000000000L,"Check your stock quantity.");
   if(qty!=null){
    if(q==0){require(cost==0,"Enter how much stock you bought.");return null;}
    require(!str(paid).isEmpty(),"Enter the total paid for all of this stock.");
   }
   return fresh?Pricing.quote(cost,q,scale(),m,rates.step):Pricing.onHand(book.item(productId),q,cost,m,rates.step);
  }
  void fill(String s){if(!s.equals(str(price))){writing=true;price.setText(s);writing=false;}}
  void refresh(){
   JSONObject it=fresh?null:book.item(productId);String u=unitName(unit[0]);labelFor(price).setText("Your selling price per "+u+" (₱)");
   head.setText("Cost and suggested price");advice.setTextSize(17);projection.setTextColor(green);
   auto.setVisibility(8);projection.setVisibility(8);
   try{
    Pricing quote=get();
    if(quote==null||quote.cost==0){
     advice.setText(quote==null?"Enter stock and cost to see a suggestion.":"Free stock. Choose your own selling price.");
     if(!manual)fill(fresh?"":decimal(it.optLong("price"),2));return;
    }
    head.setText("Break-even   "+cash(quote.minimum)+" / "+u);
    advice.setText("Suggested   "+cash(quote.suggested));advice.setTextSize(23);
    require(quote.suggested<=9999999999L,"Suggested price is too high. Check quantity and costs.");
    if(!manual)fill(decimal(quote.suggested,2));
    if(manual)auto.setVisibility(0);
    long chosen;
    try{chosen=money(str(price));if(chosen==0)throw new IllegalArgumentException();}
    catch(Exception bad){projection.setVisibility(0);projection.setText("Enter a positive selling price.");return;}
    long profit=quote.profit(chosen);
    String summary=(receiving?"After restock, ":"For ")+measure(unit[0],quote.qty)+" at "+cash(quote.cost)+" total cost";
    if(chosen<quote.minimum){projection.setTextColor(red);summary+="\nBelow cost. Estimated loss "+cash(Math.max(0,-profit))+".";}
    else{summary+="\nRecover cost after selling "+measure(unit[0],quote.recover(chosen))+".\nEstimated gross profit   "+cash(profit);}
    projection.setVisibility(0);projection.setText(summary);
   }catch(Exception e){if(!manual)fill(fresh?"":decimal(it.optLong("price"),2));advice.setText(e instanceof IllegalArgumentException?e.getMessage():"Check your entries.");}
  }
  void approve(long pack,long packPrice,Act save)throws Exception{
   Pricing q=get();long chosen=money(str(price));require(chosen>0,"Set a selling price above zero.");
   Act go=()->{int m=rates.percent();save.run();prefs.edit().putInt("markup",m).putLong("step",rates.step).apply();};
   boolean lowPack=pack>1&&q!=null&&packPrice>0&&BigDecimal.valueOf(packPrice).multiply(BigDecimal.valueOf(q.qty)).compareTo(BigDecimal.valueOf(q.cost).multiply(BigDecimal.valueOf(pack)))<0;
   if(q!=null&&(chosen<q.minimum||lowPack)){
    confirm("Selling below cost",lowPack?"The pack price is below the cost of its contents. Save anyway?":"The price will not cover the stock cost. Save anyway?","Save anyway",go);
   }else go.run();
  }
 }
 void activeLookupScroll(EditText name){
  if(activeLookup!=null&&activeLookup.name==name)scroll.smoothScrollTo(0,Math.max(0,name.getTop()-dp(52)));
 }
 void product(int id){
  boolean fresh=id<0;JSONObject it=fresh?new JSONObject():book.item(id);
  title(fresh?"Add product":"Edit product");int[] unit={it.optInt("unit")};int digits=unit[0]==0?0:3;
  TextView scan=btn(body,"Scan barcode",1,()->scan("code"));icon(scan,R.drawable.ic_scan,white,false);
  gap(body,6);TextView notice=txt(body,lookupLabel(),15,muted,false);
  barcode=field(body,"Barcode (optional)",fresh?preBarcode:it.optString("code"),0);
  barcode.setHint("Scan or type the number");barcode.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  gap(body,7);btn(body,"Find product name",2,()->activeLookup.load());
  EditText n=field(body,"Product name",it.optString("name"),0);n.setHint("Type a name or scan above");
  n.setFilters(new InputFilter[]{new InputFilter.LengthFilter(55)});
  n.setSingleLine(false);n.setMaxLines(3);n.setHorizontallyScrolling(false);n.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
  gap(body,4);activeLookup=new Lookup(n,barcode,id,body,notice);
  String[] labels={"Piece","Kilogram (kg)","Liter (L)"};
  section("Stock");TextView u=btn(body,"Unit   ·   "+labels[unit[0]],2,()->{});
  EditText count=fresh?field(body,"How many pieces do you have?","",1):null;
  if(count!=null)count.setHint("e.g. 48");
  EditText cost=fresh?field(body,"How much did you pay in total (₱)?","",1):null;
  if(cost!=null)cost.setHint("e.g. 576 for all 48 pieces");
  PriceGuide guide=new PriceGuide(unit,fresh?null:it,count,null,cost);
  String[] ex=fresh?expiry():new String[]{""};
  gap(body,16);line(body);gap(body,13);
  TextView options=btn(body,"More options   ▾",0,()->{});
  LinearLayout extra=box(body,false);extra.setVisibility(8);
  options.setOnClickListener(v->{boolean show=extra.getVisibility()!=0;extra.setVisibility(show?0:8);options.setText(show?"Hide options   ▴":"More options   ▾");});
  photo=it.optString("image");photoView=new ImageView(this);extra.addView(photoView,-1,dp(96));displayPhoto();
  gap(extra,10);btn(extra,"Choose product photo",0,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),75));
  EditText cat=field(extra,"Category (optional)",it.optString("category"),0);
  EditText low=field(extra,"Low-stock level",fresh?"2":decimal(it.optLong("low"),digits),1);
  EditText target=field(extra,"Restock target",fresh?"10":decimal(it.optLong("target"),digits),1);
  LinearLayout packs=box(extra,false);gap(packs,14);
  small(packs,"Optional pack sales. Set both fields or leave both at zero.");
  EditText size=field(packs,"Pieces per pack",""+it.optLong("pack"),2);
  EditText packPrice=field(packs,"Selling price per pack (₱)",decimal(it.optLong("packPrice"),2),1);
  packs.setVisibility(unit[0]==0?0:8);
  if(fresh)u.setOnClickListener(v->pick("How do you sell it?",labels,i->{
   if(unit[0]==i)return;
   unit[0]=i;u.setText("Unit   ·   "+labels[i]);packs.setVisibility(i==0?0:8);
   labelFor(count).setText(new String[]{"How many pieces do you have?","How many kilograms do you have?","How many liters do you have?"}[i]);
   count.setHint(i==0?"e.g. 48":i==1?"0.5 for 500 g":"0.5 for 500 mL");
   cost.setHint(i==0?"e.g. 576 for all 48 pieces":"Total paid for all "+(i==1?"kilograms":"liters"));
   if(!str(count).isEmpty())toast("Unit changed. Enter the new quantity.");
   count.setText("");guide.manual=false;guide.refresh();
  }));else u.setEnabled(false);
  action("Save product",()->{
   if(!activeLookup.accepted&&!activeLookup.automatic.isEmpty()&&str(n).equals(activeLookup.automatic)){
    hide();activeLookup.review.setVisibility(0);
    activeLookup.review.post(()->activeLookupScroll(n));
    toast("Compare the name and size with the package first.");return;
   }
   require(fresh||cart.isEmpty(),"Finish or clear your cart before editing a product.");
   long pack=unit[0]==0?value(size,0):0,rate=unit[0]==0?value(packPrice,2):0;
   require(book.find(str(barcode))<0||book.find(str(barcode))==id,"This barcode is already in inventory. Open it to add stock.");
   guide.approve(pack,rate,()->{
    int d=unit[0]==0?0:3;
    book.product(id,str(n),str(barcode),unit[0],money(str(guide.price)),value(low,d),value(target,d),pack,rate,guide.count(),guide.totalCost(),ex[0],photo,guide.fee(),str(cat));
    query="";stockMode=0;open(tab==1?"Cashier":"Inventory");toast("Product saved");
   });
  });
  if(!preBarcode.isEmpty()){preBarcode="";activeLookup.fromScan(preRetail);}
 }

 void displayPhoto(){
  photoView.setVisibility(photo.isEmpty()?8:0);if(!photo.isEmpty()){byte[] raw=android.util.Base64.decode(photo,0);photoView.setImageBitmap(BitmapFactory.decodeByteArray(raw,0,raw.length));}
 }
 void manageButtons(int id){
  alt("Manage batches",()->open("Batches",id));
  alt("Draft or delete "+(dish(book.item(id))?"dish":"product"),()->open("Item",id));
 }
 void drafts(){
  title("Drafts");small(body,"Restore an item to use it again. Draft batches are excluded from stock and costs.");
  int n=0;
  for(int i=0;i<book.products().length();i++){
   int id=i;JSONObject it=book.item(i);
   if(it.optBoolean("deleted")||combo(it)||dish(it)&&!book.kitchen())continue;
   int count=0;JSONArray lots=book.lots(i);
   for(int j=0;j<lots.length();j++)if("draft".equals(lots.optJSONObject(j).optString("state")))count++;
   boolean paused=it.optBoolean("draft");
   if(!paused&&count==0)continue;
   n++;link(body,label(it),(dish(it)?"Dish":"Grocery")+(paused?" · Item in drafts":"")+(count>0?" · Draft batches: "+count:""),()->open(paused?"Item":"Batches",id));
  }
  if(n==0)section("No drafts here yet");
 }
 void itemPage(int id){
  JSONObject it=book.item(id);boolean paused=it.optBoolean("draft");String type=dish(it)?"dish":"product";
  title(label(it));pair(body,"Unexpired stock",quantity(it,book.amount(id,0)),true);
  small(body,"Moving this "+type+" to drafts hides it and related combos from Cashier. Stock, expiry dates and costs stay on file.");
  if(paused)action("Restore "+type,()->confirm("Restore "+label(it)+"?","This returns it to Inventory. Check today's menu and expiry dates before selling.","Restore",()->guard(()->{
   book.changeItem(id,"",cart);stockMode=0;query="";open("Inventory");toast("Item restored");
  })));
  else action("Move to draft",()->confirm("Move "+label(it)+" to drafts?","Restore it later in Inventory → Drafts.","Move to draft",()->guard(()->{
   book.changeItem(id,"draft",cart);quickFilter="";stockMode=0;query="";open("Inventory");toast("Moved to drafts");
  })));
  section("Delete "+type);
  small(body,"Only for mistaken entries with no used stock. This removes the whole "+type+", all batches and their costs. A record stays in History.");
  gap(body,10);btn(body,"Delete "+type,3,()->confirm("Delete "+label(it)+"?","All batches including drafts will be removed. You cannot undo this.","Delete",()->guard(()->{
   book.changeItem(id,"deleted",cart);quickFilter="";stockMode=0;query="";open("Inventory");toast("Item deleted");
  })));
 }
 void batchAction(int id,int j,String next){
  JSONObject it=book.item(id),lot=book.lots(id).optJSONObject(j);
  boolean restore=next.isEmpty(),draft="draft".equals(next),wasDraft="draft".equals(lot.optString("state"));
  String yes=restore?"Restore":draft?"Move to draft":"Delete";
  long n=lot.optLong("qty"),now=book.stock(id),after=now+(Book.expired(lot)?0:restore?n:wasDraft?0:-n);
  String msg=label(it)+"\n"+quantity(it,n)+"   ·   "+cash(lot.optLong("cost"))+"\n\nAvailable now   "+quantity(it,now)+"\nAfter this change   "+quantity(it,after)+"\n\n"+
   (restore?"The original cost and expiry date return.":draft?"Stock and cost are excluded until you restore this batch.":wasDraft?"This draft cannot be restored after deletion.":"The batch and cost will be removed. You cannot undo this.")+
   "\nSelling prices stay the same.";
  confirm(yes+" batch #"+(j+1)+"?",msg,yes,()->guard(()->{
   book.changeBatch(id,j,next,cart);open("Batches",id);toast(restore?"Batch restored":draft?"Batch moved to drafts":"Batch deleted");
  }));
 }
 void batches(int id){
  JSONObject it=book.item(id);title("Manage batches");txt(body,label(it),21,fg,true);
  pair(body,"Available",quantity(it,book.stock(id)),true);
  small(body,"Choose the batch entered by mistake. Batches used in sales or waste are protected.");
  JSONArray lots=book.lots(id);int[] events=book.batchEvents(id);int n=0;
  for(int k=lots.length()-1;k>=0;k--){
   int j=k;JSONObject lot=lots.optJSONObject(j);
   if("deleted".equals(lot.optString("state")))continue;
   n++;boolean draft="draft".equals(lot.optString("state")),expired=Book.expired(lot);
   JSONObject e=events[j]<0?null:book.entry(events[j]);
   gap(body,12);LinearLayout b=card(body);
   txt(b,(draft?"Draft":"Batch")+" #"+(j+1)+"   ·   "+quantity(it,lot.optLong("qty")),19,fg,true);
   if(e!=null)small(b,e.optString("date")+"   ·   "+e.optString("time"));
   pair(b,draft?"Original cost":"Batch cost",cash(lot.optLong("cost")),true);
   if(!lot.optString("expiry").isEmpty())txt(b,(expired?"Expired ":"Use by ")+lot.optString("expiry"),16,expired?red:muted,false);
   if(e==null){small(b,"Stock record unavailable. Changes are locked.");continue;}
   if(!draft&&!untouched(lot)){small(b,"Already used · "+quantity(it,lot.optLong("left"))+" left");continue;}
   gap(b,10);LinearLayout r=box(b,true);
   if(!draft||!expired){
    grow(btn(r,draft?"Restore":"Move to draft",2,()->batchAction(id,j,draft?"":"draft")));gap(r,8);
   }
   grow(btn(r,"Delete",3,()->batchAction(id,j,"deleted")));
  }
  if(n==0)section("No batches yet");
 }
 void restock(int id){
  JSONObject it=book.item(id);title(it.optString("name"));pair(body,"Available",quantity(it,book.stock(id)),true);
  pair(body,"Selling price",cash(it.optLong("price"))+" / "+units[it.optInt("unit")],false);
  duo(body,"Edit product",()->open("Product",id),it.optBoolean("favorite")?"Unfavorite":"Favorite",()->{book.commit(()->book.item(id).put("favorite",!book.item(id).optBoolean("favorite")));open("Restock",id);});
  manageButtons(id);
  alt("Waste & leftovers",()->open("Waste",id));
  section("Receive stock");boolean pc=scale(it)==1;
  EditText count=field(body,pc?"Number of packs or singles":"Amount received ("+units[it.optInt("unit")]+")","",1);
  EditText size=pc?field(body,"Pieces each (1 for singles)","1",2):null;
  EditText cost=field(body,"Total purchase cost (₱)","",1);
  PriceGuide guide=new PriceGuide(new int[]{it.optInt("unit")},it,count,size,cost);
  small(body,"The estimate includes your remaining unexpired stock. Your existing price stays until you choose to change it.");
  String[] day=expiry();
  action("Save purchase",()->{
   long price=money(str(guide.price));require(price==book.item(id).getLong("price")||cart.isEmpty(),"Finish or clear the cart before changing the price.");
   require(guide.count()>0&&!str(cost).isEmpty(),"Enter the quantity and total purchase cost.");
   guide.approve(it.optLong("pack"),it.optLong("packPrice"),()->{
    book.receive(id,value(count,pc?0:3),pc?value(size,0):1,guide.totalCost(),day[0],guide.fee(),price);
    open("Inventory");toast("Stock received");
   });
  });
  section("Batches");JSONArray lots=it.optJSONArray("lots");for(int j=lots.length()-1;j>=0;j--){
   JSONObject l=lots.optJSONObject(j);if(l.optLong("left")==0)continue;
   pair(body,l.optString("expiry").isEmpty()?"No expiry":(Book.expired(l)?"Expired ":"Expires ")+l.optString("expiry"),quantity(it,l.optLong("left")),false);
  }
 }
 void checkout(){
  title("Checkout");long total=book.total(cart);int expected=book.history().length();
  LinearLayout c=card(body);small(c,"Total due");txt(c,cash(total),32,green,true);
  EditText paid=field(body,"Cash received (₱)","",1);
  gap(body,8);btn(body,"Exact",2,()->paid.setText(decimal(total,2)));
  long[] notes={2000,5000,10000,20000,50000,100000};
  for(int j=0;j<6;j+=3){
   gap(body,6);LinearLayout quick=box(body,true);
   for(int k=j;k<j+3;k++){
    long amount=notes[k];if(k>j)gap(quick,6);
    TextView v=btn(quick,cash(amount),2,()->paid.setText(decimal(amount,2)));pad(v,2,9);grow(v);
   }
  }
  gap(body,12);TextView left=txt(body,"",28,green,true);left.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  gap(body,10);LinearLayout options=box(body,false);
  int[] method={0};TextView m=btn(options,"Add GCash or Maya",0,()->{});
  LinearLayout digital=box(options,false);digital.setVisibility(8);
  EditText wallet=field(digital,"Verified wallet payment (₱)","",1),ref=field(digital,"Reference (optional)","",0);
  small(digital,"Record only after you confirm payment in your wallet.");
  gap(body,10);TextView creditBtn=btn(body,"Charge balance to customer",0,()->{});
  LinearLayout credit=box(body,false);credit.setVisibility(8);
  EditText customer=field(credit,"Customer name","",0);
  if(book.people().length()>0){
   gap(credit,7);btn(credit,"Choose customer",2,()->{String[] names=new String[book.people().length()];for(int i=0;i<names.length;i++)names[i]=book.people().optJSONObject(i).optString("name");pick("Customer",names,i->customer.setText(names[i]));});
  }
  Runnable calc=()->{
   try{long remainder=total-value(paid,2)-value(wallet,2);left.setText(remainder<=0?"Change   "+cash(-remainder):(credit.getVisibility()==0?"On credit   ":"Still due   ")+cash(remainder));}
   catch(Exception e){left.setText("Check payment amounts");}
  };
  watch(paid,calc);watch(wallet,calc);calc.run();
  m.setOnClickListener(v->pick("Record a wallet payment",new String[]{"Cash only","GCash","Maya"},i->{method[0]=i;m.setText(i==0?"Add GCash or Maya":methods[i]+"   ·   Change");wallet.setText("");digital.setVisibility(i==0?8:0);}));
  creditBtn.setOnClickListener(v->{boolean show=credit.getVisibility()!=0;credit.setVisibility(show?0:8);creditBtn.setText(show?"Remove credit":"Charge balance to customer");calc.run();});
  action("Complete sale",()->{
   long tender=value(paid,2),w=value(wallet,2),due=total-tender-w;
   require(w<=total,"Wallet payment is more than the total.");require(method[0]==0||w>0,"Enter the verified wallet payment.");
   String who=credit.getVisibility()==0?str(customer):"";
   require(due>0||credit.getVisibility()!=0,"This sale is fully paid. Tap Remove credit.");
   Act finish=()->{int id=book.sell(cart,tender,w,method[0],str(ref),who,expected);cart.clear();open("Receipt",id);};
   if(due>0){require(!who.isEmpty(),"Enter full payment or charge the balance to a customer.");
    confirm("Record customer credit?",who+" will owe "+cash(due)+" more. No cash change is due.","Save sale",finish);}
   else finish.run();
  });
 }
 String receiptText(int id){
  JSONObject e=book.entry(id);StringBuilder s=new StringBuilder(shop()+"\nSALE #"+(id+1)+"   "+e.optString("date")+" "+e.optString("time")+"\n");
  if(e.optBoolean("void"))s.append("VOID\n");
  if(e.has("order"))s.append(e.optString("order")+"\n");
  JSONArray rows=e.optJSONArray("display");if(rows==null)rows=e.optJSONArray("rows");
  for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);s.append(r.optString("name")+"  "+quantity(book.item(r.optInt("id")),r.optLong("qty"))+"  "+cash(r.optLong("price"))+"\n");}
  s.append("Total  "+cash(e.optLong("total"))+"\nCash received  "+cash(e.optLong("cash")+e.optLong("change"))+"\n");
  if(e.optLong("digital")>0)s.append(methods[e.optInt("method")]+"  "+cash(e.optLong("digital"))+"\n");
  if(e.optLong("credit")>0)s.append("On credit  "+cash(e.optLong("credit"))+"\n");
  return s+"Change  "+cash(e.optLong("change"))+"\nThank you!\n";
 }
 void receipt(int id){
  JSONObject e=book.entry(id);boolean sale=e.optString("type").equals("Sale");
  title((e.optBoolean("void")?(sale?"Voided sale":e.optString("reason")):sale?"Sale":e.optString("type"))+" #"+(id+1));
  if(sale){
   LinearLayout c=card(body);
   if(!e.optBoolean("void"))txt(c,"Change   "+cash(e.optLong("change")),26,green,true);
   else txt(c,"Voided "+e.optString("voidDate")+" · "+e.optString("reason"),17,red,true);
   gap(c,10);line(c);gap(c,10);txt(c,receiptText(id),17,fg,false).setLineSpacing(dp(5),1);
   if(tab==1)action("Next sale",()->open("Cashier"));
   if(!e.optBoolean("void")){
    alt("Print via Bluetooth",()->print(id));
    if(e.optLong("credit")>0)pair(body,"Customer",book.people().optJSONObject(e.optInt("customer")).optString("name"),false);
    if(tab==3){
     section("Void this sale");small(body,"Return the goods and refund any money first. This reverses the entire sale, including unpaid credit.");
     EditText reason=field(body,"Reason","",0);gap(body,8);
     btn(body,"Void sale",3,()->{name(str(reason));confirm("Void sale #"+(id+1)+"?","Stock will be returned and credit reversed. This does not transfer money.","Void sale",()->guard(()->{book.cancel(id,str(reason));open("History");}));});
    }
   }
  }else{
   LinearLayout c=card(body);txt(c,e.optString("name"),20,fg,true);small(c,e.optString("date")+"  ·  "+e.optString("time"));pair(c,"Amount",cash(e.optLong("total")),true);
   if(e.has("batchState"))small(c,"Excluded from totals · "+e.optString("voidDate"));
   if("Closing".equals(e.optString("type"))){
    snapshot(c,e);
    for(String key:new String[]{"Best sellers","Unsold and expired","Shopping list"}){
     section(key);small(body,e.optString(key,"No items"));
    }
   }
   if("Waste".equals(e.optString("type"))){pair(c,"Reason",e.optString("reason"),false);pair(c,"Quantity",quantity(book.item(e.optInt("id")),e.optLong("qty")),false);}
   if(e.optLong("delivery")>0)pair(c,"Includes extra cost",cash(e.optLong("delivery")),false);
   if(e.has("newPrice"))pair(c,"Price change",cash(e.optLong("oldPrice"))+" → "+cash(e.optLong("newPrice")),false);
   if(e.has("units")){JSONObject it=book.item(e.optInt("id"));pair(c,"Quantity received",quantity(it,e.optLong("units")),false);pair(c,"Cost per "+units[it.optInt("unit")],cash(rounded(e.optLong("total"),scale(it),e.optLong("units"))),false);if(!e.optString("expiry").isEmpty())pair(c,"Expiry",e.optString("expiry"),false);}
   if(e.has("method"))pair(c,"Payment",methods[e.optInt("method")],false);
  }
 }
 void history(){
  title("History");String[] filter={"Day","7 days","Month"};String[] types={"Sales","Purchases","Collections","Expenses","Cooking","Waste","All","Closings"};
  TextView date=btn(body,nice(chosen),0,()->chooseDay(chosen,d->run(()->{chosen=d;open("History");})));icon(date,R.drawable.ic_calendar,green,false);
  gap(body,9);LinearLayout row=box(body,true);
  for(int i=0;i<3;i++){int n=i;if(i>0)gap(row,5);grow(btn(row,filter[i],period==i?1:2,()->{period=n;open("History");}));}
  String start=from(),end=until();if(period!=0){gap(body,7);small(body,start+"  to  "+end);}
  Report r=book.report(start,end);gap(body,12);LinearLayout c=card(body);
  pair(c,"Sales",cash(r.sales),true);pair(c,"Cost of goods",cash(r.cost),false);pair(c,"Gross profit",cash(r.sales-r.cost),false);pair(c,"Expenses",cash(r.expenses),false);
  if(r.waste>0)pair(c,"Write-offs",cash(r.waste),false);if(r.cooking>0)pair(c,"Prepared at cost",cash(r.cooking),false);line(c);pair(c,"Estimated profit",cash(r.profit()),true);
  pair(c,"New credit",cash(r.credit),false);pair(c,"Debt collected",cash(r.collections),false);pair(c,"Purchases",cash(r.purchases),false);
  section("Transaction list");
  LinearLayout filterRow=null;int visible=0;
  for(int i=0;i<types.length;i++){
   if(i==4&&!book.kitchen()&&r.cooking==0)continue;
   if(visible++%2==0){gap(body,7);filterRow=box(body,true);}else gap(filterRow,7);
   int k=i;
   grow(btn(filterRow,types[i],kind==i?1:2,()->{int previous=scroll.getScrollY();kind=k;open("History");scroll.post(()->scroll.scrollTo(0,previous));}));
  }
  String type=new String[]{"Sale","Purchase","Collection","Expense","Cooking","Waste","All","Closing"}[kind];int count=0;
  for(int i=book.history().length()-1;i>=0;i--){
   int id=i;JSONObject e=book.entry(i);String day=e.optString("date");if(!"All".equals(type)&&!type.equals(e.optString("type"))||day.compareTo(start)<0||day.compareTo(end)>0)continue;
   count++;link(body,(e.has("batchState")?("draft".equals(e.optString("batchState"))?"DRAFT  ·  ":"DELETED  ·  "):e.optBoolean("void")?"VOID  ·  ":"")+e.optString("name")+"   "+cash(e.optLong("total")),"#"+(i+1)+"   ·   "+day+"   "+e.optString("time"),()->open("Receipt",id));
  }
  if(count==0)small(body,"No "+types[kind].toLowerCase(Locale.US)+" in this period.");
 }
 void credit(){
  title("Customer credit");pair(body,"Outstanding",cash(book.totalDebt()),true);
  small(body,"At checkout, use Charge balance to customer to record a new debt.");
  for(int i=0;i<book.people().length();i++){int id=i;link(body,book.people().optJSONObject(i).optString("name"),cash(book.debt(i))+" outstanding",()->open("Customer",id));}
 }
 void customer(int id){
  JSONObject person=book.people().optJSONObject(id);title(person.optString("name"));int expected=book.history().length();long debt=book.debt(id);
  pair(body,"Outstanding",cash(debt),true);
  if(debt>0){
   EditText amt=field(body,"Payment received (₱)","",1);int[] how={0};gap(body,10);TextView method=btn(body,"Cash",2,()->{});
   method.setOnClickListener(v->pick("Paid with",new String[]{"Cash","GCash","Maya"},i->{how[0]=i;method.setText(methods[i]);}));
   action("Record payment",()->{long paid=money(str(amt));require(paid>0&&paid<=debt,"Enter up to "+cash(debt));confirm("Record "+cash(paid)+"?",methods[how[0]]+" from "+person.optString("name")+". New balance "+cash(debt-paid)+".","Record",()->{book.collection(id,paid,how[0],expected);open("Customer",id);});});
  }
  EditText cap=field(body,"Credit limit (₱) · 0 for no limit",decimal(person.optLong("limit"),2),1);
  alt("Save limit",()->{book.setLimit(id,money(str(cap)));toast("Credit limit saved");});section("Account activity");
  for(int i=book.history().length()-1;i>=0;i--){JSONObject e=book.entry(i);if(e.optInt("customer",-1)==id)pair(body,(e.optBoolean("void")?"VOID ":"")+e.optString("date")+" "+(e.optLong("credit")>0?"Credit":"Paid"),cash(Math.abs(e.optLong("credit"))),false);}
 }
 void expense(){
  title("Store expense");small(body,"Use Inventory to record stock purchases. Enter other costs such as power or transport here.");
  EditText note=field(body,"What did you pay for?","",0),amt=field(body,"Amount (₱)","",1);
  action("Save expense",()->{long cost=money(str(amt));confirm("Record "+cash(cost)+"?",name(str(note)),"Save expense",()->{book.expense(str(note),cost);open("Home");});});
 }
 void settings(){
  title("Settings");link(body,"Business type",modes[book.mode()],()->open("Business"));link(body,"Store name",shop(),()->open("Rename"));
  link(body,"Home screen shortcut","Use your store name on a shortcut",this::pinShortcut);
  link(body,large?"Use standard text":"Use larger text","Adjust labels, buttons and product names",()->{prefs.edit().putBoolean("large",!large).apply();theme();open("Settings");});
  link(body,dark?"Use light mode":"Use dark mode","Change display colors",()->{prefs.edit().putBoolean("dark",!dark).apply();theme();open("Settings");});
  link(body,"Backup and restore","Keep a password-protected copy",()->open("Backup"));
  link(body,"Customer credit",cash(book.totalDebt())+" outstanding",()->open("Credit"));
  link(body,"Check a price","Scan or search without selling",()->open("Price"));
  link(body,"Protect stock changes, voids and restores",prefs.getBoolean("confirm",false)?"Screen lock required":"Optional device PIN or screen lock",()->{
   boolean enabled=prefs.getBoolean("confirm",false);
   unlock(()->{prefs.edit().putBoolean("confirm",!enabled).apply();open("Settings");});
  });
  link(body,"Online product names",online()?"On · Tap to turn off":"Off · Tap to turn on",()->{prefs.edit().putBoolean("lookup",!online()).apply();open("Settings");});
  small(body,"New retail codes go to Open Food Facts when enabled. Check the name, size and flavor on the package. Prices, sales and customers stay on your phone. GS1 opens only when you choose it.");
  link(body,"Open Food Facts contributors","Product data · ODbL 1.0",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://world.openfoodfacts.org/terms-of-use"))));
  gap(body,22);
  String appTitle="Tindahan";
  try{
   String version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;
   if(!TextUtils.isEmpty(version))appTitle+="  ·  Version "+version;
  }catch(PackageManager.NameNotFoundException unavailable){
   // Keep the credit and the backup reminder visible even without package metadata.
  }
  txt(body,appTitle,18,fg,true);
  gap(body,3);txt(body,"Developed by Daryl Forones",16,green,true);
  gap(body,12);small(body,"Records stay on this device. Back up before uninstalling.\n\nScanning uses ZXing Core 3.5.3 under Apache 2.0.");
 }
 Act pending;
 void guard(Act f)throws Exception{if(prefs.getBoolean("confirm",false))unlock(f);else f.run();}
 void unlock(Act f){
  KeyguardManager manager=getSystemService(KeyguardManager.class);
  Intent intent=manager.createConfirmDeviceCredentialIntent("Confirm store action","Use this phone’s screen lock.");
  if(intent==null){toast("Set a screen lock in Android settings first.");return;}
  pending=f;startActivityForResult(intent,77);
 }
 void rename(){title("Store name");EditText n=field(body,"Name",shop(),0);action("Save name",()->{book.setup(str(n));open("Settings");});}
 void pinShortcut(){
  ShortcutManager sm=getSystemService(ShortcutManager.class);
  if(sm==null||!sm.isRequestPinShortcutSupported()){toast("This launcher does not support pinned shortcuts.");return;}
  ShortcutInfo item=new ShortcutInfo.Builder(this,"store").setShortLabel(shop()).setIcon(Icon.createWithResource(this,R.drawable.shop)).setIntent(new Intent(this,Main.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP)).build();
  sm.updateShortcuts(Collections.singletonList(item));if(!sm.requestPinShortcut(item,null))toast("Could not request a shortcut.");
 }
 char[] secret;
 void backup(){
  title("Backup and restore");small(body,"Use a new file each time. Keep the password safe. It cannot be recovered. Only saved records are included.");
  EditText pw=field(body,"Password · 12 or more characters","",3),again=field(body,"Repeat password for export","",3);
  for(int i=0;i<2;i++){
   boolean save=i==0;
   Act f=()->{
    require(cart.isEmpty()&&book.activeHold<0,"Finish or return your active order before backup or restore.");
    String pass=pw.getText().toString();require(pass.trim().length()>=12,"Use at least 12 characters.");
    require(!save||again.getText().toString().equals(pass),"Passwords must match.");
    secret=pass.toCharArray();pw.setText("");again.setText("");
    Intent pick=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(save?"application/octet-stream":"*/*");
    if(save)pick.putExtra(Intent.EXTRA_TITLE,"Tindahan-"+today()+".tapat");
    startActivityForResult(pick,save?72:73);
   };
   if(save)action("Save backup",f);else alt("Open backup",f);
  }
  gap(body,16);small(body,"Restore replaces all saved records after confirmation. Test on a separate device first.");
 }
 void fileResult(boolean save,Uri uri){
  if(secret==null||!current.equals("Backup")){toast("Please start again.");return;}
  char[] pass=secret;secret=null;String state=book.db.toString();busy=true;toast(save?"Saving backup…":"Checking backup…");
  new Thread(()->{
   try{
    if(save){
     byte[] data=Vault.encode(state,pass);
     try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){o.write(data);o.flush();}
     runOnUiThread(()->{busy=false;toast("Backup saved");});
    }else{
     String data;try(InputStream in=getContentResolver().openInputStream(uri)){data=Vault.decode(in,pass);}
     JSONObject copy=new JSONObject(data);
     runOnUiThread(()->{busy=false;if(!isDestroyed()&&current.equals("Backup"))confirm("Replace store records?",copy.optString("shop")+" · "+copy.optJSONArray("items").length()+" products · "+copy.optJSONArray("log").length()+" records. Current data will be replaced.","Restore",()->guard(()->{book.commit(()->book.db=copy);book.activeHold=-1;quickFilter="";open("Home");toast("Backup restored");}));});
    }
   }catch(Exception e){runOnUiThread(()->{busy=false;toast(save?"Could not write backup. Check storage.":"Could not restore. Check the file and password.");});}
   finally{Arrays.fill(pass,'\0');}
  }).start();
 }
 @Override public void onDestroy(){if(itemPicker!=null)itemPicker.dismiss();stopLookup();lookups.shutdownNow();if(secret!=null)Arrays.fill(secret,'\0');super.onDestroy();}
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==77){Act f=pending;pending=null;if(result==RESULT_OK&&f!=null)run(f);return;}
  if(result!=RESULT_OK||data==null){if(secret!=null){Arrays.fill(secret,'\0');secret=null;}if(code==71)toast("Scan closed. You can also search manually.");return;}
  run(()->{
   if(code==71){
    if(scanPurpose.isEmpty()){toast("Please scan again.");return;}
    ArrayList<String> codes=data.getStringArrayListExtra("codes");if(codes==null||codes.isEmpty())return;
    if(!scanPurpose.equals("sale")||codes.size()==1){scanned(codes.get(0),data.getBooleanExtra("retail",false));return;}
    for(String raw:codes){int idx=book.find(raw);if(idx>=0&&!active(book.item(idx))){toast("Cart unchanged. Restore the product in Inventory → Drafts first.");return;}if(idx<0||scale(book.item(idx))!=1){
     dialog().setTitle("Cart unchanged").setMessage("Scan "+raw+" separately to "+(idx<0?"add the unknown product.":"enter a measured quantity.")+" Then rescan the remaining items.").setPositiveButton("OK",null).show();return;
    }}
    ArrayList<Line> next=new ArrayList<>(cart);
    for(String s:codes){int i=book.find(s);appendItem(next,new Line(i,1,book.item(i).getLong("price")));}
    book.verify(next);cart=next;removed=null;cashQuery="";open("Cashier");
   }
   if(code==72||code==73)fileResult(code==72,data.getData());
   if(code==75&&photoView!=null){
    BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    try(InputStream in=getContentResolver().openInputStream(data.getData())){BitmapFactory.decodeStream(in,null,o);}
    require(o.outWidth>0&&o.outHeight>0,"Choose a readable image.");o.inJustDecodeBounds=false;o.inSampleSize=1;
    while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>320)o.inSampleSize*=2;
    try(InputStream in=getContentResolver().openInputStream(data.getData())){
     Bitmap img=BitmapFactory.decodeStream(in,null,o);ByteArrayOutputStream out=new ByteArrayOutputStream();img.compress(Bitmap.CompressFormat.JPEG,76,out);img.recycle();
     photo=android.util.Base64.encodeToString(out.toByteArray(),2);displayPhoto();
    }
   }
  });
 }
 void print(int id){
  if(Build.VERSION.SDK_INT>=31&&checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},76);return;}
  BluetoothAdapter bt=BluetoothAdapter.getDefaultAdapter();
  if(bt==null||!bt.isEnabled()){toast("Enable Bluetooth and pair a receipt printer first.");return;}
  ArrayList<BluetoothDevice> devices=new ArrayList<>(bt.getBondedDevices());
  if(devices.isEmpty()){toast("Pair a Bluetooth printer in Android settings first.");return;}
  String[] names=new String[devices.size()];for(int i=0;i<names.length;i++)names[i]=devices.get(i).getName()+"  "+devices.get(i).getAddress();
  String text=receiptText(id).replace("₱","PHP ").replace("·","-").replaceAll("[^ -~\\n]","?")+"\n\n\n";
  pick("Choose a paired receipt printer",names,i->new Thread(()->{
   try(BluetoothSocket socket=devices.get(i).createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805f9b34fb"))){
    socket.connect();OutputStream out=socket.getOutputStream();out.write(new byte[]{27,64});out.write(text.getBytes("US-ASCII"));out.flush();Thread.sleep(450);
    runOnUiThread(()->toast("Sent to printer"));
   }catch(Exception ex){runOnUiThread(()->toast("Print failed. Your sale is still saved."));}
  }).start());
 }
 // Business setup, menu and reusable batch costing
 String quickFilter="";
 int quickPage=0;
 void business(){
  title("Business type");small(body,"Choose what you sell. Your saved products, orders and sales stay on this phone.");
  String[] detail={"Quick sell, stock and barcodes","Lead with today's menu and servings","Sell dishes and groceries together"};
  for(int i=0;i<modes.length;i++){
   int m=i;
   gap(body,14);btn(body,modes[i],book.mode()==m?1:2,()->{
    require(cart.isEmpty()&&book.activeHold<0,"Finish or hold the active order first.");
    book.setMode(m);quickFilter="";quickPage=0;stockMode=0;query="";kind=0;open("Home");
   });gap(body,4);small(body,detail[i]);
  }
 }
 void menu(){
  title("Today's menu");small(body,nice(LocalDate.now()));
  action("New dish",()->open("Dish"));
  alt("Repeat yesterday's menu",()->{
   book.repeatMenu();open("Menu");toast("Menu copied. Prepare fresh servings.");
  });
  small(body,"Only dish names are repeated. Add fresh batches separately. Prepared stock is for today.");
  link(body,"Combo meals","Set a price for several items",()->open("Combos"));
  for(int pass=0;pass<2;pass++){
   section(pass==0?"On the menu":"Saved recipes");int count=0;
   for(int j=0;j<book.products().length();j++){
    int id=j;JSONObject it=book.item(j);boolean active=book.onMenu(j,today());
    if(!active(it)||!dish(it)||active!=(pass==0))continue;count++;
    LinearLayout b=card(body);txt(b,label(it),20,fg,true);long q=book.stock(j);
    txt(b,cash(it.optLong("price"))+"   ·   "+(q==0?"Sold out":quantity(it,q)+(q<=6?" · Running low":"")),16,q<=6?red:green,true);
    gap(b,9);duo(b,"Prepare / edit",()->open("Dish",id),active?"Hide today":"List today",()->{book.commit(()->book.listDish(id,!active));open("Menu");});
    gap(b,8);duo(b,it.optBoolean("favorite")?"Unfavorite":"Favorite",()->{book.commit(()->book.item(id).put("favorite",!book.item(id).optBoolean("favorite")));open("Menu");},"Leftovers",()->open("Waste",id));gap(body,10);
   }
   if(count==0)small(body,pass==0?"No dishes listed yet.":"Other recipes will appear here.");
  }
 }
 long halfUnits(String s){
  long tenths=parse(s,1);require(tenths>0&&tenths%5==0,"Use whole or half servings, such as 1.5.");return tenths/5;
 }
 long componentQty(JSONObject it,String s){
  return dish(it)?halfUnits(s):parse(s,scale(it)==1?0:3);
 }
 String inputQty(JSONObject it,long n){return dish(it)?decimal(n*5,1):decimal(n,scale(it)==1?0:3);}
 String foodUnit(JSONObject it){return dish(it)?"servings":units[it.optInt("unit")];}
 long recipeTotal(String text){
  long cost=0;
  for(String row:text.split("\n")){
   if(row.trim().isEmpty())continue;int at=row.lastIndexOf('=');
   require(at>0&&!row.substring(0,at).trim().isEmpty(),"Use one line per cost, such as Chicken = 400.");
   cost=Math.addExact(cost,money(row.substring(at+1)));
  }
  require(cost<=9999999999L,"Check the total cooking cost.");return cost;
 }
 // A new recipe follows the suggestion. Existing prices are always protected
 // on opening, even when the current price happens to match the old quote.
 final class DishPriceGuide {
  final EditText portions,paid,regular;
  final RateControls rates;
  final TextView cost,preview,use,result,status;
  boolean manual,writing;
  DishPriceGuide(JSONObject dish,boolean fresh,EditText portions,EditText paid){
   this.portions=portions;this.paid=paid;manual=!fresh;
   int m=prefs.getInt("markup",25);long step=prefs.getLong("step",100);
   if(fresh){m=prefs.getInt("newDishMarkup",m);step=prefs.getLong("newDishStep",step);}
   section("Regular serving");
   LinearLayout card=box(body,false);pad(card,14,13);card.setBackground(shape(soft,0,14));
   cost=txt(card,"",17,fg,true);
   rates=new RateControls(card,dish.optInt("dishMarkup",m),dish.optLong("dishStep",step));
   gap(card,10);preview=txt(card,"",22,green,true);
   preview.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   gap(card,4);status=txt(card,"",15,fg,false);
   regular=field(body,"Regular price (₱)",fresh?"":decimal(dish.optLong("price"),2),1);
   regular.setHint("Enter a price");regular.setSelectAllOnFocus(true);
   gap(body,7);use=btn(body,"Use suggested price",2,()->{manual=false;refresh();});
   result=txt(body,"",16,fg,true);pad(result,0,7);
   rates.bind(this::refresh);
   watch(portions,this::refresh);watch(paid,this::refresh);
   watch(regular,()->{if(!writing){manual=true;refresh();}});
   refresh();
  }
  Pricing quote(){
   int m=rates.percent();long q=value(portions,0);
   require(q>0&&!str(paid).isEmpty(),"Enter servings and total cooking cost.");
   return Pricing.quote(money(str(paid)),q,1,m,rates.step);
  }
  void fill(String text){
   if(manual||text.equals(str(regular)))return;
   writing=true;
   try{regular.setText(text);}finally{writing=false;}
  }
  void refresh(){
   use.setVisibility(View.GONE);result.setText("");result.setTextColor(fg);
   cost.setText("Cost per serving   —");preview.setTextColor(green);
   preview.setVisibility(View.GONE);status.setTextColor(fg);
   Pricing k;
   try{k=quote();}
   catch(IllegalArgumentException invalid){
    fill("");status.setText(invalid.getMessage());
    if(str(portions).length()>0&&!str(paid).isEmpty())status.setTextColor(red);
    return;
   }
   cost.setText("Cost per serving   "+cash(k.minimum));
   if(k.suggested==0||k.suggested>9999999999L){
    fill("");status.setText(k.suggested==0?"No cooking cost. Enter your own price.":"Suggestion too high. Check the cost or enter your own price.");
   }else{
    preview.setVisibility(View.VISIBLE);preview.setText("Suggested   "+cash(k.suggested));
    fill(decimal(k.suggested,2));
    status.setText(manual?"Your price stays until you apply the suggestion.":"Regular price follows this suggestion.");
    if(manual)use.setVisibility(View.VISIBLE);
   }
   if(str(regular).isEmpty())return;
   try{
    long price=money(str(regular));require(price>0,"Enter a regular price above zero.");
    long profit=k.profit(price);
    if(profit<0)result.setTextColor(red);
    String recovery=k.cost==0?"No cost to recover":profit<0?"Below cost":("Recover cost after "+k.recover(price)+(k.recover(price)==1?" serving":" servings"));
    result.setText(recovery+"\nPotential sales   "+cash(profit+k.cost)+"\nGross profit   "+cash(profit)
     +(k.cost==0?"":"\nActual markup   "+k.actualMarkup(price)+"%"));
   }catch(IllegalArgumentException invalid){result.setTextColor(red);result.setText(invalid.getMessage());}
  }
 }
 void dishPage(int id){
  JSONObject it=id<0?new JSONObject():book.item(id);
  title(id<0?"New dish":"Prepare / edit");
  if(id>=0){
   small(body,quantity(it,book.stock(id))+" in stock. Save recipe only keeps this quantity.");
   manageButtons(id);
  }
  EditText dishName=field(body,"Dish name",label(it),0);dishName.setHint("Adobo");
  EditText portions=field(body,"Regular servings in this batch",id<0?"":""+it.optLong("yield"),2);
  EditText paid=field(body,"Total cooking cost (₱)",id<0?"":decimal(it.optLong("batchCost"),2),1);
  boolean[] recipe={!it.optString("recipe").isEmpty()};String[] manualCost={str(paid)};
  gap(body,9);TextView toggle=btn(body,"",2,()->{});
  LinearLayout details=box(body,false);
  EditText ingredients=field(details,"Ingredient or expense = cost (₱)",it.optString("recipe"),0);
  ingredients.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3000)});ingredients.setText(it.optString("recipe"));
  ingredients.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  ingredients.setSingleLine(false);ingredients.setMinLines(4);ingredients.setMaxLines(12);
  ingredients.setGravity(Gravity.TOP);ingredients.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3000)});
  ingredients.setHint("Chicken = 400\nSeasoning = 100\nGas = 50");
  small(details,"One cost per line. Use only costs for this batch. Do not record these again as expenses.");
  DishPriceGuide guide=new DishPriceGuide(it,id<0,portions,paid);
  Runnable update=()->{
   details.setVisibility(recipe[0]?0:8);paid.setEnabled(!recipe[0]);
   toggle.setText(recipe[0]?"Use a total instead":"Calculate from ingredients");
   if(recipe[0])try{paid.setText(str(ingredients).isEmpty()?"":decimal(recipeTotal(str(ingredients)),2));}
   catch(Exception e){paid.setText("");}
   guide.refresh();
  };
  watch(ingredients,update);toggle.setOnClickListener(v->{if(!recipe[0])manualCost[0]=str(paid);else if(!manualCost[0].isEmpty())paid.setText(manualCost[0]);recipe[0]=!recipe[0];update.run();});update.run();
  section("Optional sizes");small(body,"Leave price blank to skip a size. Each price is independent.");
  EditText half=field(body,"Half serving price (₱)",it.optLong("half")==0?"":decimal(it.optLong("half"),2),1);
  EditText largePrice=field(body,"Large serving price (₱)",it.optLong("large")==0?"":decimal(it.optLong("large"),2),1);
  EditText size=field(body,"Regular servings in a large",it.optLong("size")>2?inputQty(it,it.optLong("size")):"1.5",1);
  photo=it.optString("image");photoView=new ImageView(this);body.addView(photoView,-1,dp(95));displayPhoto();
  alt("Choose dish photo",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),75));
  small(body,"Save recipe only updates prices and settings without adding stock. Prepare batch also adds servings and cost.");
  for(boolean prepare:id<0?new boolean[]{true,false}:new boolean[]{false,true}){
   Act save=()->{
    if(recipe[0])recipeTotal(str(ingredients));
    Pricing k=guide.quote();long rate=money(str(guide.regular)),lg=value(largePrice,2);
    require(rate>0,"Enter a regular price above zero.");
    int markup=guide.rates.percent();long step=guide.rates.step;
    long steps=lg==0?3:halfUnits(str(size));long h=value(half,2);
    Act commit=()->{
     book.cook(id,str(dishName),k.qty,k.cost,rate,h,lg,steps,recipe[0]?str(ingredients):"",photo,prepare,markup,step);
     if(id<0)prefs.edit().putInt("newDishMarkup",markup).putLong("newDishStep",step).apply();
     open("Menu");toast(prepare?"Batch added":"Recipe saved. Stock unchanged.");
    };
    Act review=()->{
     if(!prepare){commit.run();return;}
     long now=id<0?0:book.stock(id);
     JSONObject unit=new JSONObject().put("unit",3);
     confirm("Add "+quantity(unit,k.qty*2)+"?",str(dishName)+"\n\nIn stock now   "+quantity(unit,now)+"\nAfter adding   "+quantity(unit,now+k.qty*2)+"\nCooking cost   "+cash(k.cost)+"\n\nOnly changing the recipe or price? Cancel and choose Save recipe only.","Add batch",commit);
    };
    if(rate<k.minimum||h>0&&2*h<k.minimum||lg>0&&2*lg<steps*k.minimum)
     confirm("Below cost","One or more portions may sell at a loss. Continue?","Save anyway",review);
    else review.run();
   };
   String label=prepare?"Prepare batch":"Save recipe only";
   if(prepare==(id<0))action(label,save);else alt(label,save);
  }
 }
 void combos(){
  title("Combo meals");small(body,"Each sale uses the stock of every component. A hidden dish also hides its combos.");
  action("New combo",()->open("Combo"));
  for(int j=0;j<book.products().length();j++){
   int id=j;JSONObject it=book.item(j);if(!combo(it))continue;
   link(body,label(it)+"   "+cash(it.optLong("price")),it.optBoolean("hidden")?"Hidden · Edit":"Edit combo",()->open("Combo",id));
  }
 }
 void comboPage(int id){
  JSONObject it=id<0?new JSONObject():book.item(id);
  title(id<0?"New combo":"Edit combo");
  EditText n=field(body,"Combo name",label(it),0),price=field(body,"Selling price (₱)",id<0?"":decimal(it.optLong("price"),2),1);
  section("What is included?");small(body,"Enter quantities for two or more products. Leave the rest blank.");
  LinkedHashMap<Integer,EditText> fields=new LinkedHashMap<>();
  JSONArray parts=it.optJSONArray("components");
  if(id>=0)alt(it.optBoolean("hidden")?"Show combo":"Hide combo",()->{book.commit(()->book.item(id).put("hidden",!it.optBoolean("hidden")));open("Combos");});
  EditText search=field(body,"Filter items","",0);LinearLayout list=box(body,false);
  LinkedHashMap<Integer,LinearLayout> rows=new LinkedHashMap<>();
  for(int i=0;i<book.products().length();i++){
   JSONObject a=book.item(i);if(combo(a)||a.optBoolean("deleted"))continue;String value="";
   if(parts!=null)for(int j=0;j<parts.length();j++){JSONObject part=parts.optJSONObject(j);if(part.optInt("id")==i)value=inputQty(a,part.optLong("qty"));}
   LinearLayout row=box(list,false);rows.put(i,row);fields.put(i,field(row,label(a)+(active(a)?"":" · Draft")+"  ("+foodUnit(a)+")",value,1));
  }
  watch(search,()->{for(int key:rows.keySet())rows.get(key).setVisibility(match(key,str(search))||!str(fields.get(key)).isEmpty()?0:8);});
  pad(bottom,14,6);btn(bottom,"Save combo",1,()->{
   require(cart.isEmpty()&&book.holds().length()==0,"Finish current and held orders before changing combos.");
   JSONArray selected=new JSONArray();
   for(int key:fields.keySet()){String v=str(fields.get(key));if(!v.isEmpty())selected.put(new JSONObject().put("id",key).put("qty",componentQty(book.item(key),v)));}
   book.saveCombo(id,str(n),money(str(price)),selected);open("Combos");
  });
 }

 void sellPortion(int id,int steps,long price)throws Exception{
  require(book.listed(id),"Check today's menu.");add(new Line(id,steps,price));open("Cashier");
 }
 void chooseDish(int i){
  JSONObject it=book.item(i);
  current="Quantity";screenId=i;frame(false,true);title(label(it));
  long free=book.available(cart)[i];small(body,quantity(it,free)+" available");
  if(it.optLong("half")>0)action("Half    "+cash(it.optLong("half")),()->sellPortion(i,1,it.optLong("half")));
  action("Regular    "+cash(it.optLong("price")),()->sellPortion(i,2,it.optLong("price")));
  if(it.optLong("large")>0)action("Large    "+cash(it.optLong("large"))+"  ·  "+quantity(it,it.optLong("size")),()->sellPortion(i,it.optInt("size"),it.optLong("large")));
 }
 void quickSell(LinearLayout body){
  if(!book.hasItems())return;
  long[] free=book.available(cart);int n=free.length;
  int[] hits=new int[n];
  for(int j=0;j<book.history().length();j++){
   JSONObject e=book.entry(j);if(e.optBoolean("void")||!"Sale".equals(e.optString("type")))continue;
   JSONArray a=e.optJSONArray("display");if(a==null)a=e.optJSONArray("rows");
   for(int k=0;k<a.length();k++)hits[a.optJSONObject(k).optInt("id")]++;
  }
  ArrayList<Integer> ids=new ArrayList<>();ArrayList<String> filters=new ArrayList<>(Arrays.asList("All","Favorites","Frequently sold"));
  if(book.kitchen())filters.add("Today's menu");
  String filter=quickFilter.isEmpty()?(book.mode()==1?"Today's menu":"All"):quickFilter;
  for(int j=0;j<n;j++){
   JSONObject it=book.item(j);if(!book.listed(j))continue;
   String cat=it.optString("category");if(!cat.isEmpty()&&!filters.contains("Category · "+cat))filters.add("Category · "+cat);
   if(filter.equals("All")||filter.equals("Favorites")&&it.optBoolean("favorite")||filter.equals("Frequently sold")&&hits[j]>0||
     filter.equals("Today's menu")&&(dish(it)||combo(it))||filter.equals("Category · "+cat))ids.add(j);
  }
  ids.sort((a,b)->{
   JSONObject x=book.item(a),y=book.item(b);
   int fav=Boolean.compare(y.optBoolean("favorite"),x.optBoolean("favorite"));
   return fav!=0&&!filter.equals("Frequently sold")?fav:Integer.compare(hits[b],hits[a]);
  });
  gap(body,12);LinearLayout row=box(body,true);grow(txt(row,"Quick sell",19,fg,true));
  TextView choose=btn(row,filter+"  ▾",2,()->pick("Quick sell",filters.toArray(new String[0]),i->run(()->{quickFilter=filters.get(i);quickPage=0;keepCartPosition();})));
  choose.setMaxWidth(dp(190));choose.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  if(ids.isEmpty()){small(body,"Nothing here yet. Choose All or update Inventory.");return;}
  if(quickPage>=ids.size())quickPage=0;
  LinearLayout grid=null;
  for(int index=quickPage;index<Math.min(ids.size(),quickPage+6);index++){
   int id=ids.get(index);JSONObject it=book.item(id);boolean halfOnly=dish(it)&&free[id]==1;
   boolean sold=free[id]==0||halfOnly&&it.optLong("half")==0;
   if(index%2==0){gap(body,8);grid=box(body,true);grid.setGravity(Gravity.TOP);}else gap(grid,8);
   LinearLayout tile=box(grid,false);grow(tile);pad(tile,11,10);tile.setMinimumHeight(dp(92));
   String title=label(it);thumb(tile,it);
   txt(tile,title,17,fg,true);gap(tile,4);
   String amount=cash(halfOnly?it.optLong("half"):it.optLong("price"));
   txt(tile,sold?"Sold out":amount+(dish(it)?(halfOnly?" / half":" / regular"):scale(it)>1?" / "+foodUnit(it):""),17,sold?red:green,true);
   if(dish(it)&&!sold)txt(tile,quantity(it,free[id])+" left",14,muted,false);
   if(combo(it)&&!sold)txt(tile,quantity(it,free[id])+" left",14,muted,false);
   if(!sold)clickable(tile,surface,stroke,12,()->{
    if(dish(it)&&!halfOnly)sellPortion(id,2,it.optLong("price"));else selectItem(id);
   });else tile.setBackground(shape(bg,stroke,12));
   if(dish(it)&&!sold&&(it.optLong("half")>0||it.optLong("large")>0)){
    gap(tile,6);TextView sizes=btn(tile,"Sizes",2,()->chooseDish(id));sizes.setContentDescription("Sizes "+title);
   }
  }
  if(ids.size()>6){
   gap(body,8);duo(body,"Previous",()->{quickPage=quickPage==0?(ids.size()-1)/6*6:quickPage-6;keepCartPosition();},
    "More",()->{quickPage=quickPage+6<ids.size()?quickPage+6:0;keepCartPosition();});
  }
 }
 void holdForm(){
  title("Hold order");pair(body,"Total",cash(book.total(cart)),true);
  JSONObject currentOrder=book.activeHold<0?new JSONObject():book.holds().optJSONObject(book.activeHold);
  EditText name=field(body,"Table, customer or order name",currentOrder.optString("name"),0);name.setHint("Table 1");
  small(body,"Stock is reserved until payment or cancellation. This is separate from customer credit.");
  for(String status:new String[]{"On hold","Eating","Ready to pay"}){
   alt("Save as "+status,()->{book.hold(cart,str(name),status);cart.clear();open("Cashier");toast("Order saved");});
  }
 }
 void orders(){
  title("Open orders");
  small(body,"Resume to edit or collect payment. Hold again to save changes.");
  if(book.holds().length()==0)small(body,"No pending orders.");
  for(int j=0;j<book.holds().length();j++){
   int id=j;JSONObject o=book.holds().optJSONObject(j);
   gap(body,12);LinearLayout c=card(body);pair(c,o.optString("name"),cash(o.optLong("total")),true);
   small(c,o.optString("status")+"  ·  "+o.optString("date"));
   for(Line l:book.order(id))small(c,label(book.item(l.id))+"   "+quantity(book.item(l.id),l.units));
   gap(c,10);duo(c,"Resume",()->{
    require(cart.isEmpty()&&book.activeHold<0,"Hold or finish the current cart first.");
    cart=book.order(id);book.activeHold=id;open("Cashier");
   },"Cancel order",()->confirm("Cancel order?",o.optString("name")+" will be removed and its stock released.","Cancel order",()->{book.drop(id);open("Orders");}));
  }
 }
 void orderButtons(){
  gap(body,9);
  if(book.activeHold>=0){
   JSONObject pending=book.holds().optJSONObject(book.activeHold);
   txt(body,pending.optString("name")+"  ·  "+pending.optString("status"),17,green,true);
   small(body,"Hold again to save edits. Return keeps the previous order.");
   gap(body,5);
   duo(body,"Hold again",()->open("Hold"),"Return order",()->{cart.clear();book.activeHold=-1;removed=null;open("Orders");});
  }else if(!cart.isEmpty())duo(body,"Hold order",()->open("Hold"),"Open orders ("+book.holds().length()+")",()->open("Orders"));
  else if(book.holds().length()>0)btn(body,"Open orders ("+book.holds().length()+")",2,()->open("Orders"));
 }
 void wastePage(int id){
  JSONObject it=book.item(id);title("Waste & leftovers");txt(body,label(it),21,fg,true);
  long available=book.stock(id)-book.reserved(-1)[id],expired=book.amount(id,1);
  pair(body,"Available",quantity(it,Math.max(available,0)),false);pair(body,"Expired",quantity(it,expired),false);
  boolean[] old={expired>0&&available<=0};
  gap(body,9);TextView pick=btn(body,old[0]?"From expired stock":"From available stock",2,()->{});
  pick.setOnClickListener(v->{old[0]=!old[0];pick.setText(old[0]?"From expired stock":"From available stock");});
  EditText q=field(body,"Quantity ("+foodUnit(it)+")","",1);
  small(body,"Only record stock leaving the business. Each write-off reduces profit at its remaining cost once.");
  section("Reason");
  for(String reason:reasons)alt(reason,()->{
   require(cart.isEmpty()&&book.activeHold<0,"Finish or hold the current order first.");
   long qty=componentQty(it,str(q));
   confirm("Record "+reason.toLowerCase(Locale.US)+"?",quantity(it,qty)+" of "+label(it)+" from "+(old[0]?"expired":"available")+" stock. This cannot be undone.","Record",()->{
    book.waste(id,qty,reason,old[0]);open("Inventory");toast("Stock adjusted");
   });
  });
 }

 void restockIdeas(LinearLayout target){
  long[] free=book.available(cart),sales=book.demand(7);int num=0;
  small(target,"Based on the last 7 full days, including days with no sales. Aim for 3 days of stock. Low items also use your target.");
  for(int i=0;i<free.length;i++){
   int id=i;JSONObject it=book.item(i);if(!active(it)||combo(it)||dish(it)&&!book.kitchen())continue;
   long order=book.suggestedBuy(i,sales[i],free[i]);
   if(order==0&&sales[i]==0)continue;
   num++;
   String advice=order>0?(dish(it)?"Plan ":"Buy ")+quantity(it,order):"Enough for now";
   String pace=sales[i]==0?"Using stock target":String.format(Locale.US,"%.2f %s/day · %.1f days left",sales[i]/(7.0*scale(it)),foodUnit(it),7.0*free[i]/sales[i]);
   link(target,label(it)+"  ·  "+advice,quantity(it,free[i])+" free\n"+pace,()->open(dish(it)?"Dish":"Restock",id));
  }
  if(num==0)small(target,"No items need restocking yet.");
 }
 void forecast(){title("Smart restock");restockIdeas(body);}
 void snapshot(LinearLayout panel,JSONObject e){
  pair(panel,"Cash sales",cash(e.optLong("cash")),false);pair(panel,"GCash sales",cash(e.optLong("gcash")),false);
  pair(panel,"Maya sales",cash(e.optLong("maya")),false);pair(panel,"Credit sales",cash(e.optLong("credit")),false);
  pair(panel,"Cost of goods",cash(e.optLong("soldCost")),false);pair(panel,"Expenses",cash(e.optLong("expenses")),false);
  pair(panel,"Write-offs",cash(e.optLong("loss")),false);pair(panel,"Estimated profit",cash(e.optLong("profit")),true);
  pair(panel,"Outstanding credit",cash(e.optLong("debt")),false);pair(panel,"Cash collected",cash(e.optLong("collections")),false);
  pair(panel,"Opening cash",cash(e.optLong("opening")),false);pair(panel,"Cash out",cash(e.optLong("out")),false);
  pair(panel,"Expected cash",cash(e.optLong("expected")),false);pair(panel,"Counted cash",cash(e.optLong("counted")),false);
  long diff=e.optLong("counted")-e.optLong("expected");pair(panel,diff<0?"Shortage":diff>0?"Excess":"Balanced",cash(Math.abs(diff)),true);
 }
 void closing(){
  title("Close day");small(body,nice(LocalDate.now())+"  ·  "+shop());
  Report r=book.report(today(),today());Day d=book.daily(today());gap(body,12);LinearLayout c=card(body);
  pair(c,"Sales",cash(r.sales),true);pair(c,"Cash",cash(d.cash),false);pair(c,"GCash",cash(d.gcash),false);
  pair(c,"Maya",cash(d.maya),false);pair(c,"New credit",cash(r.credit),false);
  line(c);pair(c,"Cost of goods",cash(r.cost),false);pair(c,"Other expenses",cash(r.expenses),false);pair(c,"Write-offs",cash(d.loss),false);
  pair(c,"Estimated profit",cash(r.profit()),true);pair(c,"Outstanding credit",cash(book.totalDebt()),false);
  section("Check the drawer");pair(body,"Cash collected on credit",cash(d.cashCollected),false);
  small(body,"Enter all money taken out of this drawer, including cash spent on stock or expenses. This only checks cash. It does not add expenses.");
  EditText opening=field(body,"Opening cash (₱)","0",1),out=field(body,"Cash taken out (₱)","0",1),counted=field(body,"Cash counted now (₱)","",1);
  gap(body,10);TextView diff=txt(body,"",19,green,true);
  Runnable calc=()->{
   try{
    long expected=d.expected(value(opening,2),value(out,2)),delta=value(counted,2)-expected;
    diff.setText("Expected cash   "+cash(expected)+(str(counted).isEmpty()?"":delta==0?"\nBalanced":"\n"+(delta<0?"Shortage   ":"Excess   ")+cash(Math.abs(delta))));
   }catch(Exception e){diff.setText("Check the cash amounts.");}
  };
  for(EditText t:new EditText[]{opening,out,counted})watch(t,calc);calc.run();
  String date=today();action("Save closing report",()->{
   require(date.equals(today()),"A new day started. Reopen Close day.");
   require(cart.isEmpty()&&book.activeHold<0,"Finish the active cart first.");
   require(!str(counted).isEmpty(),"Count the drawer and enter the total.");
   book.close(value(opening,2),value(counted,2),value(out,2));chosen=LocalDate.now();kind=7;period=0;tab=3;open("Receipt",book.history().length()-1);
  });
  small(body,"Each close saves a snapshot under History → Closings. Sales stay available. Save again after late entries or voids.");
  section("Best sellers by quantity");ArrayList<Integer> ranks=new ArrayList<>();
  for(int i=0;i<d.sold.length;i++)if(d.sold[i]>0)ranks.add(i);
  ranks.sort((a,b)->Double.compare(d.sold[b]/(double)scale(book.item(b)),d.sold[a]/(double)scale(book.item(a))));
  if(ranks.isEmpty())small(body,"No completed sales today.");
  for(int i:ranks.subList(0,Math.min(5,ranks.size())))pair(body,label(book.item(i)),quantity(book.item(i),d.sold[i]),false);
  section("Leftovers and expired stock");int alerts=0;
  for(int i=0;i<d.sold.length;i++){
   int id=i;JSONObject it=book.item(i);long q=book.stock(i),old=book.amount(i,1);
   if(dish(it)&&q>0||old>0){alerts++;link(body,label(it),(dish(it)?quantity(it,q)+" unsold   ":"")+quantity(it,old)+" expired",()->open("Waste",id));}
  }
  if(alerts==0)small(body,"No prepared food left or expired stock.");
  small(body,"Record discarded items under Waste before saving to include their cost.");
  section("Suggested shopping list");restockIdeas(body);
 }

}
