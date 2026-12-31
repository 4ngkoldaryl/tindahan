package ph.tapat.pos;
import static ph.tapat.pos.Book.*;
import java.util.*;
import java.io.*;
import org.json.*;
import java.time.*;
public class BatchCheck {
 static String disk;static int tests;static boolean fail;
 static Book read()throws Exception{return new Book(disk,s->{if(fail)throw new IOException();disk=s;});}
 static void ok(boolean value,String label){if(!value)throw new AssertionError(label);tests++;}
 static void blocked(Book b,Change c)throws Exception{
  String before=b.db.toString();
  try{c.run();throw new AssertionError("unsafe edit accepted");}
  catch(IllegalArgumentException expected){ok(before.equals(b.db.toString())&&before.equals(disk),"rollback");}
 }
 static void cook(Book b,int id,int servings)throws Exception{b.cook(id,"Adobo",servings,45500,4000,0,0,3,"","",true,3,100);}
 static List<Line> empty=Collections.emptyList();
 public static void main(String[] args)throws Exception{
  Book b=read();b.setup("Trial");b.setMode(2);
  cook(b,-1,59);b.product(-1,"Soap","0123456789012",0,2000,1,10,0,0,10,10000,"","");cook(b,0,12);cook(b,0,12);
  b.commit(()->{for(int i=0;i<2;i++)for(int j=0;j<b.lots(i).length();j++)b.lots(i).getJSONObject(j).remove("event");});
  ok(b.stock(0)==166&&b.batchEvents(0)[2]==3,"legacy alignment");
  b.changeBatch(0,2,"draft",empty);
  ok(b.stock(0)==142&&b.report(today(),today()).cooking==91000,"draft cost");
  ok(read().stock(0)==142&&read().batchEvents(0)[2]==3,"draft persistence");
  b.changeBatch(0,2,"",empty);
  ok(b.stock(0)==166&&b.report(today(),today()).cooking==136500,"restore");
  blocked(b,()->b.changeBatch(0,2,"",empty));
  b.changeBatch(0,2,"deleted",empty);b.changeBatch(0,1,"deleted",empty);
  ok(b.stock(0)==118&&b.report(today(),today()).cooking==45500,"83 to 59");
  ok(b.history().length()==4&&b.stock(1)==10&&b.item(0).getInt("dishMarkup")==3,"recipe and history");
  blocked(b,()->b.changeBatch(0,2,"",empty));
  blocked(b,()->b.changeBatch(0,2,"deleted",empty));
  b.receive(1,2,2,4200,"",200,2100);
  fail=true;try{b.changeBatch(1,1,"draft",empty);throw new AssertionError();}catch(IOException ex){ok(b.stock(1)==14&&b.db.toString().equals(disk),"atomic write");}finally{fail=false;}
  b.changeBatch(1,1,"draft",empty);
  ok(b.stock(1)==10&&b.report(today(),today()).purchases==10000&&b.item(1).getLong("price")==2100,"grocery draft");
  b.changeBatch(1,1,"deleted",empty);
  ok(read().stock(1)==10,"delete draft once");
  b.changeItem(1,"draft",empty);
  ok(!b.listed(1)&&b.stock(1)==0&&b.find("123456789012")==1&&b.amount(1,0)==10,"barcode reserved");
  blocked(b,()->b.receive(1,1,1,1000,"",0,0));
  b.changeItem(1,"",empty);ok(read().stock(1)==10,"item restore");
  JSONArray parts=new JSONArray().put(new JSONObject().put("id",0).put("qty",2)).put(new JSONObject().put("id",1).put("qty",1));
  b.saveCombo(-1,"Meal",6000,parts);List<Line> meal=Arrays.asList(new Line(2,1,6000));
  blocked(b,()->b.changeItem(0,"deleted",empty));
  blocked(b,()->b.changeBatch(1,0,"draft",meal));
  b.changeItem(0,"draft",empty);ok(!b.listed(2)&&!b.listed(0),"combo hidden");
  b.changeItem(0,"",empty);ok(b.listed(2),"combo restored");
  b.hold(meal,"Take out","Ready");
  blocked(b,()->b.changeBatch(0,0,"deleted",empty));
  blocked(b,()->b.changeItem(1,"draft",empty));
  b.activeHold=0;int sale=b.sell(meal,6000,0,0,"","",b.history().length());
  blocked(b,()->b.changeBatch(1,0,"draft",empty));
  blocked(b,()->b.changeBatch(0,0,"deleted",empty));
  cook(b,0,12);b.changeBatch(0,3,"deleted",empty);
  ok(b.stock(0)==116&&b.stock(1)==9,"other batch unaffected");
  b.cancel(sale,"Error");ok(b.stock(0)==118&&b.stock(1)==10,"void stable positions");
  b.waste(0,1,"Unsold",false);blocked(b,()->b.changeBatch(0,0,"deleted",empty));
  b.product(-1,"Rice","789",1,3000,1,5000,0,0,1500,3000,"","");
  b.changeBatch(3,0,"draft",empty);
  b.commit(()->{
   String old=LocalDate.now().minusDays(1).toString();b.lots(3).getJSONObject(0).put("expiry",old);
   b.entry(b.history().length()-1).put("expiry",old);
  });
  blocked(b,()->b.changeBatch(3,0,"",empty));
  b.changeItem(3,"deleted",empty);
  ok(b.find("789")==-1&&!read().listed(3),"release barcode");
  b.product(-1,"Rice","789",1,3000,1,5000,0,0,1500,3000,"","");
  ok(b.find("789")==4,"re-create");
  b.commit(()->b.entry(b.history().length()-1).put("total",2000));
  blocked(b,()->b.changeBatch(4,0,"deleted",empty));
  System.out.println(tests+" stock correction, legacy, order, draft and deletion checks passed");
 }
}
