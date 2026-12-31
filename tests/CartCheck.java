package ph.tapat.pos;
import java.util.*;
import static ph.tapat.pos.Book.*;
public final class CartCheck {
 static int checks;
 static void ok(boolean b){checks++;if(!b)throw new AssertionError("Cart or scan check "+checks);}
 public static void main(String[] args)throws Exception{
  Book b=new Book(null,x->{});b.setup("Shop");
  b.product(-1,"Cookies","",0,800,1,20,6,4500,20,12000,"","");
  b.product(-1,"Onions","",1,10000,0,1000,0,0,1200,9600,"","");
  ArrayList<Line> c=new ArrayList<>();
  appendItem(c,new Line(0,1,800));ok(c.size()==1);
  c=b.changed(c,0,1);ok(c.get(0).units==2&&b.total(c)==1600);
  c=b.changed(c,0,-1);ok(b.total(c)==800);
  Line removed=c.get(0);c=b.changed(c,0,-1);ok(c.isEmpty()&&b.total(c)==0);
  ok(b.stock(0)==20&&b.history().length()==2);
  c=b.undoRemoval(c,0,removed);ok(c.size()==1&&b.total(c)==800);
  appendItem(c,new Line(0,2,1600,1,800));ok(c.size()==1&&b.total(c)==2400);
  appendItem(c,new Line(0,6,4500,6,4500));ok(c.size()==2);
  c=b.changed(c,1,1);ok(c.get(1).units==12&&c.get(1).price==9000);
  try{b.changed(c,1,1);throw new AssertionError("overstock accepted");}catch(IllegalArgumentException good){ok(c.get(1).units==12&&b.total(c)==11400);}
  c=b.changed(c,1,-1);ok(c.get(1).price==4500);
  appendItem(c,new Line(1,100,1000));c=b.changed(c,2,1);
  ok(c.get(2).units==200&&c.get(2).price==2000);
  appendItem(c,new Line(1,200,2000));ok(c.size()==4);
  c=b.changed(c,2,-1);ok(c.get(2).units==100);
  c=b.changed(c,2,-1);ok(c.size()==3&&c.get(2).units==200);
  ok(b.total(c)==8900);
  int id=b.sell(c,8900,0,0,"","",2);ok(b.stock(0)==11&&b.stock(1)==1000);
  b.cancel(id,"Test");ok(b.stock(0)==20&&b.stock(1)==1200);
  StableScan g=new StableScan();String code="4807770270055";
  ok(!g.accept(code,"EAN_13",0));ok(!g.accept("ABC","CODE_39",10));ok(!g.accept(code,"EAN_13",30));
  ok(g.accept(code,"EAN_13",100));ok(!g.accept(code,"EAN_13",300));ok(!g.accept(null,"",400));
  ok(!g.accept(code,"EAN_13",500));ok(!g.accept(null,"",1400));ok(!g.accept(code,"EAN_13",1500));
  ok(g.accept(code,"EAN_13",1600));ok(!g.accept("B","CODE_39",1700));ok(!g.accept("B","CODE_128",1800));
  ok(!g.accept("B","CODE_128",3801));ok(g.accept("B","CODE_128",4100));
  ok(!g.accept("","CODE_128",4300));ok(!g.accept("X".repeat(65),"CODE_128",4400));
  System.out.println(checks+" cart and stable scan checks passed");
 }
}
