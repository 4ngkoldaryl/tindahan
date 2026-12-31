package ph.tapat.pos;
import static ph.tapat.pos.Book.*;
import java.util.*;
import java.time.LocalDate;
import java.io.*;
import org.json.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
public class Check {
 static int count;static String disk; static boolean fail;
 static void ok(boolean b){count++;if(!b)throw new AssertionError("Test "+count);}
 static void deny(Change c)throws Exception{
  String prior=disk;
  try{c.run();throw new AssertionError("Accepted invalid operation");}catch(IllegalArgumentException e){ok(prior.equals(disk));}
 }
 static Book load()throws Exception{return new Book(disk,s->{if(fail)throw new IOException();disk=s;});}
 static int sell(Book b,List<Line> cart,long c,long d,String who)throws Exception{return b.sell(cart,c,d,d==0?0:1,"",who,b.history().length());}
 static char[] pw(){return "synthetic-password".toCharArray();}
 static void checkBackup(byte[] raw,char[] pw)throws Exception{
  try{Vault.decode(new ByteArrayInputStream(raw),pw);throw new AssertionError("Bad file accepted");}catch(Exception e){ok(true);}
 }
 public static void main(String[] args)throws Exception{
  Book b=load();b.setup("Nena's Store");
  deny(()->b.setup("  "));
  b.product(-1,"Sardines","1234",0,2500,2,48,6,14000,48,96000,"","");
  b.product(-1,"Onions","",1,10000,250,2500,0,0,1000,8000,"","");
  ok(b.find("1234")==0&&b.find("")==-1);
  deny(()->b.product(-1,"Salt","1234",0,1200,0,2,0,0,0,0,"",""));
  ok(byAmount(b.item(1),1000)==100&&quantity(b.item(1),100).equals("100 g"));
  ok(quantity(b.item(1),1500).equals("1.5 kg"));
  ok(money("10.05")==1005&&cash(1050).equals("₱10.50"));
  deny(()->money("-5"));deny(()->money("1.333"));deny(()->parse("1.5",0));
  List<Line> mixed=Arrays.asList(new Line(0,2,5000),new Line(1,100,1000));
  int id=sell(b,mixed,10000,0,"");
  ok(b.entry(id).getLong("change")==4000);
  ok(b.stock(0)==46&&b.stock(1)==900);
  ok(b.report(today(),today()).profit()==1200);
  ok(load().report(today(),today()).purchases==104000);
  deny(()->b.sell(mixed,10000,0,0,"","",id));
  deny(()->sell(b,mixed,4000,0,""));
  deny(()->sell(b,Arrays.asList(new Line(0,40,400),new Line(0,10,1000)),2000,0,""));
  b.cancel(id,"Mistake");ok(b.stock(0)==48&&b.stock(1)==1000&&b.report(today(),today()).sales==0);
  deny(()->b.cancel(id,"Repeat"));
  int credit=sell(b,mixed,3000,1000,"Cara");
  ok(b.debt(0)==2000&&b.entry(credit).getLong("digital")==1000);
  b.cancel(credit,"Reversed");ok(b.debt(0)==0&&b.stock(0)==48&&b.stock(1)==1000);
  int sale=sell(b,mixed,4000,0,"cara");
  b.collection(0,500,1,b.history().length());ok(b.debt(0)==1500);
  deny(()->b.cancel(sale,"Already paid"));
  ok(b.report(today(),today()).sales==6000&&b.report(today(),today()).collections==500);
  deny(()->b.collection(0,2000,0,b.history().length()));
  b.setLimit(0,1700);deny(()->sell(b,mixed,1000,0,"Cara"));
  b.expense("Power",300);ok(b.report(today(),today()).profit()==900);
  fail=true;
  try{sell(b,mixed,10000,0,"");throw new AssertionError("Bad write");}catch(IOException expected){ok(b.stock(0)==46&&b.stock(1)==900&&disk.equals(b.db.toString()));}finally{fail=false;}
  b.restock(0,2,48,192000,LocalDate.now().plusDays(2).toString());ok(b.stock(0)==142&&b.amount(0,2)==96);
  deny(()->b.restock(0,1,2,40,LocalDate.now().minusDays(1).toString()));
  sell(b,Collections.singletonList(new Line(0,6,14000)),14000,0,"");
  ok(b.stock(0)==136&&b.amount(0,2)==90);
  b.sell(mixed,0,6000,2,"Test-1","",b.history().length());
  deny(()->b.sell(mixed,0,6000,2,"test-1","",b.history().length()));
  ok(b.report(today(),today()).sales==26000);
  String state=b.db.toString();byte[] data=Vault.encode(state,pw());
  ok(Vault.decode(new ByteArrayInputStream(data),pw()).equals(state));
  checkBackup(data,"wrong-password".toCharArray());data[data.length-1]^=4;checkBackup(data,pw());
  for(BarcodeFormat format:Arrays.asList(BarcodeFormat.EAN_13,BarcodeFormat.EAN_8,BarcodeFormat.CODE_128)){
   String symbol=format==BarcodeFormat.EAN_13?"4006381333931":format==BarcodeFormat.EAN_8?"96385074":"ITEM-582";
   BitMatrix code=new MultiFormatWriter().encode(symbol,format,500,200);
   byte[] raw=new byte[500*200];
   for(int y=0;y<200;y++)for(int x=0;x<500;x++)raw[500*y+x]=code.get(x,y)?0:(byte)255;
   Result match=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(raw,500,200,0,0,500,200,false))));
   ok(match.getText().equals(symbol));
  }
  System.out.println(count+" store, payment, stock, backup and synthetic barcode checks passed");
 }
}
