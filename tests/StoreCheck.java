package ph.tapat.pos;
import static ph.tapat.pos.Book.*;
import java.util.*;
import java.time.*;
import org.json.*;
import java.io.*;
public class StoreCheck{
 static String disk;static boolean fail;static int n;
 static void ok(boolean good,String label){if(!good)throw new AssertionError(label);n++;}
 static void denied(Change c)throws Exception{
  String before=disk;try{c.run();throw new AssertionError("Expected rejection");}
  catch(IllegalArgumentException e){ok(before.equals(disk),"Rejected change wrote records");}
 }
 static Book open()throws Exception{return new Book(disk,d->{if(fail)throw new IOException();disk=d;});}
 static JSONObject part(int id,long q)throws Exception{return new JSONObject().put("id",id).put("qty",q);}
 public static void main(String[] args)throws Exception{
  Book b=open();b.setup("Test");ok(!b.kitchen(),"legacy mode");b.setMode(2);
  b.product(-1,"Juice","",0,2000,2,8,0,0,5,5000,"","",0,"Drinks");
  b.cook(-1,"Adobo",15,55000,5000,3000,7500,3,"Chicken = 550","",true);
  b.cook(-1,"Rice",20,16000,1500,0,0,3,"","",true);
  b.cook(-1,"Stew",3,4500,2500,0,0,3,"","",false);
  ok(b.stock(3)==0&&!b.listed(3),"no stock from template");
  ok(b.stock(1)==30&&quantity(b.item(1),27).equals("13.5 servings"),"half unit");
  JSONArray parts=new JSONArray().put(part(1,2)).put(part(2,2)).put(part(0,1));
  b.saveCombo(-1,"Lunch",7000,parts);ok(b.available(Collections.emptyList())[4]==5,"limiting ingredient");
  denied(()->b.saveCombo(-1,"Double",3000,new JSONArray().put(part(1,1)).put(part(1,2))));
  denied(()->b.saveCombo(-1,"Nested",3000,new JSONArray().put(part(4,1)).put(part(2,2))));
  b.setMode(0);ok(!b.listed(1)&&!b.listed(4)&&b.listed(0),"grocery visibility");
  b.setMode(1);ok(b.listed(1)&&b.listed(4),"menu restored");
  List<Line> meal=Arrays.asList(new Line(4,1,7000),new Line(1,1,3000));
  b.hold(meal,"Table 1","Eating");ok(b.holds().length()==1&&b.stock(1)==30,"reserve only");
  ok(b.totalDebt()==0&&b.report(today(),today()).sales==0,"no premature sale or debt");
  ok(b.available(Collections.emptyList())[1]==27,"combo and half reservation");
  denied(()->b.hold(meal,"TABLE 1","Eating"));
  denied(()->b.verify(Arrays.asList(new Line(0,5,10000))));
  denied(()->b.waste(0,5,"Unsold",false));denied(()->b.close(0,0,0));
  String old=disk;byte[] data=Vault.encode(disk,"test-password-123".toCharArray());
  ok(Vault.decode(new ByteArrayInputStream(data),"test-password-123".toCharArray()).equals(old),"restore");
  Book r=open();r.activeHold=0;ok(r.order(0).size()==2,"reopen hold");int h=r.history().length();fail=true;
  try{r.sell(r.order(0),10000,0,0,"","",h);throw new AssertionError("write failed");}catch(IOException expected){ok(r.stock(1)==30&&r.holds().length()==1&&r.activeHold==0&&disk.equals(old),"rollback");}
  fail=false;int sale=r.sell(r.order(0),6000,2000,1,"abc","Buyer",h);
  ok(r.activeHold<0&&r.holds().length()==0,"atomic payment");
  ok(r.stock(1)==27&&r.stock(2)==38&&r.stock(0)==4,"all combo components deducted once");
  ok(r.entry(sale).getLong("cost")==7300,"batch cost");
  ok(r.daily(today()).cash==6000&&r.daily(today()).gcash==2000&&r.debt(0)==2000,"payment split");
  ok(r.report(today(),today()).profit()==2700,"single costing");
  r.cancel(sale,"Test");ok(r.stock(1)==30&&r.stock(2)==40&&r.stock(0)==5&&r.totalDebt()==0,"void restores all");
  r.waste(1,3,"Spoiled",false);ok(r.stock(1)==27&&r.daily(today()).loss==5500,"write-off");
  ok(r.report(today(),today()).profit()==-5500,"loss once");
  denied(()->r.waste(1,1,"Bad reason",false));denied(()->r.waste(1,1,"Spoiled",true));
  r.hold(meal,"Table 2","Eating");r.drop(0);ok(r.holds().length()==0&&r.stock(1)==27,"cancel order");
  int id=r.sell(meal,7000,1000,2,"","Customer",r.history().length());
  r.collection(r.client("Customer"),2000,0,r.history().length());r.expense("Ice",300);
  r.close(5000,13000,1000);JSONObject last=r.entry(r.history().length()-1);
  ok(last.getString("Best sellers").contains("Lunch")&&last.getString("Unsold and expired").contains("Adobo"),"snapshot includes menu");
  ok(last.getLong("expected")==13000&&last.getLong("maya")==1000,"closing cash");
  ok(r.report(today(),today()).sales==10000&&r.report(today(),today()).expenses==300,"snapshot not revenue");
  r.entry(id).put("date",LocalDate.now().minusDays(2).toString());
  ok(r.demand(7)[1]==3&&r.demand(7)[0]==1&&r.demand(7)[4]==0,"no double count");
  ok(r.suggestedBuy(0,14,3)==3&&r.suggestedBuy(0,0,1)==7,"forecast");
  r.listDish(1,false);ok(!r.listed(4),"combo follows menu");
  r.item(1).getJSONObject("menu").put(LocalDate.now().minusDays(1).toString(),true);
  r.repeatMenu();ok(r.listed(1)&&r.stock(1)==24,"repeat names only");
  r.item(2).getJSONArray("lots").getJSONObject(0).put("expiry",LocalDate.now().minusDays(1).toString());
  ok(r.stock(2)==0&&r.amount(2,1)==38,"expired excluded");
  r.waste(2,38,"Unsold",true);ok(r.amount(2,1)==0,"remove expired");
  ok(open().daily(today()).loss==20700,"write-offs after reopen");
  System.out.println(n+" menu, recipe, combo, order, checkout, loss, close and forecast checks passed");
 }
}
