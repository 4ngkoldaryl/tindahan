package ph.tapat.pos;
import java.util.*;
import java.math.*;
import java.time.*;
import org.json.*;

final class Book {
 interface Writer { void save(String data)throws Exception; }
 final Writer writer;
 JSONObject db;
 static final String[] methods={"Cash","GCash","Maya","Credit"};
 static final String[] units={"piece","kg","L","serving"};
 static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
 static String today(){return LocalDate.now().toString();}
 static String name(String s){s=s.trim();require(!s.isEmpty()&&s.length()<=55,"Enter a name up to 55 characters.");return s;}
 static long parse(String s,int digits){
  String text=s.trim();
  require(text.matches("[0-9]{1,8}([.][0-9]{1,"+Math.max(1,digits)+"})?"),"Check the amount and decimal places.");
  try{return new BigDecimal(text).movePointRight(digits).longValueExact();}
  catch(Exception bad){throw new IllegalArgumentException("Use whole pieces.");}
 }
 static long money(String s){return parse(s,2);}
 static String decimal(long value,int places){return BigDecimal.valueOf(value,places).stripTrailingZeros().toPlainString();}
 static String cash(long v){return String.format(Locale.US,(v<0?"−₱":"₱")+(v%100==0?"%,.0f":"%,.2f"),BigDecimal.valueOf(v,2).abs());}
 static int scale(JSONObject item){return dish(item)?2:item.optInt("unit")==0?1:1000;}
 static String quantity(JSONObject it,long q){
  if(dish(it))return decimal(q*5,1)+(q==2?" serving":" servings");
  if(combo(it))return q+(q==1?" combo":" combos");
  if(scale(it)==1)return q+(q==1?" pc":" pcs");
  boolean kg=it.optInt("unit")==1;
  return q<1000?q+(kg?" g":" mL"):decimal(q,3)+(kg?" kg":" L");
 }
 static long rounded(long price,long n,long scale){
  require(price>=0&&n>=0&&scale>0,"Check quantity and price.");
  return BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(n)).divide(BigDecimal.valueOf(scale),0,RoundingMode.HALF_UP).longValueExact();
 }
 static long byAmount(JSONObject it,long pay){
  require(scale(it)>1,"Sell this item by piece.");
  long n=rounded(pay,scale(it),it.optLong("price"));
  require(n>0,"Enter a larger amount.");return n;
 }
 Book(String raw,Writer out)throws Exception{
  writer=out;db=raw==null?new JSONObject().put("version",1).put("items",new JSONArray()).put("log",new JSONArray()).put("customers",new JSONArray()):validate(raw);
 }
 static JSONObject validate(String s)throws Exception{
  JSONObject d=new JSONObject(s);require(d.getInt("version")==1,"Unsupported backup.");
  name(d.getString("shop"));JSONArray list=d.getJSONArray("items");
  for(int i=0;i<list.length();i++){
   JSONObject it=list.getJSONObject(i);name(it.getString("name"));
   require(it.getInt("unit")>=0&&it.getInt("unit")<4&&it.getLong("price")>0,"Check item data.");
   // Recipes saved before 1.1 have neither field. Keep them unset until edited.
   if(it.has("dishMarkup")||it.has("dishStep")){
    require(dish(it)&&!combo(it),"Only dishes can have a recipe markup.");
    checkDishRates(wholeRate(it.opt("dishMarkup")),wholeRate(it.opt("dishStep")));
   }
   require(!it.optBoolean("deleted")||!it.optBoolean("draft"),"Invalid item status.");
   JSONArray lots=it.getJSONArray("lots");
   for(int j=0;j<lots.length();j++){
    JSONObject l=lots.getJSONObject(j);String day=l.getString("expiry");if(!day.isEmpty())LocalDate.parse(day);
    String state=l.optString("state");
    require(state.isEmpty()&&!it.optBoolean("deleted")||("draft".equals(state)||"deleted".equals(state))&&l.getLong("left")==0&&l.getLong("value")==0,"Invalid batch status.");
    if(!state.isEmpty()){
     JSONObject e=d.getJSONArray("log").getJSONObject(l.getInt("event"));
     require(e.getInt("id")==i&&e.getBoolean("void")&&state.equals(e.getString("batchState"))&&e.getLong("units")==l.getLong("qty")&&e.getLong("total")==l.getLong("cost"),"Check removed batch.");
    }
    require(l.getLong("left")>=0&&l.getLong("left")<=l.getLong("qty")&&l.getLong("cost")>=0,"Invalid batch.");
   }
  }
  JSONArray log=d.getJSONArray("log");
  for(int i=0;i<log.length();i++){JSONObject e=log.getJSONObject(i);LocalDate.parse(e.getString("date"));e.getString("type");e.getLong("total");}
  JSONArray clients=d.getJSONArray("customers");
  for(int i=0;i<clients.length();i++)name(clients.getJSONObject(i).getString("name"));
  require(d.optInt("mode",0)>=0&&d.optInt("mode",0)<3,"Check business mode.");
  for(int i=0;i<list.length();i++)if(combo(list.getJSONObject(i))){
   JSONArray parts=list.getJSONObject(i).getJSONArray("components");
   require(parts.length()>=2,"Missing combo items.");
   for(int j=0;j<parts.length();j++){
    JSONObject c=parts.getJSONObject(j);require(c.getLong("qty")>0&&!combo(list.getJSONObject(c.getInt("id")))&&!list.getJSONObject(c.getInt("id")).optBoolean("deleted"),"Invalid combo.");
   }
  }
  JSONArray a=d.optJSONArray("openOrders");
  if(a!=null)for(int i=0;i<a.length();i++){
   JSONObject pending=a.getJSONObject(i);name(pending.getString("name"));long sum=0;
   for(Line l:decode(pending.getJSONArray("lines"))){
    require(l.id>=0&&l.id<list.length()&&l.units>0&&l.units<=1000000000L&&l.step>0&&l.units%l.step==0&&l.stepPrice>0&&Math.multiplyExact(l.units/l.step,l.stepPrice)==l.price,"Check saved order.");
    sum=Math.addExact(sum,l.price);
   }
   require(sum>0&&sum==pending.getLong("total"),"Invalid order amount.");
  }
  return d;
 }
 interface Change{void run()throws Exception;}
 void commit(Change change)throws Exception{
  String old=db.toString();
  try{change.run();String now=db.toString();require(now.getBytes("UTF-8").length<=12582912,"Store file limit reached. Back up your records.");writer.save(now);}
  catch(Exception e){db=new JSONObject(old);throw e;}
 }
 void setup(String shop)throws Exception{commit(()->db.put("shop",name(shop)));}
 JSONArray products(){return db.optJSONArray("items");}
 JSONArray history(){return db.optJSONArray("log");}
 JSONArray people(){return db.optJSONArray("customers");}
 JSONObject item(int i){return products().optJSONObject(i);}
 JSONObject entry(int i){return history().optJSONObject(i);}
 static String equivalent(String code){return code.length()==13&&code.startsWith("0")&&code.matches("[0-9]+")?code.substring(1):code;}
 int find(String code){
  if(code.isEmpty())return -1;
  for(int i=0;i<products().length();i++)if(item(i).optString("code").equals(code))return i;
  for(int i=0;i<products().length();i++)if(equivalent(item(i).optString("code")).equals(equivalent(code)))return i;
  return -1;
 }
 int client(String label){for(int i=0;i<people().length();i++)if(people().optJSONObject(i).optString("name").equalsIgnoreCase(label.trim()))return i;return -1;}
 long debt(int who){
  long amount=0;
  for(int i=0;i<history().length();i++){JSONObject e=entry(i);if(!e.optBoolean("void")&&e.optInt("customer",-1)==who)amount+=e.optLong("credit");}
  return amount;
 }
 long totalDebt(){long n=0;for(int i=0;i<people().length();i++)n+=debt(i);return n;}
 void setLimit(int id,long cents)throws Exception{commit(()->{require(cents>=0&&people().optJSONObject(id)!=null,"Check customer.");people().getJSONObject(id).put("limit",cents);});}
 JSONObject event(String type,String label,long total)throws Exception{
  JSONObject e=new JSONObject().put("type",type).put("name",label).put("date",today()).put("time",LocalTime.now().toString().substring(0,5)).put("total",total);
  history().put(e);return e;
 }
 static boolean expired(JSONObject l){return !l.optString("expiry").isEmpty()&&l.optString("expiry").compareTo(today())<0;}
 long stock(int id){return active(item(id))?amount(id,0):0;}
 long amount(int id,int kind){
  JSONArray lots=item(id).optJSONArray("lots");long q=0;String week=LocalDate.now().plusDays(7).toString();
  for(int j=0;j<lots.length();j++){
   JSONObject l=lots.optJSONObject(j);String day=l.optString("expiry");boolean dead=expired(l);
   if(kind==0&&!dead||kind==1&&dead||kind==2&&!dead&&!day.isEmpty()&&day.compareTo(week)<=0)q+=l.optLong("left");
  }return q;
 }
 void product(int id,String label,String code,int unit,long price,long low,long target,long pack,long packPrice,long q,long cost,String expiry,String photo)throws Exception{
  product(id,label,code,unit,price,low,target,pack,packPrice,q,cost,expiry,photo,0);
 }
 void product(int id,String label,String code,int unit,long price,long low,long target,long pack,long packPrice,long q,long cost,String expiry,String photo,long delivery)throws Exception{
  product(id,label,code,unit,price,low,target,pack,packPrice,q,cost,expiry,photo,delivery,id<0?"":item(id).optString("category"));
 }
 void product(int id,String label,String code,int unit,long price,long low,long target,long pack,long packPrice,long q,long cost,String expiry,String photo,long delivery,String category)throws Exception{
  commit(()->{
   String title=name(label);String key=code.trim();
   require(key.length()<=64&&(find(key)<0||find(key)==id),"Barcode already assigned or too long.");
   require(unit>=0&&unit<=2&&price>0&&low>=0&&target>low,"Set a positive price and a target above the low-stock level.");
   require(pack==0&&packPrice==0||pack>1&&packPrice>0&&unit==0,"Set both pack size and pack price, or leave both at zero.");
   boolean fresh=id<0;int i=fresh?products().length():id;
   for(int z=0;z<products().length();z++)if(i!=z&&!item(z).optBoolean("deleted"))require(!item(z).optString("name").equalsIgnoreCase(title),"This product already exists. Open it to restock.");
   JSONObject it=fresh?new JSONObject().put("lots",new JSONArray()):item(i);
   require(fresh||unit==it.getInt("unit"),"Keep the original stock unit.");
   it.put("category",category.trim()).put("name",title).put("code",key).put("unit",unit).put("price",price).put("low",low).put("target",target).put("pack",pack).put("packPrice",packPrice).put("image",photo);
   if(fresh)products().put(it);
   require(delivery>=0&&delivery<=cost,"Check delivery cost.");
   if(q>0){addBatch(i,q,cost,expiry);if(delivery>0)entry(history().length()-1).put("delivery",delivery);}
   else require(cost==0,"Enter the quantity bought.");
  });
 }
 // Keep item, lot and log indices stable: sale reversals refer to them by position.
 static boolean active(JSONObject it){return !it.optBoolean("deleted")&&!it.optBoolean("draft");}
 boolean hasItems(){
  for(int i=0;i<products().length();i++)if(active(item(i)))return true;
  return false;
 }
 JSONArray lots(int id){return item(id).optJSONArray("lots");}
 // Older versions appended one matching receipt per lot, in insertion order.
 int[] batchEvents(int id){
  JSONArray a=lots(id);int[] ids=new int[a.length()];Arrays.fill(ids,-1);
  int pos=0;String type=dish(item(id))?"Cooking":"Purchase";
  for(int k=0;k<history().length();k++){
   JSONObject e=entry(k);
   if(e.optInt("id",-1)!=id||!type.equals(e.optString("type")))continue;
   if(pos>=ids.length){Arrays.fill(ids,-1);return ids;}
   JSONObject lot=a.optJSONObject(pos);
   if(lot.optLong("qty")==e.optLong("units",-1)&&lot.optLong("cost")==e.optLong("total",-1)
      &&lot.optString("expiry").equals(e.optString("expiry"))&&lot.optInt("event",k)==k
      &&lot.optString("state").equals(e.optString("batchState"))&&e.optBoolean("void")==!lot.optString("state").isEmpty())ids[pos]=k;
   pos++;
  }
  if(pos!=ids.length)Arrays.fill(ids,-1);
  return ids;
 }
 static boolean untouched(JSONObject lot){
  return lot.optLong("qty")>0&&lot.optLong("qty")==lot.optLong("left")&&lot.optLong("cost")==lot.optLong("value",lot.optLong("cost"));
 }
 void freeToChange(int id,List<Line> cart){
  require(reserved(-1)[id]==0,"Finish or cancel the held order containing this item first.");
  for(Line l:expand(cart))require(l.id!=id,"Remove this item or its combo from the cart first.");
 }
 // A draft batch reverses the original cost until restored. It is never a waste entry.
 private void setBatch(int id,int index,int eventId,String next)throws Exception{
  JSONObject lot=lots(id).getJSONObject(index);
  require(eventId>=0,"Cannot match this batch to a stock record.");
  JSONObject e=history().getJSONObject(eventId);
  String old=lot.optString("state");
  boolean restore=next.isEmpty();
  require(old.isEmpty()&&untouched(lot)&&("draft".equals(next)||"deleted".equals(next))
       ||"draft".equals(old)&&(restore||"deleted".equals(next))&&lot.getLong("left")==0,
       "Only unused batches can be removed. Check sales and waste.");
  if(restore){
   require(!expired(lot),"This batch has expired. Add fresh stock instead.");
   require(lot.getLong("qty")<=1000000000L-stock(id),"This would exceed the stock limit.");
   e.remove("void");e.remove("voidDate");e.remove("reason");e.remove("batchState");lot.remove("state");
  }else{
   e.put("void",true).put("voidDate",today()).put("reason","draft".equals(next)?"Batch moved to drafts":"Batch deleted").put("batchState",next);
   lot.put("state",next);
  }
  lot.put("event",eventId).put("left",restore?lot.getLong("qty"):0L).put("value",restore?lot.getLong("cost"):0L);
 }
 void changeBatch(int id,int index,String next,List<Line> cart)throws Exception{
  commit(()->{
   require(active(item(id))&&index>=0&&index<lots(id).length(),"Reopen this item.");
   if(lots(id).getJSONObject(index).optString("state").isEmpty())freeToChange(id,cart);
   setBatch(id,index,batchEvents(id)[index],next);
  });
 }
 // Pausing an entire item preserves the stock book and all historical totals.
 void changeItem(int id,String next,List<Line> cart)throws Exception{
  commit(()->{
   JSONObject it=item(id);
   require(!combo(it)&&!it.optBoolean("deleted"),"Choose an existing product or dish.");
   if(next.isEmpty()){
    require(it.optBoolean("draft"),"Already active.");it.remove("draft");return;
   }
   freeToChange(id,cart);
   if("draft".equals(next)){it.put("draft",true);return;}
   require("deleted".equals(next),"Check item action.");
   for(int i=0;i<products().length();i++)if(combo(item(i))){
    JSONArray parts=item(i).getJSONArray("components");
    for(int j=0;j<parts.length();j++)require(parts.getJSONObject(j).getInt("id")!=id,"Remove this item from "+label(item(i))+" first, or move it to drafts.");
   }
   int[] events=batchEvents(id);
   for(int j=0;j<events.length;j++){
    JSONObject lot=lots(id).getJSONObject(j);
    if("deleted".equals(lot.optString("state")))continue;
    require(untouched(lot)||"draft".equals(lot.optString("state")),"Stock has been used. Move the item to drafts to keep sales and waste records.");
    setBatch(id,j,events[j],"deleted");
   }
   it.remove("draft");it.put("deleted",true).put("code","").put("image","");it.remove("recipe");it.remove("menu");
  });
 }
 void addBatch(int id,long q,long capital,String date)throws Exception{
  require(q>0&&q<=1000000000L&&capital>=0&&stock(id)+q<=1000000000L,"Check stock amount or cost.");
  if(!date.isEmpty())require(!LocalDate.parse(date).isBefore(LocalDate.now()),"Check the expiry date.");
  JSONObject it=item(id);require(active(it),"Restore this item from Drafts first.");
  it.getJSONArray("lots").put(new JSONObject().put("event",history().length()).put("qty",q).put("left",q).put("cost",capital).put("expiry",date));
  event("Purchase",it.getString("name"),capital).put("id",id).put("units",q).put("expiry",date);
 }
 void restock(int id,long count,long size,long cost,String day)throws Exception{
  receive(id,count,size,cost,day,0,0);
 }
 void receive(int id,long count,long size,long cost,String day,long delivery,long newPrice)throws Exception{
  commit(()->{
   require(size>0&&count>0,"Enter stock received.");
   require(delivery>=0&&delivery<=cost&&newPrice>=0&&newPrice<=9999999999L,"Check the costs and selling price.");
   addBatch(id,Math.multiplyExact(count,size),cost,day);
   JSONObject e=entry(history().length()-1);
   if(delivery>0)e.put("delivery",delivery);
   if(newPrice>0&&item(id).getLong("price")!=newPrice){
    e.put("oldPrice",item(id).getLong("price")).put("newPrice",newPrice);
    item(id).put("price",newPrice);
   }
  });
 }
 static class Line {
  final int id;
  final long units,price,step,stepPrice;
  Line(int i,long q,long pay){this(i,q,pay,q,pay);}
  Line(int i,long q,long pay,long per,long rate){
   id=i;units=q;price=pay;step=per;stepPrice=rate;
  }
  boolean sameKind(Line b){return id==b.id&&step==b.step&&stepPrice==b.stepPrice;}
 }
 // A step is a single piece, an entire pack or the exact measured portion selected.
 // Keep the original centavo amount so repeated portions cannot change by rounding.
 static void appendItem(ArrayList<Line> lines,Line line){
  require(line.units>0&&line.price>0&&line.step>0&&line.stepPrice>0,"Check the quantity and price.");
  for(int i=0;i<lines.size();i++){
   Line a=lines.get(i);
   if(a.sameKind(line)){
    lines.set(i,new Line(a.id,Math.addExact(a.units,line.units),Math.addExact(a.price,line.price),a.step,a.stepPrice));return;
   }
  }
  lines.add(line);
 }
 ArrayList<Line> changed(List<Line> lines,int index,int direction){
  require(direction==1||direction==-1,"Choose plus or minus.");
  ArrayList<Line> copy=new ArrayList<>(lines);
  Line l=copy.get(index);
  if(direction==-1&&l.units==l.step)copy.remove(index);
  else{
   long units=Math.addExact(l.units,direction*l.step),amt=Math.addExact(l.price,direction*l.stepPrice);
   copy.set(index,new Line(l.id,units,amt,l.step,l.stepPrice));
  }
  if(direction==1)verify(copy);
  return copy;
 }
 ArrayList<Line> undoRemoval(List<Line> lines,int index,Line removed){
  ArrayList<Line> copy=new ArrayList<>(lines);
  copy.add(index,removed);verify(copy);return copy;
 }
 long total(List<Line> cart){long t=0;for(Line l:cart)t=Math.addExact(t,l.price);return t;}
 void verify(List<Line> cart){
  long[] needed=reserved(activeHold);
  for(Line l:cart){
   require(l.price>0&&l.units>0&&l.units<=1000000000L,"Check the item amount.");
  }
  for(Line l:expand(cart)){
   needed[l.id]=Math.addExact(needed[l.id],l.units);
   require(stock(l.id)>=needed[l.id],"Not enough "+label(item(l.id))+". Check stock and held orders.");
  }
  require(total(cart)<=9999999999L,"Split this sale into smaller orders.");
 }
 static String sortDate(JSONObject lot){String d=lot.optString("expiry");return d.isEmpty()?"9999-12-31":d;}
 JSONObject take(Line line,boolean old)throws Exception{
  JSONObject it=item(line.id);JSONArray lots=it.getJSONArray("lots"),parts=new JSONArray();
  ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<lots.length();i++)ids.add(i);
  ids.sort((a,b)->sortDate(lots.optJSONObject(a)).compareTo(sortDate(lots.optJSONObject(b))));
  long remaining=line.units,cost=0;
  for(int i:ids){
   JSONObject lot=lots.getJSONObject(i);if(expired(lot)!=old||lot.getLong("left")==0)continue;
   long before=lot.getLong("left"),used=Math.min(remaining,before),n=lot.getLong("qty"),buy=lot.getLong("cost");
   // Allocate cents by remaining value to avoid losing fractional unit costs.
   long share=rounded(lot.has("value")?lot.getLong("value"):buy,used,before);
   lot.put("value",lot.optLong("value",buy)-share);cost+=share;
   lot.put("left",before-used);parts.put(new JSONObject().put("lot",i).put("qty",used).put("cost",share));
   remaining-=used;if(remaining==0)break;
  }
  require(remaining==0,"Stock changed. Check the cart.");
  return new JSONObject().put("id",line.id).put("name",it.getString("name")).put("qty",line.units).put("price",line.price).put("cost",cost).put("parts",parts);
 }
 int sell(List<Line> cart,long cash,long digital,int method,String ref,String customer,int expected)throws Exception{
  commit(()->{
   require(history().length()==expected&&!cart.isEmpty(),"Reopen the cart before checkout.");verify(cart);
   long total=total(cart);require(cash>=0&&digital>=0&&digital<=total&&method>=0&&method<=2&&(digital==0||method!=0),"Check the payment.");
   long credit=Math.max(0,total-cash-digital),change=Math.max(0,cash+digital-total);
   int who=-1;
   if(credit>0){
    require(!customer.trim().isEmpty(),"Choose a customer for the unpaid amount.");who=client(customer);
    if(who<0){who=people().length();people().put(new JSONObject().put("name",name(customer)));}
    long limit=people().getJSONObject(who).optLong("limit");require(limit==0||debt(who)+credit<=limit,"This exceeds the customer's credit limit.");
   }
   if(digital>0&&!ref.trim().isEmpty())for(int j=0;j<history().length();j++){
    JSONObject e=entry(j);require(e.optBoolean("void")||method!=e.optInt("method")||!e.optString("ref").equalsIgnoreCase(ref.trim()),"This wallet reference is already recorded.");
   }
   JSONArray rows=new JSONArray();long costs=0;
   JSONArray display=encode(cart);
   for(int j=0;j<display.length();j++)display.getJSONObject(j).put("name",label(item(cart.get(j).id)));
   for(Line l:expand(cart)){JSONObject r=take(l,false);costs+=r.getLong("cost");rows.put(r);}
   event("Sale",cart.size()==1?display.getJSONObject(0).getString("name"):cart.size()+" sale lines",total)
    .put("display",display).put("rows",rows).put("cost",costs).put("cash",cash-change).put("digital",digital).put("change",change).put("method",method)
    .put("ref",digital>0?ref.trim():"").put("credit",credit).put("customer",who);
   if(activeHold>=0){
    entry(history().length()-1).put("order",holds().getJSONObject(activeHold).getString("name"));
    holds().remove(activeHold);
   }
  });activeHold=-1;return history().length()-1;
 }
 void collection(int id,long paid,int how,int expected)throws Exception{
  commit(()->{require(history().length()==expected&&paid>0&&paid<=debt(id)&&how>=0&&how<=2,"Check payment against the current balance.");
   event("Collection",people().getJSONObject(id).getString("name"),paid).put("credit",-paid).put("customer",id).put("method",how);
  });
 }
 void expense(String note,long amount)throws Exception{commit(()->{require(amount>0,"Enter the amount spent.");event("Expense",name(note),amount);});}
 void cancel(int i,String why)throws Exception{
  commit(()->{
   JSONObject e=entry(i);require("Sale".equals(e.getString("type"))&&!e.optBoolean("void"),"Sale is already void or unavailable.");
   int who=e.optInt("customer",-1);
   if(who>=0)require(debt(who)>=e.getLong("credit"),"This would overpay the account. Review collections first.");
   JSONArray rows=e.getJSONArray("rows");
   for(int j=0;j<rows.length();j++){
    JSONObject row=rows.getJSONObject(j);JSONArray parts=row.getJSONArray("parts"),lots=item(row.getInt("id")).getJSONArray("lots");
    for(int z=0;z<parts.length();z++){
     JSONObject part=parts.getJSONObject(z),lot=lots.getJSONObject(part.getInt("lot"));
     lot.put("left",lot.getLong("left")+part.getLong("qty")).put("value",lot.getLong("value")+part.getLong("cost"));
    }
   }
   e.put("void",true).put("reason",name(why)).put("voidDate",today());
  });
 }
 static class Report {long sales,cost,credit,collections,expenses,purchases,waste,cooking;int count;long profit(){return sales-cost-expenses-waste;}}
 Report report(String from,String until){
  Report s=new Report();
  for(int i=0;i<history().length();i++){JSONObject e=entry(i);String day=e.optString("date");
   if(e.optBoolean("void")||day.compareTo(from)<0||day.compareTo(until)>0)continue;
   long n=e.optLong("total");
   switch(e.optString("type")){
    case "Sale":s.sales+=n;s.credit+=e.optLong("credit");s.cost+=e.optLong("cost");s.count++;break;
    case "Waste":s.waste+=n;break;
    case "Cooking":s.cooking+=n;break;
    case "Purchase":s.purchases+=n;break;
    case "Collection":s.collections+=n;break;
    case "Expense":s.expenses+=n;break;
   }
  }return s;
 }
 // 1.0. Dishes use half servings. Combos reference stock, never independent lots.
 static boolean dish(JSONObject it){return it.optInt("unit")==3;}
 static boolean combo(JSONObject it){return it.has("components");}
 static String label(JSONObject it){return it.optString("name");}
 static final String[] modes={"Sari-Sari Store","Carinderia","Mixed Store"};
 static final String[] reasons={"Unsold","Spoiled","Damaged","Personal consumption","Complimentary"};
 int mode(){return db.optInt("mode",0);}
 boolean kitchen(){return mode()!=0;}
 void setMode(int m)throws Exception{
  require(m>=0&&m<modes.length,"Choose a business type.");
  commit(()->db.put("mode",m));
 }
 void unique(String title,int except){
  name(title);
  for(int i=0;i<products().length();i++)require(i==except||item(i).optBoolean("deleted")||!label(item(i)).equalsIgnoreCase(title.trim()),"That name is already in use.");
 }
 boolean onMenu(int i,String date){
  JSONObject dates=item(i).optJSONObject("menu");
  return dates!=null&&dates.optBoolean(date);
 }
 void listDish(int i,boolean active)throws Exception{
  JSONObject it=item(i);require(dish(it),"Choose a dish.");
  if(!it.has("menu"))it.put("menu",new JSONObject());
  it.getJSONObject("menu").put(today(),active);
 }
 void repeatMenu()throws Exception{
  commit(()->{
   int n=0;String yesterday=LocalDate.now().minusDays(1).toString();
   for(int i=0;i<products().length();i++)if(active(item(i))&&dish(item(i))&&onMenu(i,yesterday)){listDish(i,true);n++;}
   require(n>0,"No dishes were listed yesterday.");
  });
 }
 boolean listed(int i){
  JSONObject it=item(i);
  if(!active(it))return false;
  if(dish(it))return kitchen()&&onMenu(i,today());
  if(combo(it)){
   if(!kitchen()||it.optBoolean("hidden"))return false;
   JSONArray parts=it.optJSONArray("components");
   for(int j=0;j<parts.length();j++){
    int k=parts.optJSONObject(j).optInt("id");
    if(!active(item(k))||dish(item(k))&&!onMenu(k,today()))return false;
   }
  }
  return true;
 }
 private static long wholeRate(Object n){
  // JSONObject.getInt would also accept strings and truncate fractions.
  require(n instanceof Integer||n instanceof Long,"Check saved dish pricing.");
  return ((Number)n).longValue();
 }
 private static void checkDishRates(long markup,long step){
  require(markup>=0&&markup<=500,"Enter a markup from 0% to 500%.");
  require(step==1||step==50||step==100,"Round up to ₱0.01, ₱0.50 or ₱1.");
 }
 void cook(int id,String title,long servings,long cost,long regular,long half,long large,long largeSteps,String recipe,String image,boolean prepare)throws Exception{
  JSONObject it=id<0?null:item(id);
  cook(id,title,servings,cost,regular,half,large,largeSteps,recipe,image,prepare,
       it==null?25:it.optInt("dishMarkup",25),it==null?100:it.optLong("dishStep",100));
 }
 void cook(int id,String title,long servings,long cost,long regular,long half,long large,long largeSteps,String recipe,String image,boolean prepare,int markup,long step)throws Exception{
  checkDishRates(markup,step);
  commit(()->{
   unique(title,id);
   require(servings>0&&servings<=500000000&&regular>0&&cost>=0&&half>=0&&large>=0,"Check servings, price and cost.");
   require(large==0||largeSteps>2&&largeSteps<=200,"Large must be more than one regular serving.");
   boolean fresh=id<0;int key=fresh?products().length():id;
   JSONObject it=fresh?new JSONObject().put("lots",new JSONArray()).put("unit",3).put("low",6).put("target",Math.max(8,servings*2)).put("code",""):item(key);
   require(dish(it),"Choose a dish.");
   it.put("dishMarkup",markup).put("dishStep",step);
   it.put("name",name(title)).put("price",regular).put("half",half).put("large",large).put("size",largeSteps)
     .put("recipe",recipe).put("yield",servings).put("batchCost",cost).put("image",image).put("category","Dishes");
   if(fresh)products().put(it);
   if(prepare){
    listDish(key,true);addBatch(key,servings*2,cost,today());
    entry(history().length()-1).put("type","Cooking");
   }
  });
 }
 void saveCombo(int id,String title,long price,JSONArray components)throws Exception{
  commit(()->{
   unique(title,id);require(price>0&&components.length()>=2,"Choose at least two ingredients and a positive price.");
   Set<Integer> seen=new HashSet<>();
   for(int j=0;j<components.length();j++){
    JSONObject c=components.getJSONObject(j);int key=c.getInt("id");
    require(item(key)!=null&&!item(key).optBoolean("deleted")&&!combo(item(key))&&seen.add(key)&&c.getLong("qty")>0&&c.getLong("qty")<=1000000000L,"Check each component.");
   }
   JSONObject it=id<0?new JSONObject().put("unit",0).put("code","").put("lots",new JSONArray()):item(id);
   require(id<0||combo(it),"Choose a combo.");
   it.put("name",name(title)).put("price",price).put("components",components).put("category","Combos");
   if(id<0)products().put(it);
  });
 }
 static JSONArray encode(List<Line> lines)throws Exception{
  JSONArray out=new JSONArray();
  for(Line l:lines)out.put(new JSONObject().put("id",l.id).put("qty",l.units).put("price",l.price).put("step",l.step).put("rate",l.stepPrice));
  return out;
 }
 static ArrayList<Line> decode(JSONArray rows){
  ArrayList<Line> result=new ArrayList<>();
  for(int i=0;i<rows.length();i++){
   JSONObject j=rows.optJSONObject(i);result.add(new Line(j.optInt("id"),j.optLong("qty"),j.optLong("price"),j.optLong("step"),j.optLong("rate")));
  }return result;
 }
 ArrayList<Line> expand(List<Line> lines){
  ArrayList<Line> stock=new ArrayList<>();
  for(Line l:lines){
   JSONObject it=item(l.id);
   if(!combo(it)){stock.add(l);continue;}
   JSONArray components=it.optJSONArray("components");
   for(int j=0;j<components.length();j++){
    JSONObject c=components.optJSONObject(j);
    long q=Math.multiplyExact(c.optLong("qty"),l.units);
    require(q>0&&q<=1000000000L,"Check combo quantity.");
    stock.add(new Line(c.optInt("id"),q,0));
   }
  }return stock;
 }
 // Held orders reserve stock. Only payment converts a reservation to a sale.
 int activeHold=-1;
 JSONArray holds(){JSONArray a=db.optJSONArray("openOrders");return a==null?new JSONArray():a;}
 ArrayList<Line> order(int idx){return decode(holds().optJSONObject(idx).optJSONArray("lines"));}
 long[] reserved(int skip){
  long[] n=new long[products().length()];
  for(int j=0;j<holds().length();j++)if(j!=skip)
   for(Line l:expand(order(j)))n[l.id]=Math.addExact(n[l.id],l.units);
  return n;
 }
 long[] available(List<Line> cart){
  long[] free=reserved(activeHold);
  for(int i=0;i<free.length;i++)free[i]=Math.max(0,stock(i)-free[i]);
  for(Line l:expand(cart))free[l.id]=Math.max(0,free[l.id]-l.units);
  for(int i=0;i<free.length;i++)if(combo(item(i))){
   JSONArray parts=item(i).optJSONArray("components");long amount=Long.MAX_VALUE;
   for(int j=0;j<parts.length();j++){JSONObject c=parts.optJSONObject(j);amount=Math.min(amount,free[c.optInt("id")]/c.optLong("qty"));}
   free[i]=amount;
  }
  return free;
 }
 void hold(List<Line> cart,String title,String status)throws Exception{
  require(!cart.isEmpty(),"Add something to the cart first.");verify(cart);
  commit(()->{
   JSONArray a=holds();
   for(int j=0;j<a.length();j++)if(j!=activeHold)require(!a.getJSONObject(j).getString("name").equalsIgnoreCase(title.trim()),"Use a different order name.");
   JSONObject record=new JSONObject().put("name",name(title)).put("status",status).put("lines",encode(cart)).put("date",today()).put("total",total(cart));
   if(activeHold>=0)a.put(activeHold,record);else a.put(record);
   db.put("openOrders",a);
  });activeHold=-1;
 }
 void drop(int idx)throws Exception{
  require(activeHold<0&&idx>=0&&idx<holds().length(),"Return the active order first.");
  commit(()->holds().remove(idx));
 }
 void waste(int id,long q,String reason,boolean old)throws Exception{
  commit(()->{
   require(Arrays.asList(reasons).contains(reason),"Choose a reason.");
   require(!combo(item(id))&&q>0&&q<=(old?amount(id,1):stock(id)-reserved(-1)[id]),"Check the quantity and held orders.");
   JSONObject used=take(new Line(id,q,0),old);
   event("Waste",label(item(id)),used.getLong("cost")).put("reason",reason).put("expired",old).put("qty",q).put("id",id);
  });
 }
 static class Day {
  long cash,gcash,maya,cashCollected,loss;
  long[] sold;
  long expected(long opening,long out){return opening+cash+cashCollected-out;}
 }
 Day daily(String day){
  Day r=new Day();r.sold=new long[products().length()];
  for(int j=0;j<history().length();j++){
   JSONObject e=entry(j);if(e.optBoolean("void")||!day.equals(e.optString("date")))continue;
   switch(e.optString("type")){
    case "Sale":
     r.cash+=e.optLong("cash");if(e.optInt("method")==1)r.gcash+=e.optLong("digital");else r.maya+=e.optLong("digital");
     JSONArray rows=e.optJSONArray("display");if(rows==null)rows=e.optJSONArray("rows");
     for(int k=0;k<rows.length();k++){JSONObject v=rows.optJSONObject(k);r.sold[v.optInt("id")]+=v.optLong("qty");}break;
    case "Collection":if(e.optInt("method")==0)r.cashCollected+=e.optLong("total");break;
    case "Waste":r.loss+=e.optLong("total");break;
   }
  }return r;
 }
 long[] demand(int days){
  long[] n=new long[products().length()];String start=LocalDate.now().minusDays(days).toString(),end=today();
  for(int j=0;j<history().length();j++){
   JSONObject e=entry(j);String date=e.optString("date");
   if(e.optBoolean("void")||!"Sale".equals(e.optString("type"))||date.compareTo(start)<0||date.compareTo(end)>=0)continue;
   JSONArray rows=e.optJSONArray("rows");
   for(int k=0;k<rows.length();k++){JSONObject r=rows.optJSONObject(k);n[r.optInt("id")]+=r.optLong("qty");}
  }return n;
 }
 long suggestedBuy(int id,long sold,long free){
  JSONObject it=item(id);if(!active(it))return 0;
  long need=(sold*3+6)/7;
  if(free<=it.optLong("low"))need=Math.max(it.optLong("target"),need);
  return Math.max(0,need-free);
 }
 void close(long opening,long counted,long out)throws Exception{
  require(holds().length()==0,"Finish or cancel held orders first.");
  require(opening>=0&&counted>=0&&out>=0,"Check cash amounts.");
  commit(()->{
   Day day=daily(today());Report r=report(today(),today());
   long expected=day.expected(opening,out);
   ArrayList<Integer> top=new ArrayList<>();long[] week=demand(7);
   StringJoiner best=new StringJoiner("\n"),left=new StringJoiner("\n"),buy=new StringJoiner("\n");
   for(int i=0;i<products().length();i++){
    JSONObject it=item(i);if(day.sold[i]>0)top.add(i);
    if(!active(it)||combo(it))continue;long q=stock(i),old=amount(i,1);
    if(dish(it)&&q>0)left.add(label(it)+" · "+quantity(it,q)+" unsold");
    if(old>0)left.add(label(it)+" · "+quantity(it,old)+" expired");
    long num=suggestedBuy(i,week[i],q);
    if(num>0&&(!dish(it)||kitchen()))buy.add(label(it)+" · "+quantity(it,num));
   }
   top.sort((a,b)->Double.compare(day.sold[b]/(double)scale(item(b)),day.sold[a]/(double)scale(item(a))));
   for(int i:top.subList(0,Math.min(top.size(),5)))best.add(label(item(i))+" · "+quantity(item(i),day.sold[i]));
   event("Closing","Day close",r.sales).put("Best sellers",best.setEmptyValue("No sales").toString())
    .put("Unsold and expired",left.setEmptyValue("None").toString()).put("Shopping list",buy.setEmptyValue("None").toString()).put("opening",opening).put("counted",counted).put("out",out)
    .put("expected",expected).put("profit",r.profit()).put("cash",day.cash).put("gcash",day.gcash).put("maya",day.maya)
    .put("collections",day.cashCollected).put("loss",day.loss).put("credit",r.credit).put("debt",totalDebt())
    .put("expenses",r.expenses).put("soldCost",r.cost);
  });
 }

}
